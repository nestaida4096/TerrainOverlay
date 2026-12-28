package io.github.nestaida4096.terrainoverlay.client;

import io.github.nestaida4096.terrainoverlay.OverlayService;
import io.github.nestaida4096.terrainoverlay.TerrainOverlay;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public final class TerrainOverlayClient implements ClientModInitializer {
    private static KeyBinding openConfigKey;
    private static KeyBinding toggleHudKey;

    @Override public void onInitializeClient() {
        TerrainOverlayRenderer.register();
        TerrainOverlayHud.register();

        openConfigKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.terrainoverlay.open_config", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_O,
                "category.terrainoverlay"));
        toggleHudKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.terrainoverlay.toggle_hud", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_H,
                "category.terrainoverlay"));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openConfigKey.wasPressed()) client.setScreen(new OverlayConfigScreen(client.currentScreen));
            while (toggleHudKey.wasPressed()) {
                TerrainOverlayHud.toggle();
                if (client.player != null) {
                    client.player.sendMessage(Text.literal("TerrainOverlay minimap: "
                            + (TerrainOverlayHud.isVisible() ? "ON" : "OFF")), true);
                }
            }
        });

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
            dispatcher.register(ClientCommandManager.literal("terrainoverlay")
                .then(ClientCommandManager.literal("config").executes(context -> {
                    var mc = context.getSource().getClient();
                    mc.setScreen(new OverlayConfigScreen(mc.currentScreen));
                    return 1;
                }))
                .then(ClientCommandManager.literal("reload").executes(context -> {
                    try {
                        OverlayService.reload();
                        context.getSource().sendFeedback(Text.literal("TerrainOverlay configuration reloaded."));
                    } catch (Exception e) {
                        TerrainOverlay.LOGGER.error("Overlay reload failed.", e);
                        context.getSource().sendError(Text.literal("TerrainOverlay reload failed: " + e.getMessage()));
                    }
                    return 1;
                }))
                .then(ClientCommandManager.literal("hud").executes(context -> {
                    TerrainOverlayHud.toggle();
                    context.getSource().sendFeedback(Text.literal("TerrainOverlay minimap: "
                            + (TerrainOverlayHud.isVisible() ? "ON" : "OFF")));
                    return 1;
                }))));
    }
}
