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
- Right-clicking the full-screen map opens waypoint registration and teleport actions.
- Press **W** or run `/terrainoverlay waypoints` to open the per-world waypoint manager. It lists waypoint names, RGB colors and coordinates; entries can be edited or deleted after an explicit confirmation. The editor also allows changing X/Y/Z.
- Waypoints are stored separately per world and dimension, with a name and RGB color (random RGB when omitted). The HUD displays a persistent direction and distance indicator for the nearest waypoint, including when it is outside render distance. High-contrast vertical RGB waypoint beams are rendered through terrain occlusion within a 50,000-block radius.
- The map fits the independent east-west and north-south world extents instead of forcing the source image's pixel aspect ratio; strip rendering overlaps adjacent rows to prevent zoom-dependent seams.
- Press **H** or run `/terrainoverlay hud` to toggle the minimap; **O** or `/terrainoverlay config` opens settings.
- `/terrainoverlay reload` reloads the JSON and image.

## Geographic calibration

The settings screen supports independent full-image ground distances:
- **East-west distance**: distance represented by the complete image width.
- **North-south distance**: distance represented by the complete image height.
- **North / south latitude**: optional geographic bounds.
- **Projection**:
  - `WEB_MERCATOR`: image rows are interpolated in Web Mercator projected space.
  - `EQUIRECTANGULAR`: image rows are interpolated linearly in latitude, with cosine-latitude horizontal ground correction.
  - `ARNIS_LOCAL`: matches Arnis' Local projection. Longitude and latitude are linearly interpolated over the Arnis world bounds; no extra cosine-latitude correction is applied.

### Aligning an image with an Arnis world

Arnis writes `metadata.json` containing `minMcX`, `maxMcX`, `minMcZ`, `maxMcZ`, `minGeoLat`, `maxGeoLat`, `minGeoLon`, `maxGeoLon`, `projection`, and `scale`.

For `projection: "local"`, map a geographic coordinate to Arnis block coordinates with linear interpolation:

```
worldX = (longitude - minGeoLon) / (maxGeoLon - minGeoLon) * maxMcX
worldZ = (maxGeoLat - latitude) / (maxGeoLat - minGeoLat) * maxMcZ
```

The image's geographic bounds must also be known. Convert its north-west corner with these equations to obtain `anchorX` and `anchorZ`; convert its east and south edges to obtain the image's world width and height. This is necessary because the image extent need not match the Arnis world extent. Set the projection to `ARNIS_LOCAL`.

The transform is shared by the terrain mesh, full-screen map marker, and minimap marker.

## Scale calculation

The automatic scale calculator divides a supplied real-world distance by the loaded image width. This legacy calculator is not a substitute for georeferencing when aligning an image to an Arnis world.

## GUI settings

- Image filename
- Per-world waypoints: name, RGB color, map registration and teleport
- Top-left world X and Z
- East-west and north-south image distances
- North and south latitude
- Projection mode
- Blocks per pixel (fallback when explicit distances are unset)
- Mesh sample spacing in source-image pixels
- Vertical offset, opacity and enabled state

## Files

After the first launch:

```
config/terrainoverlay/
├── overlay.json
└── images/
    └── overlay.png
```

## Build

Requires JDK 17. CI uses Gradle 8.7.

```sh
gradle build
```

## License

GPL-3.0-or-later. Commercial use is permitted; distribution of covered modified versions must comply with GPL source and notice requirements.
