package io.github.nestaida4096.terrainoverlay.client;

import io.github.nestaida4096.terrainoverlay.OverlayConfig;
import io.github.nestaida4096.terrainoverlay.OverlayGeoTransform;
import io.github.nestaida4096.terrainoverlay.OverlayService;
import io.github.nestaida4096.terrainoverlay.WaypointStore;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;

import java.util.Locale;

public final class TerrainOverlayHud {
    private static final int VIEW_SIZE=152,MARGIN=8,FRAME=3;
    private static final double MIN_ZOOM=0.25,MAX_ZOOM=8.0;
    private static boolean visible=true;private static double zoom=1.0;
    private TerrainOverlayHud(){}
    public static void register(){HudRenderCallback.EVENT.register(TerrainOverlayHud::render);}
    public static void toggle(){visible=!visible;}public static boolean isVisible(){return visible;}
    public static double getZoom(){return zoom;}public static void zoomIn(){zoom=Math.min(MAX_ZOOM,zoom*1.25);}public static void zoomOut(){zoom=Math.max(MIN_ZOOM,zoom/1.25);}
    private static void render(DrawContext context,float tickDelta){
        MinecraftClient client=MinecraftClient.getInstance();if(client.player==null||client.world==null)return;
        OverlayConfig config=OverlayService.getConfig();Identifier texture=OverlayService.getTextureId();java.awt.image.BufferedImage image=OverlayService.getImage();
        if(visible&&config!=null&&texture!=null&&image!=null){
            int left=MARGIN,top=MARGIN,outer=VIEW_SIZE+FRAME*2;context.fill(left,top,left+outer,top+outer,0xC9000000);
            context.fill(left+1,top+1,left+outer-1,top+outer-1,0xFFB8B8B8);int vl=left+FRAME,vt=top+FRAME;
            context.fill(vl,vt,vl+VIEW_SIZE,vt+VIEW_SIZE,0xFF202020);
            double[] p=OverlayGeoTransform.toPixel(config,image.getWidth(),image.getHeight(),client.player.getX(),client.player.getZ());
            double playerRowScale=OverlayGeoTransform.horizontalScaleFactor(config,p[1]/image.getHeight());
            double dx=vl+VIEW_SIZE/2.0-p[0]*zoom*playerRowScale,dy=vt+VIEW_SIZE/2.0-p[1]*zoom;
            int dw=Math.max(1,(int)Math.round(image.getWidth()*zoom)),dh=Math.max(1,(int)Math.round(image.getHeight()*zoom));
            context.enableScissor(vl,vt,vl+VIEW_SIZE,vt+VIEW_SIZE);
            boolean rowDependentScale = config.northLatitude != null && config.southLatitude != null
                    && !"ARNIS_LOCAL".equals(config.projection);
            if (!rowDependentScale) {
                // The common path (including Arnis Local) needs exactly one texture draw call.
                context.drawTexture(texture, (int)Math.round(dx), (int)Math.round(dy), dw, dh,
                        0, 0, image.getWidth(), image.getHeight(), image.getWidth(), image.getHeight());
            } else {
                // Geographic correction is still supported, but batch many source rows per draw.
                final int stripRows = 32;
                for (int py = 0; py < image.getHeight(); py += stripRows) {
                    int py2 = Math.min(py + stripRows, image.getHeight());
                    double rowFactor = OverlayGeoTransform.horizontalScaleFactor(config,
                            (py + py2) * 0.5 / image.getHeight());
                    int y0 = (int)Math.floor(dy + py * zoom);
                    int y1 = (int)Math.ceil(dy + py2 * zoom) + 1;
                    int rowWidth = Math.max(1, (int)Math.round(dw * rowFactor));
                    context.drawTexture(texture, (int)Math.round(dx), y0, rowWidth, Math.max(1, y1 - y0),
                            0, py, image.getWidth(), py2 - py, image.getWidth(), image.getHeight());
                }
            }
            context.disableScissor();int mx=vl+VIEW_SIZE/2,my=vt+VIEW_SIZE/2;
            context.fill(mx-5,my-5,mx+6,my+6,0xFFFFFFFF);context.fill(mx-3,my-3,mx+4,my+4,0xFFFF3030);
            context.drawTextWithShadow(client.textRenderer,"N",left+outer-10,top+4,0xFFFFFFFF);
            context.drawTextWithShadow(client.textRenderer,String.format(Locale.ROOT,"%.2fx",zoom),left+5,top+outer-12,0xFFFFFFFF);
        }
        // Persistent direction/distance indicator stays visible even when the waypoint is far outside render distance.
        WaypointStore.Waypoint nearest=WaypointStore.nearest(client.player.getX(),client.player.getZ());
        if(nearest!=null){
            double dx=nearest.x-client.player.getX(),dz=nearest.z-client.player.getZ();
            double distance=Math.hypot(dx,dz);
            double bearing=Math.toDegrees(Math.atan2(-dx,dz));
            double relative=((bearing-client.player.getYaw()+540.0)%360.0)-180.0;
            String arrow=relative>=-22.5&&relative<22.5?"↑":relative<67.5?"↖":relative<112.5?"←":relative<157.5?"↙":relative>=157.5||relative< -157.5?"↓":relative< -112.5?"↘":relative< -67.5?"→":"↗";
            String distanceText=distance>=1000?String.format(Locale.ROOT,"%.1f km",distance/1000.0):String.format(Locale.ROOT,"%.0f m",distance);
            int color=0xFF000000|nearest.color;
            context.fill(7,VIEW_SIZE+20,Math.min(client.getWindow().getScaledWidth()-7,220),VIEW_SIZE+43,0xB9000000);
            context.fill(9,VIEW_SIZE+22,17,VIEW_SIZE+40,color);
            context.drawTextWithShadow(client.textRenderer,arrow+" "+nearest.name+"  "+distanceText,22,VIEW_SIZE+27,0xFFFFFFFF);
        }
    }
}
