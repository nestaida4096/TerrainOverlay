package io.github.nestaida4096.terrainoverlay;

/**
 * Shared image-pixel to Minecraft-world transform.
 *
 * ARNIS_LOCAL reproduces Arnis' local projection: longitude and latitude are
 * linearly interpolated over the generated world's rectangular block bounds.
 * In particular, it does not apply an additional cosine(latitude) correction.
 */
public final class OverlayGeoTransform {
    private static final double MAX_MERCATOR_LAT = 85.05112878;
    private static final double EARTH_RADIUS = 6_378_137.0;
    private OverlayGeoTransform() {}

    public record WorldPoint(double x, double z) {}

    public static WorldPoint toWorld(OverlayConfig c, int imageWidth, int imageHeight, double px, double py) {
        double widthMeters = c.eastWestDistanceMeters > 0.0
                ? c.eastWestDistanceMeters : imageWidth * c.blocksPerPixel;
        double heightMeters = c.northSouthDistanceMeters > 0.0
                ? c.northSouthDistanceMeters : imageHeight * c.blocksPerPixel;
        double fx = px / imageWidth;
        double fy = py / imageHeight;
        boolean geographic = hasGeographicBounds(c);
        if (!geographic) return new WorldPoint(c.anchorX + fx * widthMeters, c.anchorZ + fy * heightMeters);

        double latitude = latitudeAt(c, fy);
        double groundFraction = (c.northLatitude - latitude) / (c.northLatitude - c.southLatitude);
        double x = c.anchorX + fx * widthMeters * horizontalScaleFactor(c, fy);
        double z = c.anchorZ + groundFraction * heightMeters;
        return new WorldPoint(x, z);
    }

    private static boolean hasGeographicBounds(OverlayConfig c) {
        return c.northLatitude != null && c.southLatitude != null
                && Double.isFinite(c.northLatitude) && Double.isFinite(c.southLatitude);
    }

    public static double horizontalScaleFactor(OverlayConfig c, double imageYFraction) {
        if (!hasGeographicBounds(c) || "ARNIS_LOCAL".equals(c.projection)) return 1.0;
        double latitude = latitudeAt(c, imageYFraction);
        double middle = latitudeAt(c, 0.5);
        return Math.cos(Math.toRadians(latitude)) /
                Math.max(1.0e-9, Math.cos(Math.toRadians(middle)));
    }

    public static double maxHorizontalScaleFactor(OverlayConfig c) {
        double max = 1.0;
        for (int i = 0; i <= 64; i++) max = Math.max(max, horizontalScaleFactor(c, i / 64.0));
        return max;
    }

    /** Convert a world X/Z coordinate back to image pixel coordinates. */
    public static double[] toPixel(OverlayConfig c, int imageWidth, int imageHeight, double worldX, double worldZ) {
        double widthMeters = c.eastWestDistanceMeters > 0.0 ? c.eastWestDistanceMeters : imageWidth * c.blocksPerPixel;
        double heightMeters = c.northSouthDistanceMeters > 0.0 ? c.northSouthDistanceMeters : imageHeight * c.blocksPerPixel;
        double groundFraction = (worldZ - c.anchorZ) / heightMeters;
        double fy = groundFraction;
        if (hasGeographicBounds(c)) {
            double latitude = c.northLatitude + (c.southLatitude - c.northLatitude) * groundFraction;
            fy = imageYFractionForLatitude(c, latitude);
        }
        double pxScale = horizontalScaleFactor(c, fy);
        return new double[]{(worldX - c.anchorX) / (widthMeters * pxScale) * imageWidth, fy * imageHeight};
    }

    public static double latitudeAt(OverlayConfig c, double imageYFraction) {
        double north = Math.toRadians(c.northLatitude), south = Math.toRadians(c.southLatitude);
        if ("EQUIRECTANGULAR".equals(c.projection) || "ARNIS_LOCAL".equals(c.projection))
            return Math.toDegrees(north + (south - north) * imageYFraction);
        double northingNorth = mercatorY(north), northingSouth = mercatorY(south);
        double y = northingNorth + (northingSouth - northingNorth) * imageYFraction;
        return Math.toDegrees(2.0 * Math.atan(Math.exp(y / EARTH_RADIUS)) - Math.PI / 2.0);
    }

    private static double imageYFractionForLatitude(OverlayConfig c, double latitudeDegrees) {
        if ("EQUIRECTANGULAR".equals(c.projection) || "ARNIS_LOCAL".equals(c.projection))
            return (c.northLatitude - latitudeDegrees) / (c.northLatitude - c.southLatitude);
        double north = mercatorY(Math.toRadians(c.northLatitude));
        double south = mercatorY(Math.toRadians(c.southLatitude));
        double current = mercatorY(Math.toRadians(latitudeDegrees));
        return (current - north) / (south - north);
    }

    private static double mercatorY(double latitudeRadians) {
        double clamped = Math.max(-MAX_MERCATOR_LAT, Math.min(MAX_MERCATOR_LAT, Math.toDegrees(latitudeRadians)));
        double r = Math.toRadians(clamped);
        return EARTH_RADIUS * Math.log(Math.tan(Math.PI / 4.0 + r / 2.0));
    }
}
