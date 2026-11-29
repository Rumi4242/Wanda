package dev.crimsonhex.network;

import dev.crimsonhex.CrimsonHex;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

/** Server -> Clients: welche Magie-Pose ein Spieler gerade hat (für Animationen und Hand-Lichter). */
public record PosePayload(int entityId, int pose) implements CustomPayload {
    public static final CustomPayload.Id<PosePayload> ID = new CustomPayload.Id<>(CrimsonHex.id("pose"));
    public static final PacketCodec<RegistryByteBuf, PosePayload> CODEC =
            PacketCodec.tuple(PacketCodecs.VAR_INT, PosePayload::entityId, PacketCodecs.VAR_INT, PosePayload::pose, PosePayload::new);

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
