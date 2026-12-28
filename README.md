# TerrainOverlay

TerrainOverlay is a client-side Fabric mod for Minecraft **1.20.1**. It displays a georeferenced image as a terrain-following world overlay, a centered minimap HUD, and a full-screen world map.

## Current implementation

- Fabric 1.20.1 / Java 17 client mod.
- PNG loading from `config/terrainoverlay/images/`.
- Terrain-following quad mesh with source-image UV mapping.
- Heightmap mesh refresh every five client world ticks; sampling is clipped to a 128-block radius around the camera.
- Minimap HUD follows the player and keeps the player marker centered, including underground and indoors.
- Minimap zoom: **]** to zoom in and **[** to zoom out; zoom range is 0.25x–8x.
- Full-screen north-up world map: press **M** or run `/terrainoverlay map`.
- World map supports mouse-wheel zoom and left-button drag panning, and displays the player's X/Z position and a metric scale bar.
- Press **H** or run `/terrainoverlay hud` to toggle the minimap; **O** or `/terrainoverlay config` opens settings.
- `/terrainoverlay reload` reloads the JSON and image.
- Settings include an automatic scale calculator: enter the real-world horizontal distance covered by the entire image in meters and click **Calculate scale**. The calculator divides that distance by the loaded image width in pixels and fills `blocksPerPixel`.

## Scale calculation example

For an image width of 4,724 pixels covering 36.867 km (36,867 m):

```
blocksPerPixel = 36867 / 4724
               = 7.804191363...
```

Enter `36867` in **Horizontal image distance (m)** and click **Calculate scale**. The field is populated with `7.80419136`.

## Geographic calibration

The settings screen supports independent full-image ground distances:
- **East-west distance**: ground distance across the image width, measured at the midpoint latitude when geographic bounds are set.
- **North-south distance**: ground distance across the image height.
- **North / south latitude**: optional geographic bounds. Set both values to activate latitude-dependent east-west correction.
- **Projection**: `WEB_MERCATOR` or `EQUIRECTANGULAR`. Web Mercator interpolates image rows in projected Mercator space; equirectangular interpolates latitude linearly.

With latitude bounds enabled, each image row uses its own east-west ground scale proportional to `cos(latitude)`, normalized at the midpoint latitude. This models the convergence of meridians and corrects the narrower east-west ground distance toward higher latitudes. The selected projection is shared by the terrain mesh, full-screen map marker and minimap marker through `OverlayGeoTransform`.

If either explicit distance is zero, that axis falls back to the legacy `blocksPerPixel` scale. Leaving both latitude fields empty disables geographic correction.

## GUI settings

- Image filename
- Top-left world X and Z
- Horizontal image distance (meters) and automatic blocks-per-pixel calculation
- Blocks per pixel (same horizontal scale for both image axes)
- Mesh sample spacing in source-image pixels
- Vertical offset, opacity and enabled state

The calculator assumes one Minecraft block represents one meter. It requires the configured image to be loaded; if the image filename has been changed but not applied/reloaded, reload it before calculating. Smaller sample spacing follows terrain more closely but creates more vertices.

## Files

After the first launch:

```
config/terrainoverlay/
├── overlay.json
└── images/
    └── overlay.png
```

The image's top-left pixel is anchored at `(anchorX, anchorZ)`; image rows extend toward positive Z. One pixel covers `blocksPerPixel` blocks in X and Z. The map views use this mapping and do not depend on terrain height or the player's Y coordinate.

## Build

Requires JDK 17. CI uses Gradle 8.7.

```sh
gradle build
```

## License

GPL-3.0-or-later. Commercial use is permitted; distribution of covered modified versions must comply with GPL source and notice requirements.
