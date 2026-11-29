package dev.crimsonhex.client;

import dev.crimsonhex.network.AbilityPayload;
import dev.crimsonhex.network.PosePayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.Entity;
import org.lwjgl.glfw.GLFW;

@Environment(EnvType.CLIENT)
public class CrimsonHexClient implements ClientModInitializer {
    private static final String CATEGORY = "category.crimsonhex";

    // V wird absichtlich nicht benutzt: Simple Voice Chat nutzt V für Push-to-Talk.
    public static KeyBinding BEAM;
    public static KeyBinding TELEKINESIS;
    public static KeyBinding SHIELD;
    public static KeyBinding HEX_WAVE;
    public static KeyBinding FLIGHT;

    private int tick;

    @Override
    public void onInitializeClient() {
        BEAM = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.crimsonhex.beam", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_R, CATEGORY));
        TELEKINESIS = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.crimsonhex.telekinesis", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_G, CATEGORY));
        SHIELD = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.crimsonhex.shield", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_H, CATEGORY));
        HEX_WAVE = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.crimsonhex.hex_wave", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_X, CATEGORY));
        FLIGHT = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.crimsonhex.flight", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_Z, CATEGORY));

        ClientPlayNetworking.registerGlobalReceiver(PosePayload.ID, (payload, context) -> {
            MinecraftClient client = context.client();
            client.execute(() -> {
                if (client.world == null) return;
                Entity e = client.world.getEntityById(payload.entityId());
                float age = e != null ? e.age : 0;
                ClientPoses.set(payload.entityId(), payload.pose(), age);
            });
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientPoses.clear());

        ClientTickEvents.END_CLIENT_TICK.register(this::onTick);
    }

    private void onTick(MinecraftClient client) {
        tick++;
        if (client.player == null || client.world == null) return;

        boolean canSend = ClientPlayNetworking.canSend(AbilityPayload.ID);

        // Strahl: gedrückt halten
        while (BEAM.wasPressed()) { /* nur leeren */ }
        if (canSend && BEAM.isPressed() && client.currentScreen == null && tick % 3 == 0) {
            ClientPlayNetworking.send(new AbilityPayload(AbilityPayload.BEAM));
        }
        while (TELEKINESIS.wasPressed()) if (canSend) ClientPlayNetworking.send(new AbilityPayload(AbilityPayload.TELEKINESIS));
        while (SHIELD.wasPressed()) if (canSend) ClientPlayNetworking.send(new AbilityPayload(AbilityPayload.SHIELD));
        while (HEX_WAVE.wasPressed()) if (canSend) ClientPlayNetworking.send(new AbilityPayload(AbilityPayload.HEX_WAVE));
        while (FLIGHT.wasPressed()) if (canSend) ClientPlayNetworking.send(new AbilityPayload(AbilityPayload.FLIGHT));

        HandParticles.tick(client);
    }
}
