package io.github.nestaida4096.terrainoverlay.client;

import io.github.nestaida4096.terrainoverlay.OverlayService;
import io.github.nestaida4096.terrainoverlay.TerrainOverlay;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.minecraft.text.Text;

public final class TerrainOverlayClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(ClientCommandManager.literal("terrainoverlay")
                        .then(ClientCommandManager.literal("reload").executes(context -> {
                            try {
                                OverlayService.reload();
                                context.getSource().sendFeedback(Text.literal(
                                        "TerrainOverlay configuration reloaded."));
                            } catch (Exception exception) {
                                TerrainOverlay.LOGGER.error("Overlay reload failed.", exception);
                                context.getSource().sendError(Text.literal(
                                        "TerrainOverlay reload failed: " + exception.getMessage()));
                            }
                            return 1;
                        }))));
    }
}
