package io.github.nestaida4096.terrainoverlay;

/**
 * User-editable definition of one georeferenced image overlay.
 * The image's top-left pixel is anchored at (anchorX, anchorZ).
 */
public final class OverlayConfig {
    public String image = "overlay.png";
    public double anchorX = 0.0;
    public double anchorZ = 0.0;

    /** Legacy isotropic scale, used when explicit image distances are zero. */
    public double blocksPerPixel = 1.0;
    /** Ground distance represented by the complete image width/height, in meters. */
    public double eastWestDistanceMeters = 0.0;
    public double northSouthDistanceMeters = 0.0;

    /** Optional geographic bounds. Both values are required to activate geographic mapping. */
    public Double northLatitude = null;
    public Double southLatitude = null;
    /** WEB_MERCATOR, EQUIRECTANGULAR, or ARNIS_LOCAL. */
    public String projection = "WEB_MERCATOR";

    public int sampleSpacingPixels = 8;
    public double verticalOffset = 0.05;
    public float opacity = 1.0F;
    public boolean enabled = true;

    public void validate() {
        if (image == null || image.isBlank()) throw new IllegalArgumentException("'image' must not be empty.");
        if (image.contains("/") || image.contains("\\\\") || image.equals(".") || image.equals(".."))
            throw new IllegalArgumentException("'image' must be a filename inside the images directory.");
        if (!Double.isFinite(anchorX) || !Double.isFinite(anchorZ))
            throw new IllegalArgumentException("Anchor coordinates must be finite numbers.");
        if (!Double.isFinite(blocksPerPixel) || blocksPerPixel <= 0.0 || blocksPerPixel > 1024.0)
            throw new IllegalArgumentException("'blocksPerPixel' must be in the range (0, 1024].");
        validateDistance(eastWestDistanceMeters, "eastWestDistanceMeters");
        validateDistance(northSouthDistanceMeters, "northSouthDistanceMeters");
        boolean hasNorth = northLatitude != null && Double.isFinite(northLatitude);
        boolean hasSouth = southLatitude != null && Double.isFinite(southLatitude);
        if ((northLatitude != null || southLatitude != null) && !(hasNorth && hasSouth))
            throw new IllegalArgumentException("Both northLatitude and southLatitude must be finite numbers when geographic bounds are enabled.");
        if (hasNorth && (northLatitude > 85.05112878 || southLatitude < -85.05112878
                || northLatitude <= southLatitude || southLatitude < -85.05112878 || northLatitude > 85.05112878))
            throw new IllegalArgumentException("Latitude bounds must satisfy -85.05112878 <= south < north <= 85.05112878.");
        if (projection == null || !(projection.equals("WEB_MERCATOR")
                || projection.equals("EQUIRECTANGULAR") || projection.equals("ARNIS_LOCAL")))
            throw new IllegalArgumentException("projection must be WEB_MERCATOR, EQUIRECTANGULAR, or ARNIS_LOCAL.");
        if (sampleSpacingPixels < 1 || sampleSpacingPixels > 128)
            throw new IllegalArgumentException("'sampleSpacingPixels' must be between 1 and 128.");
        if (!Double.isFinite(verticalOffset) || verticalOffset < -16.0 || verticalOffset > 16.0)
            throw new IllegalArgumentException("'verticalOffset' must be between -16 and 16.");
        if (!Float.isFinite(opacity) || opacity < 0.0F || opacity > 1.0F)
            throw new IllegalArgumentException("'opacity' must be between 0 and 1.");
    }

    private static void validateDistance(double value, String name) {
        if (!Double.isFinite(value) || value < 0.0 || value > 40_075_017.0)
            throw new IllegalArgumentException(name + " must be zero (legacy fallback) or between 0 and 40,075,017 meters.");
    }
}
