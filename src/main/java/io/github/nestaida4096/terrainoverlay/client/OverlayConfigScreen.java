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
    private TextFieldWidget image, x, z, scale, distance, spacing, offset, opacity;
    private boolean enabled;
    private String status = "";

    public OverlayConfigScreen(Screen parent) {
        super(Text.literal("TerrainOverlay Settings"));
        this.parent = parent;
    }

    @Override protected void init() {
        OverlayConfig c = OverlayService.getConfig();
        enabled = c.enabled;
        BufferedImage loadedImage = OverlayService.getImage();
        String initialDistance = loadedImage == null ? ""
                : Double.toString(loadedImage.getWidth() * c.blocksPerPixel);
        int l = width / 2 - 154, r = width / 2 + 8, y = height / 2 - 120;
        image = field(l, y, 300, c.image); y += 30;
        x = field(l, y, 146, Double.toString(c.anchorX));
        z = field(r, y, 146, Double.toString(c.anchorZ)); y += 30;
        distance = field(l, y, 146, initialDistance);
        addDrawableChild(distance);
        addDrawableChild(ButtonWidget.builder(Text.translatable("screen.terrainoverlay.calculate_scale"), b -> calculateScale())
                .dimensions(r, y, 146, 20).build()); y += 30;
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

    private void calculateScale() {
        try {
            OverlayConfig current = OverlayService.getConfig();
            BufferedImage loaded = OverlayService.getImage();
            if (loaded == null || current == null) {
                throw new IllegalStateException("Load a valid image before calculating the scale.");
            }
            if (!current.image.equals(image.getText().trim())) {
                throw new IllegalStateException("Apply/reload the selected image before calculating the scale.");
            }
            double meters = Double.parseDouble(distance.getText().trim());
            double blocksPerPixel = OverlayScaleCalculator.calculateBlocksPerPixel(meters, loaded.getWidth());
            scale.setText(String.format(Locale.ROOT, "%.8f", blocksPerPixel));
            status = String.format(Locale.ROOT, "Calculated from %d px: %.8f blocks/pixel.",
                    loaded.getWidth(), blocksPerPixel);
        } catch (Exception e) {
            status = "Scale calculation error: " + e.getMessage();
        }
    }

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
        int l = width / 2 - 154, r = width / 2 + 8, y = height / 2 - 136;
        ctx.drawCenteredTextWithShadow(textRenderer, title, width / 2, y - 18, 0xFFFFFF);
        ctx.drawTextWithShadow(textRenderer, "Image filename (images folder)", l, y, 0xAAAAAA);
        ctx.drawTextWithShadow(textRenderer, "Top-left X", l, y + 30, 0xAAAAAA);
        ctx.drawTextWithShadow(textRenderer, "Top-left Z", r, y + 30, 0xAAAAAA);
        ctx.drawTextWithShadow(textRenderer, Text.translatable("screen.terrainoverlay.horizontal_distance"), l, y + 60, 0xAAAAAA);
        ctx.drawTextWithShadow(textRenderer, "Blocks per pixel", l, y + 90, 0xAAAAAA);
        ctx.drawTextWithShadow(textRenderer, "Sample spacing (pixels)", r, y + 90, 0xAAAAAA);
        ctx.drawTextWithShadow(textRenderer, "Surface offset", l, y + 120, 0xAAAAAA);
        ctx.drawTextWithShadow(textRenderer, "Opacity (0-1)", r, y + 120, 0xAAAAAA);
        super.render(ctx, mouseX, mouseY, delta);
        if (!status.isEmpty()) ctx.drawCenteredTextWithShadow(textRenderer, status, width / 2, height / 2 + 96, 0xFFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, "Image rows extend toward +Z.", width / 2, height - 12, 0xAAAAAA);
    }
    @Override public void close() { if (client != null) client.setScreen(parent); }
}