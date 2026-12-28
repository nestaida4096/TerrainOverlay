package io.github.nestaida4096.terrainoverlay.client;

import io.github.nestaida4096.terrainoverlay.OverlayConfig;
import io.github.nestaida4096.terrainoverlay.OverlayGeoTransform;
import io.github.nestaida4096.terrainoverlay.OverlayService;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import java.awt.image.BufferedImage;

public final class TerrainOverlayMapScreen extends Screen {
    private static final double MIN_ZOOM=0.10,MAX_ZOOM=12.0;
    private static final int TOP=28,BOTTOM=30;
    private final Screen parent;
    private double fitScale=1.0,zoom=1.0,panX,panY,lastX,lastY;
    private boolean dragging;
    public TerrainOverlayMapScreen(Screen parent){super(Text.translatable("screen.terrainoverlay.world_map"));this.parent=parent;}
    @Override protected void init(){
        BufferedImage image=OverlayService.getImage();
        if(image!=null){
            double projectedWidth=image.getWidth()*OverlayGeoTransform.maxHorizontalScaleFactor(OverlayService.getConfig());
            fitScale=Math.max(0.000001,Math.min((width-32.0)/projectedWidth,(height-TOP-BOTTOM-32.0)/image.getHeight()));
        }
        zoom=clamp(zoom,MIN_ZOOM,MAX_ZOOM);
    }
    @Override public void close(){if(client!=null)client.setScreen(parent);}
    @Override public void render(DrawContext ctx,int mouseX,int mouseY,float delta){
        ctx.fill(0,0,width,height,0xFF171A1E);OverlayConfig cfg=OverlayService.getConfig();
        Identifier texture=OverlayService.getTextureId();BufferedImage image=OverlayService.getImage();
        if(cfg==null||texture==null||image==null){ctx.drawCenteredTextWithShadow(textRenderer,Text.translatable("screen.terrainoverlay.no_image"),width/2,height/2,0xFFFFFFFF);super.render(ctx,mouseX,mouseY,delta);return;}
        int bottom=height-BOTTOM;ctx.fill(0,TOP,width,bottom,0xFF25292E);
        double scale=fitScale*zoom,dw=image.getWidth()*scale,dh=image.getHeight()*scale;
        double ox=width/2.0+panX-dw/2.0,oy=(TOP+bottom)/2.0+panY-dh/2.0;
        ctx.enableScissor(0,TOP,width,bottom);
        int stripRows=4;
        for(int py=0;py<image.getHeight();py+=stripRows){
            int py2=Math.min(py+stripRows,image.getHeight());
            double rowFactor=OverlayGeoTransform.horizontalScaleFactor(cfg,(py+py2)*0.5/image.getHeight());
            int rowWidth=Math.max(1,(int)Math.round(dw*rowFactor));
            ctx.drawTexture(texture,(int)Math.round(ox),(int)Math.round(oy+py*scale),rowWidth,
                    Math.max(1,(int)Math.round((py2-py)*scale)),0,py,image.getWidth(),py2-py,image.getWidth(),image.getHeight());
        }
        if(client!=null&&client.player!=null){
            double[] pixel=OverlayGeoTransform.toPixel(cfg,image.getWidth(),image.getHeight(),client.player.getX(),client.player.getZ());
            double rowFactor=OverlayGeoTransform.horizontalScaleFactor(cfg,pixel[1]/image.getHeight());
            double mx=ox+pixel[0]*scale*rowFactor,my=oy+pixel[1]*scale;
            if(mx>=0&&mx<width&&my>=TOP&&my<bottom){int x=(int)Math.round(mx),y=(int)Math.round(my);ctx.fill(x-7,y-7,x+8,y+8,0xFFFFFFFF);ctx.fill(x-4,y-4,x+5,y+5,0xFFFF3030);}
        }
        ctx.disableScissor();ctx.fill(0,0,width,TOP,0xE6000000);
        ctx.drawTextWithShadow(textRenderer,Text.translatable("screen.terrainoverlay.world_map"),10,9,0xFFFFFFFF);
        ctx.drawTextWithShadow(textRenderer,Text.translatable("screen.terrainoverlay.zoom",String.format(java.util.Locale.ROOT,"%.2fx",zoom)),width-105,9,0xFFFFFFFF);
        drawScaleBar(ctx,cfg,scale,bottom);ctx.fill(0,height-BOTTOM,width,height,0xE6000000);
        ctx.drawTextWithShadow(textRenderer,Text.translatable("screen.terrainoverlay.map_controls"),10,height-20,0xFFFFFFFF);
        super.render(ctx,mouseX,mouseY,delta);
    }
    private void drawScaleBar(DrawContext ctx,OverlayConfig cfg,double scale,int bottom){
        double metersPerPixel=scale*(cfg.eastWestDistanceMeters>0?cfg.eastWestDistanceMeters/(OverlayService.getImage().getWidth()):cfg.blocksPerPixel);
        if(!Double.isFinite(metersPerPixel)||metersPerPixel<=0)return;
        double distance=niceDistance(110.0/metersPerPixel);int len=Math.max(1,(int)Math.round(distance/metersPerPixel)),x=16,y=bottom-24;
        ctx.fill(x-5,y-16,x+len+6,y+8,0xA9000000);ctx.fill(x,y,x+len,y+2,0xFFFFFFFF);ctx.fill(x,y-4,x+2,y+4,0xFFFFFFFF);ctx.fill(x+len-1,y-4,x+len+1,y+4,0xFFFFFFFF);
        String label=distance>=1000?String.format(java.util.Locale.ROOT,"%.2f km",distance/1000.0):String.format(java.util.Locale.ROOT,distance==Math.rint(distance)?"%.0f m":"%.1f m",distance);
        ctx.drawTextWithShadow(textRenderer,label,x,y-14,0xFFFFFFFF);
    }
    private static double niceDistance(double v){if(!Double.isFinite(v)||v<=0)return 1;double p=Math.pow(10,Math.floor(Math.log10(v))),n=v/p;return(n>=5?5:n>=2?2:1)*p;}
    @Override public boolean mouseClicked(double x,double y,int button){if(button==0&&y>=TOP&&y<height-BOTTOM){dragging=true;lastX=x;lastY=y;return true;}return super.mouseClicked(x,y,button);}
    @Override public boolean mouseReleased(double x,double y,int button){if(button==0&&dragging){dragging=false;return true;}return super.mouseReleased(x,y,button);}
    @Override public boolean mouseDragged(double x,double y,int button,double dx,double dy){if(dragging&&button==0){panX+=x-lastX;panY+=y-lastY;lastX=x;lastY=y;return true;}return super.mouseDragged(x,y,button,dx,dy);}
    @Override public boolean mouseScrolled(double x,double y,double amount){
        BufferedImage image=OverlayService.getImage();if(image==null||amount==0)return true;
        double old=fitScale*zoom,newZoom=clamp(zoom*Math.pow(1.2,amount),MIN_ZOOM,MAX_ZOOM);if(newZoom==zoom)return true;
        double next=fitScale*newZoom,centerY=(TOP+height-BOTTOM)/2.0;
        double oldX=width/2.0+panX-image.getWidth()*old/2.0,oldY=centerY+panY-image.getHeight()*old/2.0;
        double ix=(x-oldX)/old,iy=(y-oldY)/old,newX=x-ix*next,newY=y-iy*next;
        panX=newX-(width/2.0-image.getWidth()*next/2.0);panY=newY-(centerY-image.getHeight()*next/2.0);zoom=newZoom;return true;
    }
    private static double clamp(double v,double min,double max){return Math.max(min,Math.min(max,v));}
}