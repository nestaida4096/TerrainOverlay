package io.github.nestaida4096.terrainoverlay.client;

import io.github.nestaida4096.terrainoverlay.OverlayConfig;
import io.github.nestaida4096.terrainoverlay.OverlayService;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;

public final class TerrainOverlayHud {
    private static final int VIEW_SIZE = 152, MARGIN = 8, FRAME = 3;
    private static final double MIN_ZOOM = 0.25, MAX_ZOOM = 8.0;
    private static boolean visible = true;
    private static double zoom = 1.0;
    private TerrainOverlayHud() {}
    public static void register() { HudRenderCallback.EVENT.register(TerrainOverlayHud::render); }
    public static void toggle() { visible = !visible; }
    public static boolean isVisible() { return visible; }
    public static double getZoom() { return zoom; }
    public static void zoomIn() { zoom = Math.min(MAX_ZOOM, zoom * 1.25); }
    public static void zoomOut() { zoom = Math.max(MIN_ZOOM, zoom / 1.25); }

    private static void render(DrawContext context, float tickDelta) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!visible || client.player == null || client.world == null) return;
        OverlayConfig config = OverlayService.getConfig();
        Identifier texture = OverlayService.getTextureId();
        java.awt.image.BufferedImage image = OverlayService.getImage();
        if (config == null || texture == null || image == null) return;
        int left=MARGIN, top=MARGIN, outer=VIEW_SIZE+FRAME*2;
        context.fill(left,top,left+outer,top+outer,0xC9000000);
        context.fill(left+1,top+1,left+outer-1,top+outer-1,0xFFB8B8B8);
        int vl=left+FRAME, vt=top+FRAME;
        context.fill(vl,vt,vl+VIEW_SIZE,vt+VIEW_SIZE,0xFF202020);
        double px=(client.player.getX()-config.anchorX)/config.blocksPerPixel;
        double pz=(client.player.getZ()-config.anchorZ)/config.blocksPerPixel;
        double dx=vl+VIEW_SIZE/2.0-px*zoom, dy=vt+VIEW_SIZE/2.0-pz*zoom;
        int dw=Math.max(1,(int)Math.round(image.getWidth()*zoom));
        int dh=Math.max(1,(int)Math.round(image.getHeight()*zoom));
        context.enableScissor(vl,vt,vl+VIEW_SIZE,vt+VIEW_SIZE);
        context.drawTexture(texture,(int)Math.round(dx),(int)Math.round(dy),dw,dh,
                0,0,image.getWidth(),image.getHeight(),image.getWidth(),image.getHeight());
        context.disableScissor();
        int mx=vl+VIEW_SIZE/2,my=vt+VIEW_SIZE/2;
        context.fill(mx-5,my-5,mx+6,my+6,0xFFFFFFFF);
        context.fill(mx-3,my-3,mx+4,my+4,0xFFFF3030);
        context.drawTextWithShadow(client.textRenderer,"N",left+outer-10,top+4,0xFFFFFFFF);
        context.drawTextWithShadow(client.textRenderer,String.format(java.util.Locale.ROOT,"%.2fx",zoom),
                left+5,top+outer-12,0xFFFFFFFF);
    }
}