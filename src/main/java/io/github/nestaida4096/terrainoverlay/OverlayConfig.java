package io.github.nestaida4096.terrainoverlay;

/**
 * User-editable definition of one image overlay.
 *
 * anchorX/anchorZ identify the world position of the image's top-left corner.
 * blocksPerPixel controls its horizontal scale in both axes.
 */
public final class OverlayConfig {
    public String image = "overlay.png";
    public double anchorX = 0.0;
    public double anchorZ = 0.0;
    public double blocksPerPixel = 1.0;
    public boolean enabled = true;

    public void validate() {
        if (image == null || image.isBlank()) {
            throw new IllegalArgumentException("'image' must not be empty.");
        }
        if (!Double.isFinite(anchorX) || !Double.isFinite(anchorZ)) {
            throw new IllegalArgumentException("Anchor coordinates must be finite numbers.");
        }
        if (!Double.isFinite(blocksPerPixel) || blocksPerPixel <= 0.0) {
            throw new IllegalArgumentException("'blocksPerPixel' must be greater than zero.");
        }
    }
}
