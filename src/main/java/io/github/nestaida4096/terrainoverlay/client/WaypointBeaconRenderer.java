package io.github.nestaida4096.terrainoverlay.client;

import com.mojang.blaze3d.systems.RenderSystem;
import io.github.nestaida4096.terrainoverlay.WaypointStore;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import org.joml.Matrix4f;

import java.util.List;

/** Unoccluded, high-contrast waypoint beams; the HUD supplies their names and bearings at long range. */
public final class WaypointBeaconRenderer {
    private static final double MAX_DISTANCE = 50_000.0;
    private WaypointBeaconRenderer() {}

    public static void register() { WorldRenderEvents.AFTER_ENTITIES.register(WaypointBeaconRenderer::render); }

    private static void render(WorldRenderContext context) {
        if (context.world() == null || context.matrixStack() == null) return;
        List<WaypointStore.Waypoint> points = WaypointStore.all();
        if (points.isEmpty()) return;
        double cx = context.camera().getPos().x, cy = context.camera().getPos().y, cz = context.camera().getPos().z;
        int bottom = context.world().getBottomY();
        int top = context.world().getTopY();
        var matrices = context.matrixStack();
        matrices.push();
        matrices.translate(-cx, -cy, -cz);
        Matrix4f matrix = matrices.peek().getPositionMatrix();

        RenderSystem.disableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.lineWidth(3.0F);
        RenderSystem.setShader(GameRenderer::getPositionColorProgram);
        BufferBuilder buffer = Tessellator.getInstance().getBuffer();
        buffer.begin(VertexFormat.DrawMode.LINES, VertexFormats.POSITION_COLOR);
        for (WaypointStore.Waypoint point : points) {
            double dx = point.x - cx, dz = point.z - cz;
            if (dx * dx + dz * dz > MAX_DISTANCE * MAX_DISTANCE) continue;
            float red = ((point.color >> 16) & 255) / 255.0F;
            float green = ((point.color >> 8) & 255) / 255.0F;
            float blue = (point.color & 255) / 255.0F;
            float x = (float) point.x, z = (float) point.z;
            float y0 = bottom + 1.0F, y1 = top;
            // White outer beam plus the user-selected RGB core.
            buffer.vertex(matrix, x, y0, z).color(1.0F, 1.0F, 1.0F, 0.95F).next();
            buffer.vertex(matrix, x, y1, z).color(1.0F, 1.0F, 1.0F, 0.95F).next();
            buffer.vertex(matrix, x, y0, z).color(red, green, blue, 1.0F).next();
            buffer.vertex(matrix, x, y1, z).color(red, green, blue, 1.0F).next();
        }
        BufferRenderer.drawWithGlobalProgram(buffer.end());
        RenderSystem.lineWidth(1.0F);
        RenderSystem.disableBlend();
        RenderSystem.enableDepthTest();
        matrices.pop();
    }
}
