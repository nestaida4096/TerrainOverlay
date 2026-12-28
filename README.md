# TerrainOverlay

TerrainOverlay is a client-side Fabric mod for Minecraft **1.20.1**. It displays a georeferenced image as a terrain-following world overlay and as a minimap HUD.

## Current implementation

- Fabric 1.20.1 / Java 17 client mod.
- PNG loading from `config/terrainoverlay/images/`.
- Terrain-following quad mesh with texture coordinates mapped to the source image.
- Heightmap mesh refresh every five client world ticks; sampling is clipped to a 128-block radius around the camera.
- Minimap HUD showing the same georeferenced image and a live player-position marker.
- The minimap uses world X/Z coordinates only, so it continues to track the player underground and indoors.
- Minimap is north-up and remains fixed while the player moves; the player marker moves over the map.
- Press **H** (default) or run `/terrainoverlay hud` to toggle the minimap.
- In-game settings screen, opened with **O** (default) or `/terrainoverlay config`.
- `/terrainoverlay reload` reloads the JSON and image.
- Settings can be saved and applied directly from the GUI.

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

The image's top-left pixel is anchored at `(anchorX, anchorZ)`; image rows extend toward positive Z. One pixel covers `blocksPerPixel` blocks in X and Z. The HUD uses this same mapping and does not depend on terrain height or the player's Y coordinate.

## Build

Requires JDK 17. CI uses Gradle 8.7.

```sh
gradle build
```

## License

GPL-3.0-or-later. Commercial use is permitted; distribution of covered modified versions must comply with GPL source and notice requirements.
