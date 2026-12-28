package io.github.nestaida4096.terrainoverlay.client;

import io.github.nestaida4096.terrainoverlay.OverlayConfig;
import io.github.nestaida4096.terrainoverlay.OverlayService;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;

public final class TerrainOverlayHud {
    private static final int MAP_WIDTH = 144;
    private static final int MARGIN = 8;
    private static final int FRAME = 3;
    private static boolean visible = true;

    private TerrainOverlayHud() {}

    public static void register() {
        HudRenderCallback.EVENT.register(TerrainOverlayHud::render);
    }

    public static void toggle() {
        visible = !visible;
    }

    public static boolean isVisible() {
        return visible;
    }

    private static void render(DrawContext context, float tickDelta) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!visible || client.player == null || client.world == null) return;

        OverlayConfig config = OverlayService.getConfig();
        if (config == null || !config.enabled) return;

        Identifier texture = OverlayService.getTextureId();
        java.awt.image.BufferedImage image = OverlayService.getImage();
        if (texture == null || image == null || image.getWidth() <= 0 || image.getHeight() <= 0) return;

        int mapWidth = MAP_WIDTH;
        int mapHeight = Math.max(1, Math.round((float) MAP_WIDTH * image.getHeight() / image.getWidth()));
        if (mapHeight > MAP_WIDTH) {
            mapHeight = MAP_WIDTH;
            mapWidth = Math.max(1, Math.round((float) MAP_WIDTH * image.getWidth() / image.getHeight()));
        }

        int left = MARGIN;
        int top = MARGIN;
        int outerWidth = mapWidth + FRAME * 2;
        int outerHeight = mapHeight + FRAME * 2;

        context.fill(left, top, left + outerWidth, top + outerHeight, 0xB9000000);
        context.fill(left + 1, top + 1, left + outerWidth - 1, top + outerHeight - 1, 0xFFB8B8B8);
        context.drawTexture(texture, left + FRAME, top + FRAME,
                0, 0, mapWidth, mapHeight, image.getWidth(), image.getHeight());

        double worldX = client.player.getX();
        double worldZ = client.player.getZ();
        double pixelX = (worldX - config.anchorX) / config.blocksPerPixel;
        double pixelZ = (worldZ - config.anchorZ) / config.blocksPerPixel;

        // Keep an edge marker visible when the player moves outside the mapped image.
        double normalizedX = clamp(pixelX / image.getWidth(), 0.0, 1.0);
        double normalizedZ = clamp(pixelZ / image.getHeight(), 0.0, 1.0);
        int markerX = left + FRAME + (int) Math.round(normalizedX * (mapWidth - 1));
        int markerY = top + FRAME + (int) Math.round(normalizedZ * (mapHeight - 1));

        // White outline and red center remain visible over both light and dark map imagery.
        context.fill(markerX - 4, markerY - 4, markerX + 5, markerY + 5, 0xFFFFFFFF);
        context.fill(markerX - 2, markerY - 2, markerX + 3, markerY + 3, 0xFFFF3030);

        context.drawTextWithShadow(client.textRenderer, "N", left + outerWidth - 10, top + 4, 0xFFFFFFFF);
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
