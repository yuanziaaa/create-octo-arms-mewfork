package dev.tentaworks.compat;

import dev.tentaworks.rig.ActuatorReach;
import dev.tentaworks.rig.Actuators;
import dev.tentaworks.rig.FarUse;
import dev.tentaworks.rig.Grips;
import dev.tentaworks.rig.TentacleRigItem;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * FTB Ultimine (and anything else that re-drops a broken block's drops at the block): Ultimine collects every drop that
 * joins the world while it breaks a chain and re-drops the lot at the first block, which undoes Far Use's "drops come to
 * the wearer". Every block an Actuator wearer breaks is remembered for a few ticks ({@link #onBreak}); when an item or an
 * XP orb joins the world at one of those spots, it is moved to the wearer ({@link #onJoin}). Without a mod that re-drops,
 * this never matches: vanilla spawns a block's drops once, at the block, and Far Use has already moved them.
 */
public final class BlockDropRecall {
    /** How long a broken block stays a recall spot, ticks: Ultimine drops the chain in the same tick or the next. */
    private static final int TTL = 10;
    private static final Map<BlockPos, Rec> RECENT = new HashMap<>();

    private BlockDropRecall() {
    }

    public static void init() {
        NeoForge.EVENT_BUS.addListener(BlockDropRecall::onBreak);
        NeoForge.EVENT_BUS.addListener(BlockDropRecall::onJoin);
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> RECENT.clear());
    }

    private static void onBreak(BlockEvent.BreakEvent e) {
        if (!(e.getPlayer() instanceof ServerPlayer p) || !(e.getLevel() instanceof ServerLevel level)) return;
        BlockPos pos = e.getPos().immutable();
        if (!Actuators.ready(p) || !FarUse.lifting(p) || !near(p, pos)) return;
        long now = level.getGameTime();
        RECENT.values().removeIf(r -> now - r.tick() > TTL);
        RECENT.put(pos, new Rec(p.getUUID(), now, level.dimension()));
    }

    /** Within an Actuator's Reach of the body plus Far Use's block slack: the block this player broke was in range. */
    private static boolean near(ServerPlayer p, BlockPos pos) {
        return ActuatorReach.within(Grips.body(p), Vec3.atCenterOf(pos), TentacleRigItem.reach(p) + 1.0);
    }

    private static void onJoin(EntityJoinLevelEvent e) {
        if (e.getLevel().isClientSide()) return;
        if (!(e.getEntity() instanceof ItemEntity) && !(e.getEntity() instanceof ExperienceOrb)) return;
        BlockPos pos = BlockPos.containing(e.getEntity().position());
        Rec r = RECENT.get(pos);
        if (r == null || r.level() != e.getLevel().dimension()) return;
        long now = e.getLevel().getGameTime();
        if (now - r.tick() > TTL) {
            RECENT.remove(pos);
            return;
        }
        ServerPlayer p = e.getLevel().getServer() == null ? null : e.getLevel().getServer().getPlayerList().getPlayer(r.player());
        if (p == null || !Actuators.ready(p) || !near(p, pos)) return;
        Vec3 home = p.position();
        e.getEntity().setPos(home.x, home.y + 0.5, home.z);
        e.getEntity().setDeltaMovement(Vec3.ZERO);
        if (e.getEntity() instanceof ItemEntity item) item.setNoPickUpDelay();
    }

    private record Rec(UUID player, long tick, ResourceKey<Level> level) {
    }
}
