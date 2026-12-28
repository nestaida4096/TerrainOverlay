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

/** Terrain-conforming quad mesh. Height data is refreshed at most once per second. */
public final class TerrainOverlayRenderer {
    private static float[] mesh = new float[0];
    private static long lastBuildTick = Long.MIN_VALUE;
    private static Object lastWorld;
    private static int lastImageHash;
    private static TerrainOverlayRenderer instance;
    private TerrainOverlayRenderer() {}
    public static void register() { WorldRenderEvents.AFTER_ENTITIES.register(TerrainOverlayRenderer::render); }

    private static void render(WorldRenderContext ctx) {
        OverlayConfig c = OverlayService.getConfig();
        BufferedImage image = OverlayService.getImage();
        if (!c.enabled || image == null || ctx.world() == null || ctx.matrixStack() == null) return;
        long tick = ctx.world().getTime();
        int imageHash = System.identityHashCode(image);
        if (lastWorld != ctx.world() || lastImageHash != imageHash || lastBuildTick == Long.MIN_VALUE || tick - lastBuildTick >= 20) {
            rebuild(ctx, c, image);
            lastWorld = ctx.world(); lastImageHash = imageHash; lastBuildTick = tick;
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
        int step = c.sampleSpacingPixels;
        long quads = (long)((image.getWidth()+step-1)/step) * ((image.getHeight()+step-1)/step);
        if (quads > 250_000L) { mesh = new float[0]; return; }
        float[] out = new float[(int)(quads * 20L)];
        int p = 0;
        for (int py=0; py<image.getHeight(); py+=step) {
            int py2=Math.min(py+step,image.getHeight());
            for (int px=0; px<image.getWidth(); px+=step) {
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
