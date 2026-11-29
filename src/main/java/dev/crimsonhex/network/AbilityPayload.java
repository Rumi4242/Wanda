package dev.crimsonhex.network;

import dev.crimsonhex.CrimsonHex;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

/** Client -> Server: "Ich will Fähigkeit X benutzen". */
public record AbilityPayload(int ability) implements CustomPayload {
    public static final int BEAM = 0;
    public static final int TELEKINESIS = 1;
    public static final int SHIELD = 2;
    public static final int HEX_WAVE = 3;
    public static final int FLIGHT = 4;

    public static final CustomPayload.Id<AbilityPayload> ID = new CustomPayload.Id<>(CrimsonHex.id("ability"));
    public static final PacketCodec<RegistryByteBuf, AbilityPayload> CODEC =
            PacketCodec.tuple(PacketCodecs.VAR_INT, AbilityPayload::ability, AbilityPayload::new);

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
