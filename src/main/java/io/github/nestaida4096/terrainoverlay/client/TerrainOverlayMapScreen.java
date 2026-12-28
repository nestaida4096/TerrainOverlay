package io.github.nestaida4096.terrainoverlay.client;

import io.github.nestaida4096.terrainoverlay.OverlayConfig;
import io.github.nestaida4096.terrainoverlay.OverlayGeoTransform;
import io.github.nestaida4096.terrainoverlay.OverlayService;
import io.github.nestaida4096.terrainoverlay.WaypointStore;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.world.Heightmap;

import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Locale;

public final class TerrainOverlayMapScreen extends Screen {
    private static final double MIN_ZOOM=0.10,MAX_ZOOM=12.0;
    private static final int TOP=28,BOTTOM=30;
    private final Screen parent;
    private double fitScale=1.0,zoom=1.0,panX,panY,lastX,lastY;
    private boolean dragging,contextOpen;
    private int contextX,contextY;
    private double contextWorldX,contextWorldY,contextWorldZ;

    public TerrainOverlayMapScreen(Screen parent){super(Text.translatable("screen.terrainoverlay.world_map"));this.parent=parent;}

    @Override protected void init(){
        BufferedImage image=OverlayService.getImage();
        if(image!=null){
            OverlayConfig c=OverlayService.getConfig();
            double mapWidth=mapWidth(c,image),mapHeight=mapHeight(c,image);
            fitScale=Math.max(0.000001,Math.min((width-48.0)/mapWidth,(height-TOP-BOTTOM-48.0)/mapHeight));
        }
        zoom=clamp(zoom,MIN_ZOOM,MAX_ZOOM);
    }

    private static double mapWidth(OverlayConfig c,BufferedImage image){
        return c.eastWestDistanceMeters>0?c.eastWestDistanceMeters:image.getWidth()*c.blocksPerPixel;
    }
    private static double mapHeight(OverlayConfig c,BufferedImage image){
        return c.northSouthDistanceMeters>0?c.northSouthDistanceMeters:image.getHeight()*c.blocksPerPixel;
    }
    private double mapScaleX(OverlayConfig c,BufferedImage image){return fitScale*zoom*mapWidth(c,image)/image.getWidth();}
    private double mapScaleY(OverlayConfig c,BufferedImage image){return fitScale*zoom*mapHeight(c,image)/image.getHeight();}
    private double originX(OverlayConfig c,BufferedImage image){return width/2.0+panX-mapWidth(c,image)*fitScale*zoom/2.0;}
    private double originY(OverlayConfig c,BufferedImage image){return (TOP+height-BOTTOM)/2.0+panY-mapHeight(c,image)*fitScale*zoom/2.0;}

    @Override public void close(){if(client!=null)client.setScreen(parent);}

    @Override public void render(DrawContext ctx,int mouseX,int mouseY,float delta){
        ctx.fill(0,0,width,height,0xFF171A1E);
        OverlayConfig cfg=OverlayService.getConfig();
        Identifier texture=OverlayService.getTextureId();
        BufferedImage image=OverlayService.getImage();
        if(cfg==null||texture==null||image==null){
            ctx.drawCenteredTextWithShadow(textRenderer,Text.translatable("screen.terrainoverlay.no_image"),width/2,height/2,0xFFFFFFFF);
            super.render(ctx,mouseX,mouseY,delta);return;
        }
        int bottom=height-BOTTOM;
        ctx.fill(0,TOP,width,bottom,0xFF25292E);
        double sx=mapScaleX(cfg,image),sy=mapScaleY(cfg,image),ox=originX(cfg,image),oy=originY(cfg,image);
        ctx.enableScissor(0,TOP,width,bottom);
        boolean uniform=true;
        for(int i=0;i<=8;i++) if(Math.abs(OverlayGeoTransform.horizontalScaleFactor(cfg,i/8.0)-1.0)>1.0e-9) uniform=false;
        if(uniform){
            ctx.drawTexture(texture,(int)Math.round(ox),(int)Math.round(oy),
                    Math.max(1,(int)Math.round(mapWidth(cfg,image)*fitScale*zoom)),
                    Math.max(1,(int)Math.round(mapHeight(cfg,image)*fitScale*zoom)),
                    0,0,image.getWidth(),image.getHeight(),image.getWidth(),image.getHeight());
        }else{
            // One-pixel overlap prevents fractional destination rounding from exposing horizontal seams.
            int stripRows=2;
            for(int py=0;py<image.getHeight();py+=stripRows){
                int py2=Math.min(py+stripRows,image.getHeight());
                double rowFactor=OverlayGeoTransform.horizontalScaleFactor(cfg,(py+py2)*0.5/image.getHeight());
                int y0=(int)Math.floor(oy+py*sy),y1=(int)Math.ceil(oy+py2*sy)+1;
                int rowWidth=Math.max(1,(int)Math.round(mapWidth(cfg,image)*fitScale*zoom*rowFactor));
                ctx.drawTexture(texture,(int)Math.round(ox),y0,rowWidth,Math.max(1,y1-y0),
                        0,py,image.getWidth(),py2-py,image.getWidth(),image.getHeight());
            }
        }

        // Player and waypoint positions use the same world-to-image transform as the terrain mesh.
        if(client!=null&&client.player!=null){
            double[] p=OverlayGeoTransform.toPixel(cfg,image.getWidth(),image.getHeight(),client.player.getX(),client.player.getZ());
            drawMapMarker(ctx,ox,oy,sx,sy,p[0],p[1],0xFFFF3030,7);
        }
        List<WaypointStore.Waypoint> points=WaypointStore.all();
        for(WaypointStore.Waypoint point:points){
            double[] p=OverlayGeoTransform.toPixel(cfg,image.getWidth(),image.getHeight(),point.x,point.z);
            drawMapMarker(ctx,ox,oy,sx,sy,p[0],p[1],0xFF000000|point.color,5);
            double mx=ox+p[0]*sx,my=oy+p[1]*sy;
            if(mx>=0&&mx<width&&my>=TOP&&my<bottom)
                ctx.drawTextWithShadow(textRenderer,point.name,(int)mx+7,(int)my-textRenderer.fontHeight/2,0xFFFFFFFF);
        }
        ctx.disableScissor();
        ctx.fill(0,0,width,TOP,0xE6000000);
        ctx.drawTextWithShadow(textRenderer,Text.translatable("screen.terrainoverlay.world_map"),10,9,0xFFFFFFFF);
        ctx.drawTextWithShadow(textRenderer,Text.translatable("screen.terrainoverlay.zoom",String.format(Locale.ROOT,"%.2fx",zoom)),width-105,9,0xFFFFFFFF);
        drawScaleBar(ctx,cfg,image,sx,bottom);
        ctx.fill(0,height-BOTTOM,width,height,0xE6000000);
        ctx.drawTextWithShadow(textRenderer,"左ドラッグ: 移動  ホイール: 拡大・縮小  右クリック: ウェイポイント / TP",10,height-20,0xFFFFFFFF);
        if(contextOpen) drawContextMenu(ctx);
        super.render(ctx,mouseX,mouseY,delta);
    }

    private void drawMapMarker(DrawContext ctx,double ox,double oy,double sx,double sy,double px,double py,int color,int radius){
        double mx=ox+px*sx,my=oy+py*sy;
        if(mx>=0&&mx<width&&my>=TOP&&my<height-BOTTOM){
            int x=(int)Math.round(mx),y=(int)Math.round(my);
            ctx.fill(x-radius-1,y-radius-1,x+radius+2,y+radius+2,0xFFFFFFFF);
            ctx.fill(x-radius,y-radius,x+radius+1,y+radius+1,color);
        }
    }

    private void drawScaleBar(DrawContext ctx,OverlayConfig cfg,BufferedImage image,double scaleX,int bottom){
        double metersPerScreenPixel=1.0/Math.max(1.0e-9,scaleX);
        double distance=niceDistance(110.0*metersPerScreenPixel);
        int len=Math.max(1,(int)Math.round(distance/metersPerScreenPixel)),x=16,y=bottom-24;
        ctx.fill(x-5,y-16,x+len+6,y+8,0xA9000000);
        ctx.fill(x,y,x+len,y+2,0xFFFFFFFF);ctx.fill(x,y-4,x+2,y+4,0xFFFFFFFF);ctx.fill(x+len-1,y-4,x+len+1,y+4,0xFFFFFFFF);
        String label=distance>=1000?String.format(Locale.ROOT,"%.2f km",distance/1000.0):String.format(Locale.ROOT,distance==Math.rint(distance)?"%.0f m":"%.1f m",distance);
        ctx.drawTextWithShadow(textRenderer,label,x,y-14,0xFFFFFFFF);
    }
    private static double niceDistance(double v){if(!Double.isFinite(v)||v<=0)return 1;double p=Math.pow(10,Math.floor(Math.log10(v))),n=v/p;return(n>=5?5:n>=2?2:1)*p;}

    private void drawContextMenu(DrawContext ctx){
        int w=142,h=44,x=Math.max(4,Math.min(contextX,width-w-4)),y=Math.max(TOP+4,Math.min(contextY,height-BOTTOM-h-4));
        ctx.fill(x,y,x+w,y+h,0xF020242A);ctx.fill(x,y,x+w,y+1,0xFFFFFFFF);
        ctx.drawTextWithShadow(textRenderer,"ウェイポイント登録",x+7,y+6,0xFFFFFFFF);
        ctx.drawTextWithShadow(textRenderer,"この地点へTP",x+7,y+25,0xFFFFFFFF);
    }

    @Override public boolean mouseClicked(double x,double y,int button){
        if(contextOpen){
            if(button==0){
                int mx=Math.max(4,Math.min(contextX,width-146)),my=Math.max(TOP+4,Math.min(contextY,height-BOTTOM-48));
                if(x>=mx&&x<=mx+142&&y>=my&&y<=my+44){
                    contextOpen=false;
                    if(y<my+22){
                        client.setScreen(new WaypointEditScreen(this,contextWorldX,contextWorldY,contextWorldZ,()->{}));
                    }else{
                        client.player.networkHandler.sendChatCommand(String.format(Locale.ROOT,"tp @s %.3f %.3f %.3f",contextWorldX,contextWorldY,contextWorldZ));
                        close();
                    }
                    return true;
                }
            }
            contextOpen=false;
        }
        if(button==1&&y>=TOP&&y<height-BOTTOM){
            BufferedImage image=OverlayService.getImage();OverlayConfig cfg=OverlayService.getConfig();
            if(image==null||client==null||client.world==null)return true;
            double sx=mapScaleX(cfg,image),sy=mapScaleY(cfg,image),ox=originX(cfg,image),oy=originY(cfg,image);
            double py=(y-oy)/sy,px=(x-ox)/sx;
            double rowFactor=OverlayGeoTransform.horizontalScaleFactor(cfg,py/image.getHeight());
            px/=Math.max(1.0e-9,rowFactor);
            var world=OverlayGeoTransform.toWorld(cfg,image.getWidth(),image.getHeight(),px,py);
            contextWorldX=world.x();contextWorldZ=world.z();
            contextWorldY=client.world.getTopY(Heightmap.Type.WORLD_SURFACE,(int)Math.floor(world.x()),(int)Math.floor(world.z()))+1.0;
            contextX=(int)x;contextY=(int)y;contextOpen=true;return true;
        }
        if(button==0&&y>=TOP&&y<height-BOTTOM){dragging=true;lastX=x;lastY=y;return true;}
        return super.mouseClicked(x,y,button);
    }
    @Override public boolean mouseReleased(double x,double y,int button){if(button==0&&dragging){dragging=false;return true;}return super.mouseReleased(x,y,button);}
    @Override public boolean mouseDragged(double x,double y,int button,double dx,double dy){if(dragging&&button==0){panX+=x-lastX;panY+=y-lastY;lastX=x;lastY=y;return true;}return super.mouseDragged(x,y,button,dx,dy);}

    @Override public boolean mouseScrolled(double x,double y,double amount){
        BufferedImage image=OverlayService.getImage();if(image==null||amount==0)return true;
        OverlayConfig cfg=OverlayService.getConfig();
        double oldZoom=zoom,newZoom=clamp(zoom*Math.pow(1.2,amount),MIN_ZOOM,MAX_ZOOM);if(newZoom==zoom)return true;
        double oldSx=mapScaleX(cfg,image),oldSy=mapScaleY(cfg,image),oldOx=originX(cfg,image),oldOy=originY(cfg,image);
        double ix=(x-oldOx)/oldSx,iy=(y-oldOy)/oldSy;
        zoom=newZoom;
        double newSx=mapScaleX(cfg,image),newSy=mapScaleY(cfg,image);
        double centerX=width/2.0,centerY=(TOP+height-BOTTOM)/2.0;
        panX=x-ix*newSx-(centerX-mapWidth(cfg,image)*fitScale*zoom/2.0);
        panY=y-iy*newSy-(centerY-mapHeight(cfg,image)*fitScale*zoom/2.0);
        return true;
    }
    private static double clamp(double v,double min,double max){return Math.max(min,Math.min(max,v));}
}
