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
    private static final int FIELD_HEIGHT = 20;
    private final Screen parent;
    private TextFieldWidget image, x, z, scale, distance, eastWest, northSouth, northLat, southLat, spacing, offset, opacity;
    private ButtonWidget projectionButton;
    private String projectionValue;
    private boolean enabled;
    private String status = "";

    public OverlayConfigScreen(Screen parent) {
        super(Text.literal("TerrainOverlay Settings"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        OverlayConfig c = OverlayService.getConfig();
        enabled = c.enabled;
        projectionValue = c.projection;
        BufferedImage loaded = OverlayService.getImage();

        int left = width / 2 - 154;
        int right = width / 2 + 8;
        int top = Math.max(24, (height - 390) / 2);
        int row = 43;

        image = field(left, top + 14, 300, c.image);
        x = field(left, top + row + 14, 146, Double.toString(c.anchorX));
        z = field(right, top + row + 14, 146, Double.toString(c.anchorZ));
        eastWest = field(left, top + row * 2 + 14, 146, Double.toString(c.eastWestDistanceMeters));
        northSouth = field(right, top + row * 2 + 14, 146, Double.toString(c.northSouthDistanceMeters));
        northLat = field(left, top + row * 3 + 14, 146, c.northLatitude == null ? "" : Double.toString(c.northLatitude));
        southLat = field(right, top + row * 3 + 14, 146, c.southLatitude == null ? "" : Double.toString(c.southLatitude));
        spacing = field(right, top + row * 4 + 14, 146, Integer.toString(c.sampleSpacingPixels));
        scale = field(left, top + row * 5 + 14, 146, Double.toString(c.blocksPerPixel));
        distance = field(right, top + row * 5 + 14, 146,
                loaded == null ? "" : Double.toString(c.eastWestDistanceMeters > 0.0
                        ? c.eastWestDistanceMeters : loaded.getWidth() * c.blocksPerPixel));
        offset = field(left, top + row * 6 + 14, 146, Double.toString(c.verticalOffset));
        opacity = field(right, top + row * 6 + 14, 146, Float.toString(c.opacity));

        addDrawableChild(image);
        addDrawableChild(x);
        addDrawableChild(z);
        addDrawableChild(eastWest);
        addDrawableChild(northSouth);
        addDrawableChild(northLat);
        addDrawableChild(southLat);
        addDrawableChild(spacing);
        addDrawableChild(scale);
        addDrawableChild(distance);
        addDrawableChild(offset);
        addDrawableChild(opacity);

        projectionButton = ButtonWidget.builder(projectionText(), b -> {
            projectionValue = switch (projectionValue) {
                case "WEB_MERCATOR" -> "EQUIRECTANGULAR";
                case "EQUIRECTANGULAR" -> "ARNIS_LOCAL";
                default -> "WEB_MERCATOR";
            };
            b.setMessage(projectionText());
        }).dimensions(left, top + row * 4 + 14, 146, FIELD_HEIGHT).build();
        addDrawableChild(projectionButton);

        int actionsY = top + row * 7 + 14;
        addDrawableChild(ButtonWidget.builder(Text.translatable("screen.terrainoverlay.calculate_scale"), b -> calculateScale())
                .dimensions(left, actionsY, 146, FIELD_HEIGHT).build());
        addDrawableChild(ButtonWidget.builder(enabledText(), b -> {
            enabled = !enabled;
            b.setMessage(enabledText());
        }).dimensions(right, actionsY, 146, FIELD_HEIGHT).build());

        int bottomY = actionsY + 27;
        addDrawableChild(ButtonWidget.builder(Text.translatable("screen.terrainoverlay.save_apply"), b -> save())
                .dimensions(left, bottomY, 146, FIELD_HEIGHT).build());
        addDrawableChild(ButtonWidget.builder(Text.translatable("gui.cancel"), b -> close())
                .dimensions(right, bottomY, 146, FIELD_HEIGHT).build());
    }

    private TextFieldWidget field(int x, int y, int w, String value) {
        TextFieldWidget f = new TextFieldWidget(textRenderer, x, y, w, FIELD_HEIGHT, Text.empty());
        f.setMaxLength(256);
        f.setText(value);
        return f;
    }

    private Text enabledText() {
        return Text.translatable(enabled ? "screen.terrainoverlay.overlay_enabled" : "screen.terrainoverlay.overlay_disabled");
    }

    private Text projectionText() {
        return Text.translatable("screen.terrainoverlay.projection", projectionValue);
    }

    private void calculateScale() {
        try {
            BufferedImage loaded = OverlayService.getImage();
            if (loaded == null) throw new IllegalStateException("Load a valid image before calculating the scale.");
            double meters = Double.parseDouble(distance.getText().trim());
            double bpp = OverlayScaleCalculator.calculateBlocksPerPixel(meters, loaded.getWidth());
            eastWest.setText(String.format(Locale.ROOT, "%.8f", meters));
            scale.setText(String.format(Locale.ROOT, "%.8f", bpp));
            status = String.format(Locale.ROOT, "East-west distance: %.2f m; %.8f blocks/pixel at midpoint.", meters, bpp);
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
            c.eastWestDistanceMeters = parseOptionalDistance(eastWest.getText());
            c.northSouthDistanceMeters = parseOptionalDistance(northSouth.getText());
            c.northLatitude = parseOptionalLatitude(northLat.getText());
            c.southLatitude = parseOptionalLatitude(southLat.getText());
            c.projection = projectionValue;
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

    private static double parseOptionalDistance(String value) {
        return value.trim().isEmpty() ? 0.0 : Double.parseDouble(value.trim());
    }

    private static Double parseOptionalLatitude(String value) {
        return value.trim().isEmpty() ? null : Double.parseDouble(value.trim());
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        renderBackground(ctx);
        int left = width / 2 - 154;
        int right = width / 2 + 8;
        int top = Math.max(24, (height - 390) / 2);
        int row = 43;

        ctx.drawCenteredTextWithShadow(textRenderer, title, width / 2, top - 20, 0xFFFFFF);
        label(ctx, "screen.terrainoverlay.image", left, top);
        label(ctx, "screen.terrainoverlay.anchor", left, top + row);
        label(ctx, "screen.terrainoverlay.distances", left, top + row * 2);
        label(ctx, "screen.terrainoverlay.latitude_bounds", left, top + row * 3);
        label(ctx, "screen.terrainoverlay.projection_label", left, top + row * 4);
        label(ctx, "screen.terrainoverlay.legacy_scale", left, top + row * 5);
        label(ctx, "screen.terrainoverlay.surface_opacity", left, top + row * 6);
        ctx.drawTextWithShadow(textRenderer, Text.translatable("screen.terrainoverlay.anchor_x"), left, top + row + 1, 0xAAAAAA);
        ctx.drawTextWithShadow(textRenderer, Text.translatable("screen.terrainoverlay.anchor_z"), right, top + row + 1, 0xAAAAAA);
        ctx.drawTextWithShadow(textRenderer, Text.translatable("screen.terrainoverlay.east_west"), left, top + row * 2 + 1, 0xAAAAAA);
        ctx.drawTextWithShadow(textRenderer, Text.translatable("screen.terrainoverlay.north_south"), right, top + row * 2 + 1, 0xAAAAAA);
        ctx.drawTextWithShadow(textRenderer, Text.translatable("screen.terrainoverlay.north_latitude"), left, top + row * 3 + 1, 0xAAAAAA);
        ctx.drawTextWithShadow(textRenderer, Text.translatable("screen.terrainoverlay.south_latitude"), right, top + row * 3 + 1, 0xAAAAAA);
        ctx.drawTextWithShadow(textRenderer, Text.translatable("screen.terrainoverlay.sample_spacing"), right, top + row * 4 + 1, 0xAAAAAA);
        ctx.drawTextWithShadow(textRenderer, Text.translatable("screen.terrainoverlay.blocks_per_pixel"), left, top + row * 5 + 1, 0xAAAAAA);
        ctx.drawTextWithShadow(textRenderer, Text.translatable("screen.terrainoverlay.distance_calculator"), right, top + row * 5 + 1, 0xAAAAAA);
        ctx.drawTextWithShadow(textRenderer, Text.translatable("screen.terrainoverlay.vertical_offset"), left, top + row * 6 + 1, 0xAAAAAA);
        ctx.drawTextWithShadow(textRenderer, Text.translatable("screen.terrainoverlay.opacity"), right, top + row * 6 + 1, 0xAAAAAA);

        super.render(ctx, mouseX, mouseY, delta);
        if (!status.isEmpty()) ctx.drawCenteredTextWithShadow(textRenderer, status, width / 2, height - 14, 0xFFFFFF);
    }

    private void label(DrawContext ctx, String key, int x, int y) {
        ctx.drawTextWithShadow(textRenderer, Text.translatable(key), x, y, 0xAAAAAA);
    }

    @Override
    public void close() {
        if (client != null) client.setScreen(parent);
    }
}
