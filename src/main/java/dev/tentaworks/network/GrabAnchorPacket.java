package dev.tentaworks.network;

import dev.tentaworks.TentaworksIds;
import dev.tentaworks.client.GrabbedClient;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server → the Grabbed player: where the Actuator holds him and the Server Config's PD gains. A Grabbed player's position is
 * his own client's, so the server cannot move him by setting velocity or by teleporting every tick without stutter; his own
 * client pulls him with these values instead. {@code clear}: the hold has ended.
 */
public record GrabAnchorPacket(double x, double y, double z,
                               double leash, double kp, double kd, double vmax, boolean clear) implements CustomPacketPayload {
    public static final Type<GrabAnchorPacket> TYPE = new Type<>(TentaworksIds.id(TentaworksIds.GRAB_ANCHOR));

    public static final StreamCodec<ByteBuf, GrabAnchorPacket> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeDouble(p.x());
                buf.writeDouble(p.y());
                buf.writeDouble(p.z());
                buf.writeDouble(p.leash());
                buf.writeDouble(p.kp());
                buf.writeDouble(p.kd());
                buf.writeDouble(p.vmax());
                buf.writeBoolean(p.clear());
            },
            buf -> new GrabAnchorPacket(buf.readDouble(), buf.readDouble(), buf.readDouble(),
                    buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readBoolean()));

    public static GrabAnchorPacket of(double x, double y, double z, double leash, double kp, double kd, double vmax) {
        return new GrabAnchorPacket(x, y, z, leash, kp, kd, vmax, false);
    }

    public static GrabAnchorPacket cleared() {
        return new GrabAnchorPacket(0, 0, 0, 0, 0, 0, 0, true);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
