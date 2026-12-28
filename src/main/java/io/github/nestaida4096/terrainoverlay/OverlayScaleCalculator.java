package io.github.nestaida4096.terrainoverlay;

/** Converts a known horizontal image coverage into the world-units-per-pixel scale. */
public final class OverlayScaleCalculator {
    private OverlayScaleCalculator() {}

    /**
     * @param horizontalDistanceMeters real-world horizontal distance represented by the full image width
     * @param imageWidthPixels image width in pixels
     * @return world blocks represented by one pixel (assuming one Minecraft block is one meter)
     */
    public static double calculateBlocksPerPixel(double horizontalDistanceMeters, int imageWidthPixels) {
        if (!Double.isFinite(horizontalDistanceMeters) || horizontalDistanceMeters <= 0.0) {
            throw new IllegalArgumentException("Horizontal distance must be a finite positive number of meters.");
        }
        if (imageWidthPixels <= 0) {
            throw new IllegalArgumentException("Image width must be greater than zero pixels.");
        }
        double result = horizontalDistanceMeters / imageWidthPixels;
        if (!Double.isFinite(result) || result <= 0.0 || result > 1024.0) {
            throw new IllegalArgumentException("Calculated blocks-per-pixel must be in the range (0, 1024].");
        }
        return result;
    }
}