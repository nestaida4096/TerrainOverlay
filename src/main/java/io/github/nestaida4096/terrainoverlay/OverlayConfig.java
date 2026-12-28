package io.github.nestaida4096.terrainoverlay;

/**
 * User-editable definition of one georeferenced image overlay.
 * The image's top-left corner is anchored at (anchorX, anchorZ).
 */
public final class OverlayConfig {
    public String image = "overlay.png";
    public double anchorX = 0.0;
    public double anchorZ = 0.0;
    public double blocksPerPixel = 1.0;
    public int sampleSpacingPixels = 8;
    public double verticalOffset = 0.05;
    public float opacity = 1.0F;
    public boolean enabled = true;

    public void validate() {
        if (image == null || image.isBlank()) {
            throw new IllegalArgumentException("'image' must not be empty.");
        }
        if (image.contains("/") || image.contains("\\") || image.equals(".") || image.equals("..")) {
            throw new IllegalArgumentException("'image' must be a filename inside the images directory.");
        }
        if (!Double.isFinite(anchorX) || !Double.isFinite(anchorZ)) {
            throw new IllegalArgumentException("Anchor coordinates must be finite numbers.");
        }
        if (!Double.isFinite(blocksPerPixel) || blocksPerPixel <= 0.0 || blocksPerPixel > 1024.0) {
            throw new IllegalArgumentException("'blocksPerPixel' must be in the range (0, 1024].");
        }
        if (sampleSpacingPixels < 1 || sampleSpacingPixels > 128) {
            throw new IllegalArgumentException("'sampleSpacingPixels' must be between 1 and 128.");
        }
        if (!Double.isFinite(verticalOffset) || verticalOffset < -16.0 || verticalOffset > 16.0) {
            throw new IllegalArgumentException("'verticalOffset' must be between -16 and 16.");
        }
        if (!Float.isFinite(opacity) || opacity < 0.0F || opacity > 1.0F) {
            throw new IllegalArgumentException("'opacity' must be between 0 and 1.");
        }
    }
}
