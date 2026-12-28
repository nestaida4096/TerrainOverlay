package io.github.nestaida4096.terrainoverlay.client;

import com.mojang.blaze3d.systems.RenderSystem;
import io.github.nestaida4096.terrainoverlay.OverlayConfig;
import io.github.nestaida4096.terrainoverlay.OverlayService;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.render.*;
import net.minecraft.world.Heightmap;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.Objects;

/** Terrain-conforming quad mesh, refreshed periodically and clipped to the nearby world. */
public final class TerrainOverlayRenderer {
    private static float[] mesh = new float[0];
    private static long lastBuildTick = Long.MIN_VALUE;
    private static Object lastWorld;
    private static int lastImageHash;
    private static int lastConfigHash;
    private TerrainOverlayRenderer() {}
    public static void register() { WorldRenderEvents.AFTER_ENTITIES.register(TerrainOverlayRenderer::render); }

    private static void render(WorldRenderContext ctx) {
        OverlayConfig c = OverlayService.getConfig();
        BufferedImage image = OverlayService.getImage();
        if (!c.enabled || image == null || ctx.world() == null || ctx.matrixStack() == null) return;
        long tick = ctx.world().getTime();
        int imageHash = System.identityHashCode(image);
        int configHash = Objects.hash(c.anchorX, c.anchorZ, c.blocksPerPixel, c.sampleSpacingPixels, c.verticalOffset);
        if (lastWorld != ctx.world() || lastImageHash != imageHash || lastConfigHash != configHash
                || lastBuildTick == Long.MIN_VALUE || tick - lastBuildTick >= 5L) {
            rebuild(ctx, c, image);
            lastWorld = ctx.world(); lastImageHash = imageHash; lastConfigHash = configHash; lastBuildTick = tick;
        }
        if (mesh.length == 0) return;
        var texture = OverlayService.getTextureId();
        if (texture == null) return;
        var camera = ctx.camera();
        var matrices = ctx.matrixStack();
        matrices.push();
        matrices.translate(-camera.getPos().x, -camera.getPos().y, -camera.getPos().z);
        RenderSystem.setShader(GameRenderer::getPositionTexColorProgram);
        RenderSystem.setShaderTexture(0, texture);
        RenderSystem.enableBlend(); RenderSystem.defaultBlendFunc(); RenderSystem.disableCull();
        BufferBuilder buffer = Tessellator.getInstance().getBuffer();
        buffer.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
        var matrix = matrices.peek().getPositionMatrix();
        int alpha = Math.round(255.0F * c.opacity);
        for (int i = 0; i < mesh.length; i += 5) {
            buffer.vertex(matrix, mesh[i], mesh[i+1], mesh[i+2]).texture(mesh[i+3], mesh[i+4])
                    .color(255, 255, 255, alpha).next();
        }
        BufferRenderer.drawWithGlobalProgram(buffer.end());
        RenderSystem.enableCull(); RenderSystem.disableBlend();
        matrices.pop();
    }

    private static void rebuild(WorldRenderContext ctx, OverlayConfig c, BufferedImage image) {
        // Restrict heightmap sampling to a 128-block radius around the camera.
        double cameraX = ctx.camera().getPos().x, cameraZ = ctx.camera().getPos().z;
        double radius = 128.0;
        int minX = Math.max(0, (int)Math.floor((cameraX-radius-c.anchorX)/c.blocksPerPixel));
        int maxX = Math.min(image.getWidth(), (int)Math.ceil((cameraX+radius-c.anchorX)/c.blocksPerPixel));
        int minZ = Math.max(0, (int)Math.floor((cameraZ-radius-c.anchorZ)/c.blocksPerPixel));
        int maxZ = Math.min(image.getHeight(), (int)Math.ceil((cameraZ+radius-c.anchorZ)/c.blocksPerPixel));
        int step = c.sampleSpacingPixels;
        minX = Math.max(0, (minX / step) * step);
        minZ = Math.max(0, (minZ / step) * step);
        long quads = (long)((Math.max(0,maxX-minX)+step-1)/step) * ((Math.max(0,maxZ-minZ)+step-1)/step);
        if (quads == 0 || quads > 250_000L) { mesh = new float[0]; return; }
        float[] out = new float[(int)(quads * 20L)];
        int p = 0;
        for (int py=minZ; py<maxZ; py+=step) {
            int py2=Math.min(py+step,image.getHeight());
            for (int px=minX; px<maxX; px+=step) {
                int px2=Math.min(px+step,image.getWidth());
                p=put(out,p,ctx,c,image,px,py); p=put(out,p,ctx,c,image,px2,py);
                p=put(out,p,ctx,c,image,px2,py2); p=put(out,p,ctx,c,image,px,py2);
            }
        }
        mesh = p == out.length ? out : Arrays.copyOf(out,p);
    }
    private static int put(float[] out,int p,WorldRenderContext ctx,OverlayConfig c,BufferedImage image,int px,int py) {
        double x=c.anchorX+px*c.blocksPerPixel, z=c.anchorZ+py*c.blocksPerPixel;
        int y=ctx.world().getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,(int)Math.floor(x),(int)Math.floor(z));
        out[p++]=(float)x; out[p++]=(float)(y+c.verticalOffset); out[p++]=(float)z;
        out[p++]=(float)px/image.getWidth(); out[p++]=(float)py/image.getHeight();
        return p;
    }
}
