package io.github.nestaida4096.terrainoverlay.client;

import io.github.nestaida4096.terrainoverlay.WaypointStore;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

public final class WaypointEditScreen extends Screen {
    private final Screen parent;
    private final double x, y, z;
    private final Runnable onSaved;
    private TextFieldWidget name, rgb;
    private String error = "";

    public WaypointEditScreen(Screen parent, double x, double y, double z, Runnable onSaved) {
        super(Text.literal("ウェイポイント登録"));
        this.parent = parent; this.x = x; this.y = y; this.z = z; this.onSaved = onSaved;
    }

    @Override protected void init() {
        int left = width / 2 - 110, top = height / 2 - 65;
        name = new TextFieldWidget(textRenderer, left, top, 220, 20, Text.literal("名称"));
        name.setMaxLength(48); name.setPlaceholder(Text.literal("名称"));
        rgb = new TextFieldWidget(textRenderer, left, top + 42, 220, 20, Text.literal("RGB"));
        rgb.setMaxLength(6); rgb.setPlaceholder(Text.literal("RGB 例: FF5500（空欄はランダム）"));
        addDrawableChild(name); addDrawableChild(rgb);
        addDrawableChild(ButtonWidget.builder(Text.literal("登録"), b -> save()).dimensions(left, top + 78, 105, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("キャンセル"), b -> close()).dimensions(left + 115, top + 78, 105, 20).build());
        setInitialFocus(name);
    }

    private void save() {
        try {
            Integer color = null;
            String value = rgb.getText().trim().replace("#", "").replace("0x", "");
            if (!value.isEmpty()) {
                if (!value.matches("(?i)[0-9a-f]{6}")) throw new IllegalArgumentException("RGBは6桁の16進数で入力してください。");
                color = Integer.parseInt(value, 16);
            }
            WaypointStore.add(name.getText(), x, y, z, color);
            if (onSaved != null) onSaved.run();
            close();
        } catch (Exception e) { error = e.getMessage() == null ? "登録に失敗しました。" : e.getMessage(); }
    }

    @Override public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        renderBackground(ctx);
        int left = width / 2 - 110, top = height / 2 - 110;
        ctx.drawCenteredTextWithShadow(textRenderer, title, width / 2, top, 0xFFFFFF);
        ctx.drawTextWithShadow(textRenderer, "座標: X " + Math.round(x) + " / Y " + Math.round(y) + " / Z " + Math.round(z), left, top + 18, 0xBBBBBB);
        ctx.drawTextWithShadow(textRenderer, "名称", left, top + 34, 0xFFFFFF);
        ctx.drawTextWithShadow(textRenderer, "色 (RGB・空欄ならランダム)", left, top + 76, 0xFFFFFF);
        super.render(ctx, mouseX, mouseY, delta);
        if (!error.isEmpty()) ctx.drawCenteredTextWithShadow(textRenderer, error, width / 2, height / 2 + 105, 0xFFFF5555);
    }

    @Override public void close() { if (client != null) client.setScreen(parent); }
}
