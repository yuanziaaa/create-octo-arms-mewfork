package dev.tentaworks.mixin;

import dev.tentaworks.registry.TentaworksAttachments;
import dev.tentaworks.rig.Grab;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A Pinned player (held by an Actuator) cannot move himself: his movement packets are dropped, so the server's hold point is
 * authoritative and there is no rubber-banding. Rotation is still applied so he can look around. Shift still escapes (the
 * hold ends, the attachment is cleared, the packets flow again).
 */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class PlayerPinnedMixin {
    @Shadow
    @Final
    public ServerPlayer player;

    @Inject(method = "handleMovePlayer", at = @At("HEAD"), cancellable = true)
    private void tentaworks$pinnedPlayer(ServerboundMovePlayerPacket packet, CallbackInfo ci) {
        if (player == null || !player.hasData(TentaworksAttachments.PINNED)) return;
        if (!Grab.pinned(player)) return;
        if (packet.hasRotation()) {
            player.setYRot(packet.getYRot(player.getYRot()));
            player.setXRot(packet.getXRot(player.getXRot()));
        }
        ci.cancel();
    }
}
