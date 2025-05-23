package com.zerotheabsolute.usefuloverlays;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class UsefulOverlaysClient implements ClientModInitializer {
    private static boolean lightLevelEnabled = false;
    private static LightLevelRenderer lightLevelRenderer;
    
    public static final KeyBinding TOGGLE_LIGHT_KEY = KeyBindingHelper.registerKeyBinding(
        new KeyBinding(
            "key.usefuloverlays.toggle_light",
            InputUtil.Type.KEYSYM,
            GLFW.GLFW_KEY_F7,
            "category.usefuloverlays"
        )
    );

    @Override
    public void onInitializeClient() {
        lightLevelRenderer = new LightLevelRenderer();
        
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (TOGGLE_LIGHT_KEY.wasPressed()) {
                lightLevelEnabled = !lightLevelEnabled;
                if (client.player != null) {
                    client.player.sendMessage(
                        Text.literal("Light Level Overlay " + (lightLevelEnabled ? "enabled" : "disabled")),
                        true
                    );
                    UsefulOverlaysMod.LOGGER.info("Light level overlay toggled: {}", lightLevelEnabled);
                }
            }
        });
        
        WorldRenderEvents.LAST.register(context -> {
            if (lightLevelEnabled) {
                lightLevelRenderer.render(context);
            }
        });
        
        UsefulOverlaysMod.LOGGER.info("Useful Overlays Client initialized");
    }
}