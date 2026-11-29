package dev.crimsonhex;

import dev.crimsonhex.item.ModItems;
import dev.crimsonhex.network.AbilityPayload;
import dev.crimsonhex.network.PosePayload;
import dev.crimsonhex.power.PowerManager;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CrimsonHex implements ModInitializer {
    public static final String MOD_ID = "crimsonhex";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static Identifier id(String path) {
        return Identifier.of(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        ModItems.register();

        PayloadTypeRegistry.playC2S().register(AbilityPayload.ID, AbilityPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(PosePayload.ID, PosePayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(AbilityPayload.ID, (payload, context) -> {
            ServerPlayerEntity player = context.player();
            player.server.execute(() -> PowerManager.handleAbility(player, payload.ability()));
        });

        ServerTickEvents.END_SERVER_TICK.register(PowerManager::tickServer);
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> PowerManager.onJoin(handler.getPlayer()));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> PowerManager.onLeave(handler.getPlayer()));

        LOGGER.info("Crimson Hex geladen – die Chaos-Magie erwacht.");
    }
}
