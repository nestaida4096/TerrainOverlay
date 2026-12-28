package io.github.nestaida4096.terrainoverlay.client;

import io.github.nestaida4096.terrainoverlay.OverlayConfig;
import io.github.nestaida4096.terrainoverlay.OverlayScaleCalculator;
import io.github.nestaida4096.terrainoverlay.OverlayService;
import io.github.nestaida4096.terrainoverlay.TerrainOverlay;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import java.awt.image.BufferedImage;
import java.util.Locale;

public final class OverlayConfigScreen extends Screen {
    private final Screen parent;
    private TextFieldWidget image,x,z,scale,distance,eastWest,northSouth,northLat,southLat,projection,spacing,offset,opacity;
    private boolean enabled;
    private String status="";
    public OverlayConfigScreen(Screen parent){super(Text.literal("TerrainOverlay Settings"));this.parent=parent;}

    @Override protected void init(){
        OverlayConfig c=OverlayService.getConfig();enabled=c.enabled;BufferedImage loaded=OverlayService.getImage();
        int l=width/2-154,r=width/2+8,y=height/2-190;
        image=field(l,y,300,c.image);y+=27;
        x=field(l,y,146,Double.toString(c.anchorX));z=field(r,y,146,Double.toString(c.anchorZ));y+=27;
        eastWest=field(l,y,146,Double.toString(c.eastWestDistanceMeters));northSouth=field(r,y,146,Double.toString(c.northSouthDistanceMeters));y+=27;
        northLat=field(l,y,146,c.northLatitude != null?Double.toString(c.northLatitude):"");
        southLat=field(r,y,146,c.southLatitude != null?Double.toString(c.southLatitude):"");y+=27;
        projection=field(l,y,146,c.projection);spacing=field(r,y,146,Integer.toString(c.sampleSpacingPixels));y+=27;
        scale=field(l,y,146,Double.toString(c.blocksPerPixel));
        distance=field(r,y,146,loaded==null?"":Double.toString(c.eastWestDistanceMeters>0.0?c.eastWestDistanceMeters:loaded.getWidth()*c.blocksPerPixel));y+=27;
        offset=field(l,y,146,Double.toString(c.verticalOffset));opacity=field(r,y,146,Float.toString(c.opacity));y+=30;
        addDrawableChild(image);addDrawableChild(x);addDrawableChild(z);addDrawableChild(eastWest);addDrawableChild(northSouth);
        addDrawableChild(northLat);addDrawableChild(southLat);addDrawableChild(projection);addDrawableChild(spacing);
        addDrawableChild(scale);addDrawableChild(distance);addDrawableChild(offset);addDrawableChild(opacity);
        addDrawableChild(ButtonWidget.builder(Text.translatable("screen.terrainoverlay.calculate_scale"),b->calculateScale())
                .dimensions(l,y,146,20).build());
        addDrawableChild(ButtonWidget.builder(enabledText(),b->{enabled=!enabled;b.setMessage(enabledText());})
                .dimensions(r,y,146,20).build());y+=25;
        addDrawableChild(ButtonWidget.builder(Text.literal("Save and Apply"),b->save()).dimensions(l,y,146,20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Cancel"),b->close()).dimensions(r,y,146,20).build());
    }
    private TextFieldWidget field(int x,int y,int w,String value){TextFieldWidget f=new TextFieldWidget(textRenderer,x,y,w,20,Text.empty());f.setMaxLength(256);f.setText(value);return f;}
    private Text enabledText(){return Text.literal("Overlay: "+(enabled?"Enabled":"Disabled"));}
    private void calculateScale(){
        try{
            BufferedImage loaded=OverlayService.getImage();if(loaded==null)throw new IllegalStateException("Load a valid image before calculating the scale.");
            double meters=Double.parseDouble(distance.getText().trim());
            double bpp=OverlayScaleCalculator.calculateBlocksPerPixel(meters,loaded.getWidth());
            eastWest.setText(String.format(Locale.ROOT,"%.8f",meters));
            scale.setText(String.format(Locale.ROOT,"%.8f",bpp));
            status=String.format(Locale.ROOT,"East-west distance: %.2f m; %.8f blocks/pixel at center.",meters,bpp);
        }catch(Exception e){status="Scale calculation error: "+e.getMessage();}
    }
    private void save(){
        try{
            OverlayConfig c=new OverlayConfig();c.image=image.getText().trim();c.anchorX=Double.parseDouble(x.getText().trim());c.anchorZ=Double.parseDouble(z.getText().trim());
            c.blocksPerPixel=Double.parseDouble(scale.getText().trim());c.eastWestDistanceMeters=parseOptionalDistance(eastWest.getText());
            c.northSouthDistanceMeters=parseOptionalDistance(northSouth.getText());
            c.northLatitude=parseOptionalLatitude(northLat.getText());c.southLatitude=parseOptionalLatitude(southLat.getText());
            c.projection=projection.getText().trim().toUpperCase(Locale.ROOT);c.sampleSpacingPixels=Integer.parseInt(spacing.getText().trim());
            c.verticalOffset=Double.parseDouble(offset.getText().trim());c.opacity=Float.parseFloat(opacity.getText().trim());c.enabled=enabled;
            c.validate();OverlayService.saveAndReload(c);status=OverlayService.getImage()==null?"Saved; image not found.":"Settings saved and applied.";
        }catch(Exception e){status="Error: "+e.getMessage();TerrainOverlay.LOGGER.error("Could not save overlay settings.",e);}
    }
    private static double parseOptionalDistance(String value){return value.trim().isEmpty()?0.0:Double.parseDouble(value.trim());}
    private static Double parseOptionalLatitude(String value){return value.trim().isEmpty()?null:Double.parseDouble(value.trim());}
    @Override public void render(DrawContext ctx,int mouseX,int mouseY,float delta){
        renderBackground(ctx);int l=width/2-154,r=width/2+8,y=height/2-206;
        ctx.drawCenteredTextWithShadow(textRenderer,title,width/2,y-17,0xFFFFFF);
        ctx.drawTextWithShadow(textRenderer,"Image filename",l,y,0xAAAAAA);
        ctx.drawTextWithShadow(textRenderer,"Top-left X / Z",l,y+27,0xAAAAAA);
        ctx.drawTextWithShadow(textRenderer,"East-west / north-south distance (m)",l,y+54,0xAAAAAA);
        ctx.drawTextWithShadow(textRenderer,"North / south latitude (degrees)",l,y+81,0xAAAAAA);
        ctx.drawTextWithShadow(textRenderer,"Projection / sample spacing (px)",l,y+108,0xAAAAAA);
        ctx.drawTextWithShadow(textRenderer,"Legacy blocks-per-pixel / calculator input (m)",l,y+135,0xAAAAAA);
        ctx.drawTextWithShadow(textRenderer,"Surface offset / opacity",l,y+162,0xAAAAAA);
        super.render(ctx,mouseX,mouseY,delta);
        if(!status.isEmpty())ctx.drawCenteredTextWithShadow(textRenderer,status,width/2,height-28,0xFFFFFF);
    }
    @Override public void close(){if(client!=null)client.setScreen(parent);}
}