package io.github.nestaida4096.terrainoverlay.client;

import io.github.nestaida4096.terrainoverlay.WaypointStore;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.util.Locale;

public final class WaypointEditScreen extends Screen {
    private final Screen parent;
    private final WaypointStore.Waypoint editing;
    private final double initialX, initialY, initialZ;
    private final Runnable onSaved;
    private TextFieldWidget name, xField, yField, zField, rgb;
    private String error = "";

    public WaypointEditScreen(Screen parent, double x, double y, double z, Runnable onSaved) {
        this(parent, null, x, y, z, onSaved);
    }
    public WaypointEditScreen(Screen parent, WaypointStore.Waypoint editing, Runnable onSaved) {
        this(parent, editing, editing.x, editing.y, editing.z, onSaved);
    }
    private WaypointEditScreen(Screen parent, WaypointStore.Waypoint editing, double x, double y, double z, Runnable onSaved) {
        super(Text.literal(editing == null ? "ウェイポイント登録" : "ウェイポイント編集"));
        this.parent=parent;this.editing=editing;this.initialX=x;this.initialY=y;this.initialZ=z;this.onSaved=onSaved;
    }

    @Override protected void init() {
        int left=width/2-125,top=height/2-104;
        name=field(left,top,Text.literal("名称"),48);
        xField=field(left,top+42,Text.literal("X"),32);
        yField=field(left,top+84,Text.literal("Y"),32);
        zField=field(left,top+126,Text.literal("Z"),32);
        rgb=field(left,top+168,Text.literal("RGB"),6);
        name.setText(editing==null?"":editing.name);
        xField.setText(number(editing==null?initialX:editing.x));
        yField.setText(number(editing==null?initialY:editing.y));
        zField.setText(number(editing==null?initialZ:editing.z));
        rgb.setText(editing==null?"":String.format(Locale.ROOT,"%06X",editing.color));
        addDrawableChild(name);addDrawableChild(xField);addDrawableChild(yField);addDrawableChild(zField);addDrawableChild(rgb);
        addDrawableChild(ButtonWidget.builder(Text.literal(editing==null?"登録":"保存"),b->save()).dimensions(left,top+208,120,20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("キャンセル"),b->close()).dimensions(left+130,top+208,120,20).build());
        setInitialFocus(name);
    }
    private TextFieldWidget field(int x,int y,Text label,int max){TextFieldWidget f=new TextFieldWidget(textRenderer,x,y,250,20,label);f.setMaxLength(max);return f;}
    private static String number(double v){return String.format(Locale.ROOT,"%.3f",v);}
    private void save(){
        try{
            String value=rgb.getText().trim().replace("#","").replace("0x","");
            Integer color=null;
            if(!value.isEmpty()){if(!value.matches("(?i)[0-9a-f]{6}"))throw new IllegalArgumentException("RGBは6桁の16進数で入力してください。");color=Integer.parseInt(value,16);}
            double x=Double.parseDouble(xField.getText()),y=Double.parseDouble(yField.getText()),z=Double.parseDouble(zField.getText());
            if(editing==null)WaypointStore.add(name.getText(),x,y,z,color);
            else WaypointStore.update(editing,name.getText(),x,y,z,color);
            if(onSaved!=null)onSaved.run();close();
        }catch(Exception e){error=e.getMessage()==null?"保存に失敗しました。":e.getMessage();}
    }
    @Override public void render(DrawContext ctx,int mouseX,int mouseY,float delta){
        renderBackground(ctx);int left=width/2-125,top=height/2-124;
        ctx.drawCenteredTextWithShadow(textRenderer,title,width/2,top,0xFFFFFF);
        ctx.drawTextWithShadow(textRenderer,"名称",left,top+20,0xFFFFFF);
        ctx.drawTextWithShadow(textRenderer,"X",left,top+62,0xFFFFFF);
        ctx.drawTextWithShadow(textRenderer,"Y",left,top+104,0xFFFFFF);
        ctx.drawTextWithShadow(textRenderer,"Z",left,top+146,0xFFFFFF);
        ctx.drawTextWithShadow(textRenderer,"RGB (6桁・空欄なら新規登録時ランダム)",left,top+188,0xFFFFFF);
        super.render(ctx,mouseX,mouseY,delta);
        if(!error.isEmpty())ctx.drawCenteredTextWithShadow(textRenderer,error,width/2,height/2+125,0xFFFF5555);
    }
    @Override public void close(){if(client!=null)client.setScreen(parent);}
}