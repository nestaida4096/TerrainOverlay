# TerrainOverlay

TerrainOverlay is a client-side Fabric mod for Minecraft **1.20.1**. It displays a georeferenced image as a terrain-following world overlay, a centered minimap HUD, and a full-screen world map.

## Current implementation

- Fabric 1.20.1 / Java 17 client mod.
- PNG loading from `config/terrainoverlay/images/`.
- Terrain-following quad mesh with texture coordinates mapped to the source image.
- Heightmap mesh refresh every five client world ticks; sampling is clipped to a 128-block radius around the camera.
- Minimap HUD follows the player and keeps the player marker centered, including underground and indoors.
- Minimap zoom: **]** to zoom in and **[** to zoom out; zoom range is 0.25x–8x.
- Full-screen north-up world map: press **M** or run `/terrainoverlay map`.
- World map opens fitted to the available view, supports mouse-wheel zoom, and pans by left-button dragging.
- The world map displays the player's current X/Z position and a scale bar in meters/kilometers.
- Press **H** (default) or run `/terrainoverlay hud` to toggle the minimap.
- In-game settings screen, opened with **O** (default) or `/terrainoverlay config`.
- `/terrainoverlay reload` reloads the JSON and image.

## GUI settings

- Image filename
- Top-left world X and Z
- Blocks per pixel (same horizontal scale for both image axes)
- Mesh sample spacing in source-image pixels
- Vertical offset from the sampled surface
- Opacity and enabled state

Smaller sample spacing follows terrain more closely but creates more vertices. Larger spacing reduces mesh work but smooths over small terrain details.

## Files

After the first launch:

```
config/terrainoverlay/
├── overlay.json
└── images/
    └── overlay.png
```

The image's top-left pixel is anchored at `(anchorX, anchorZ)`; image rows extend toward positive Z. One pixel covers `blocksPerPixel` blocks in X and Z. Both map views use this same mapping and do not depend on terrain height or the player's Y coordinate.

## Build

Requires JDK 17. CI uses Gradle 8.7.

```sh
gradle build
```

## License

GPL-3.0-or-later. Commercial use is permitted; distribution of covered modified versions must comply with GPL source and notice requirements.
