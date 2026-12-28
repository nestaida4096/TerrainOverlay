package io.github.nestaida4096.terrainoverlay.client;

import io.github.nestaida4096.terrainoverlay.OverlayConfig;
import io.github.nestaida4096.terrainoverlay.OverlayService;
import io.github.nestaida4096.terrainoverlay.TerrainOverlay;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

public final class OverlayConfigScreen extends Screen {
    private final Screen parent;
    private TextFieldWidget image, x, z, scale, spacing, offset, opacity;
    private boolean enabled;
    private String status = "";

    public OverlayConfigScreen(Screen parent) {
        super(Text.literal("TerrainOverlay Settings"));
        this.parent = parent;
    }

    @Override protected void init() {
        OverlayConfig c = OverlayService.getConfig();
        enabled = c.enabled;
        int l = width / 2 - 154, r = width / 2 + 8, y = height / 2 - 92;
        image = field(l, y, 300, c.image); y += 30;
        x = field(l, y, 146, Double.toString(c.anchorX));
        z = field(r, y, 146, Double.toString(c.anchorZ)); y += 30;
        scale = field(l, y, 146, Double.toString(c.blocksPerPixel));
        spacing = field(r, y, 146, Integer.toString(c.sampleSpacingPixels)); y += 30;
        offset = field(l, y, 146, Double.toString(c.verticalOffset));
        opacity = field(r, y, 146, Float.toString(c.opacity)); y += 34;
        addDrawableChild(image); addDrawableChild(x); addDrawableChild(z);
        addDrawableChild(scale); addDrawableChild(spacing); addDrawableChild(offset); addDrawableChild(opacity);
        addDrawableChild(ButtonWidget.builder(enabledText(), b -> { enabled = !enabled; b.setMessage(enabledText()); })
                .dimensions(l, y, 300, 20).build()); y += 26;
        addDrawableChild(ButtonWidget.builder(Text.literal("Save and Apply"), b -> save())
                .dimensions(l, y, 146, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Cancel"), b -> close())
                .dimensions(r, y, 146, 20).build());
    }

    private TextFieldWidget field(int x, int y, int w, String value) {
        TextFieldWidget f = new TextFieldWidget(textRenderer, x, y, w, 20, Text.empty());
        f.setMaxLength(256); f.setText(value); return f;
    }
    private Text enabledText() { return Text.literal("Overlay: " + (enabled ? "Enabled" : "Disabled")); }

    private void save() {
        try {
            OverlayConfig c = new OverlayConfig();
            c.image = image.getText().trim();
            c.anchorX = Double.parseDouble(x.getText().trim());
            c.anchorZ = Double.parseDouble(z.getText().trim());
            c.blocksPerPixel = Double.parseDouble(scale.getText().trim());
            c.sampleSpacingPixels = Integer.parseInt(spacing.getText().trim());
            c.verticalOffset = Double.parseDouble(offset.getText().trim());
            c.opacity = Float.parseFloat(opacity.getText().trim());
            c.enabled = enabled;
            c.validate();
            OverlayService.saveAndReload(c);
            status = OverlayService.getImage() == null ? "Saved; image not found." : "Settings saved and applied.";
        } catch (Exception e) {
            status = "Error: " + e.getMessage();
            TerrainOverlay.LOGGER.error("Could not save overlay settings.", e);
        }
    }

    @Override public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        renderBackground(ctx);
        int l = width / 2 - 154, r = width / 2 + 8, y = height / 2 - 108;
        ctx.drawCenteredTextWithShadow(textRenderer, title, width / 2, y - 18, 0xFFFFFF);
        ctx.drawTextWithShadow(textRenderer, "Image filename (images folder)", l, y, 0xAAAAAA);
        ctx.drawTextWithShadow(textRenderer, "Top-left X", l, y + 30, 0xAAAAAA);
        ctx.drawTextWithShadow(textRenderer, "Top-left Z", r, y + 30, 0xAAAAAA);
        ctx.drawTextWithShadow(textRenderer, "Blocks per pixel", l, y + 60, 0xAAAAAA);
        ctx.drawTextWithShadow(textRenderer, "Sample spacing (pixels)", r, y + 60, 0xAAAAAA);
        ctx.drawTextWithShadow(textRenderer, "Surface offset", l, y + 90, 0xAAAAAA);
        ctx.drawTextWithShadow(textRenderer, "Opacity (0-1)", r, y + 90, 0xAAAAAA);
        super.render(ctx, mouseX, mouseY, delta);
        if (!status.isEmpty()) ctx.drawCenteredTextWithShadow(textRenderer, status, width / 2, height / 2 + 118, 0xFFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, "Image rows extend toward +Z.", width / 2, height - 16, 0xAAAAAA);
    }
    @Override public void close() { if (client != null) client.setScreen(parent); }
}
