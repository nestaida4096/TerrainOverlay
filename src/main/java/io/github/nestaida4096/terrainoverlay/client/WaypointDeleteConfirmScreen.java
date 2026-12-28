package io.github.nestaida4096.terrainoverlay.client;

import io.github.nestaida4096.terrainoverlay.WaypointStore;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public final class WaypointDeleteConfirmScreen extends Screen {
    private final Screen parent;
    private final WaypointStore.Waypoint point;
    private final Runnable onDeleted;
    private String error="";
    public WaypointDeleteConfirmScreen(Screen parent,WaypointStore.Waypoint point,Runnable onDeleted){
        super(Text.literal("削除の確認"));this.parent=parent;this.point=point;this.onDeleted=onDeleted;
    }
    @Override protected void init(){
        int left=width/2-105,top=height/2+18;
        addDrawableChild(ButtonWidget.builder(Text.literal("削除する"),b->delete()).dimensions(left,top,100,20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("キャンセル"),b->close()).dimensions(left+110,top,100,20).build());
    }
    private void delete(){
        try{WaypointStore.remove(point);if(onDeleted!=null)onDeleted.run();close();}
        catch(Exception e){error=e.getMessage()==null?"削除に失敗しました。":e.getMessage();}
    }
    @Override public void render(DrawContext ctx,int mouseX,int mouseY,float delta){
        renderBackground(ctx);
        ctx.drawCenteredTextWithShadow(textRenderer,"「"+point.name+"」を削除しますか？",width/2,height/2-20,0xFFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer,"この操作は取り消せません。",width/2,height/2,0xFFFF7777);
        if(!error.isEmpty())ctx.drawCenteredTextWithShadow(textRenderer,error,width/2,height/2+55,0xFFFF5555);
        super.render(ctx,mouseX,mouseY,delta);
    }
    @Override public void close(){if(client!=null)client.setScreen(parent);}
}