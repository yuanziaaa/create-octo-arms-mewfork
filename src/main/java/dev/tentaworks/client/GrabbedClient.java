package dev.tentaworks.client;

import dev.tentaworks.TentaworksIds;
import dev.tentaworks.network.GrabAnchorPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;

/**
 * The Grabbed player's own client: pulls him toward the holding Actuator with a PD controller. A player's position is his
 * client's, so the server cannot move him smoothly (teleporting every tick stutters, and it cannot push him by setting
 * velocity); the client must do the moving. Inside {@code leash} he may struggle freely; beyond it the pull wins.
 */
@EventBusSubscriber(modid = TentaworksIds.MOD_ID, value = Dist.CLIENT)
public final class GrabbedClient {
    /** Ticks an anchor stays valid without a refresh; the server sends one every tick while holding. */
    private static final int TTL = 40;

    private static boolean held;
    private static int ttl;
    private static double ax, ay, az;
    private static double leash, kp, kd, vmax;
    /** 上一 tick 的锚点，用于前馈（锚点自身的移动速度）。 */
    private static double px, py, pz;
    private static boolean havePrev;

    private GrabbedClient() {
    }

    public static void onAnchor(GrabAnchorPacket p) {
        if (p.clear()) {
            clear();
            return;
        }
        held = true;
        ax = p.x();
        ay = p.y();
        az = p.z();
        leash = p.leash();
        kp = p.kp();
        kd = p.kd();
        vmax = p.vmax();
        ttl = TTL;
        if (!held) havePrev = false;   // 新一次抓取：不要用上一次的锚点算前馈
        held = true;
    }

    public static void clear() {
        held = false;
        ttl = 0;
        havePrev = false;
    }

    @SubscribeEvent
    static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        clear();
    }

    @SubscribeEvent
    static void onClientTick(ClientTickEvent.Post event) {
        if (!held) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            clear();
            return;
        }
        if (ttl-- <= 0) {
            clear();
            return;
        }
        Vec3 anchor = new Vec3(ax, ay, az);

        // leash <= 0：刚性模式，和抓实体完全一致——每 tick 直接把位置对齐到抓取点
        // （抓取点由服务端用 Hold.point 按视角算出，所以位置会随穿戴者视角转动）
        if (leash <= 0.0) {
            // 锚点外推：包到客户端约有 1~2 tick 延迟，用上一段的锚点位移外推 1 tick，跟随更贴身
            if (havePrev) {
                Vec3 ex = new Vec3(ax - px, ay - py, az - pz);
                double el = ex.length();
                if (el > 2.0) ex = ex.scale(2.0 / el);
                anchor = anchor.add(ex);
            }
            px = ax; py = ay; pz = az; havePrev = true;
            mc.player.setPos(anchor.x, anchor.y, anchor.z);
            mc.player.setDeltaMovement(Vec3.ZERO);
            mc.player.fallDistance = 0.0f;
            return;
        }

        // 前馈：锚点自己的速度（穿戴者走动时，被抓的人要同速跟上）
        Vec3 feed = Vec3.ZERO;
        if (havePrev) {
            feed = new Vec3(ax - px, ay - py, az - pz);
            double fl = feed.length();
            if (fl > 2.0) feed = feed.scale(2.0 / fl);
        }
        px = ax; py = ay; pz = az; havePrev = true;

        Vec3 pos = mc.player.position();
        Vec3 err = anchor.subtract(pos);
        double dist = err.length();
        Vec3 vel = mc.player.getDeltaMovement();
        if (dist > leash + 0.05) {
            Vec3 cmd = feed.add(err.scale(kp)).subtract(vel.subtract(feed).scale(kd));
            double len = cmd.length();
            if (len > vmax) cmd = cmd.scale(vmax / len);
            mc.player.setDeltaMovement(cmd);
        } else if (dist < leash * 0.5 && vel.length() > 0.04) {
            mc.player.setDeltaMovement(vel.scale(Math.max(0.0, 1.0 - kd * 0.5)));
        }
    }
}
