package io.github.nestaida4096.terrainoverlay.client;

import io.github.nestaida4096.terrainoverlay.WaypointStore;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.util.List;
import java.util.Locale;

public final class WaypointManagerScreen extends Screen {
    private static final int PAGE_SIZE=7;
    private final Screen parent;
    private int page=0;
    private String error="";
    public WaypointManagerScreen(Screen parent){super(Text.literal("ウェイポイント一覧"));this.parent=parent;}

    @Override protected void init(){rebuild();}
    private void rebuild(){
        clearChildren();
        List<WaypointStore.Waypoint> points=WaypointStore.all();
        int pages=Math.max(1,(points.size()+PAGE_SIZE-1)/PAGE_SIZE);page=Math.max(0,Math.min(page,pages-1));
        int left=width/2-205,top=42;
        for(int i=page*PAGE_SIZE;i<Math.min(points.size(),(page+1)*PAGE_SIZE);i++){
            WaypointStore.Waypoint p=points.get(i);int row=i-page*PAGE_SIZE,y=top+row*34;
            addDrawableChild(ButtonWidget.builder(Text.literal("編集"),b->client.setScreen(new WaypointEditScreen(this,p,()->rebuild()))).dimensions(left+276,y,55,25).build());
            addDrawableChild(ButtonWidget.builder(Text.literal("削除"),b->client.setScreen(new WaypointDeleteConfirmScreen(this,p,()->{error="";rebuild();}))).dimensions(left+337,y,55,25).build());
        }
        addDrawableChild(ButtonWidget.builder(Text.literal("前へ"),b->{page--;rebuild();}).dimensions(width/2-130,height-38,60,20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal((page+1)+" / "+pages),b->{}).dimensions(width/2-65,height-38,70,20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("次へ"),b->{page++;rebuild();}).dimensions(width/2+10,height-38,60,20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("閉じる"),b->close()).dimensions(width/2+85,height-38,70,20).build());
    }
    @Override public void render(DrawContext ctx,int mouseX,int mouseY,float delta){
        renderBackground(ctx);ctx.drawCenteredTextWithShadow(textRenderer,title,width/2,16,0xFFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer,"このワールド・ディメンションのウェイポイント: "+WaypointStore.all().size(),width/2,29,0xBBBBBB);
        List<WaypointStore.Waypoint> points=WaypointStore.all();
        if(points.isEmpty())ctx.drawCenteredTextWithShadow(textRenderer,"登録されていません",width/2,height/2,0xAAAAAA);
        int left=width/2-205,top=42;
        for(int i=page*PAGE_SIZE;i<Math.min(points.size(),(page+1)*PAGE_SIZE);i++){
            WaypointStore.Waypoint p=points.get(i);int y=top+(i-page*PAGE_SIZE)*34;
            ctx.fill(left,y+4,left+12,y+16,0xFF000000|p.color);
            ctx.drawTextWithShadow(textRenderer,p.name+"  X "+Math.round(p.x)+"  Y "+Math.round(p.y)+"  Z "+Math.round(p.z),left+18,y+7,0xFFFFFFFF);
        }
        if(!error.isEmpty())ctx.drawCenteredTextWithShadow(textRenderer,error,width/2,height-55,0xFFFF5555);
        super.render(ctx,mouseX,mouseY,delta);
    }
    @Override public void close(){if(client!=null)client.setScreen(parent);}
}