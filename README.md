# TerrainOverlay

TerrainOverlay is a client-side Fabric mod for Minecraft **1.20.1**. It is intended to display a georeferenced image over the world as a virtual surface that follows terrain elevation.

## Current status

The initial project foundation is in place:
- Fabric 1.20.1 client mod bootstrap (Java 17).
- JSON configuration for the image, world anchor, and horizontal scale.
- PNG image loading from the mod config directory.
- Client command to reload configuration and image data.

Terrain mesh generation, GPU texture upload, and world rendering are the next implementation milestone; they are not included in this foundation commit.

## Configuration

After the first launch, edit `config/terrainoverlay/overlay.json`:

```json
{
  "image": "overlay.png",
  "anchorX": 0.0,
  "anchorZ": 0.0,
  "blocksPerPixel": 1.0,
  "enabled": true
}
```

- `anchorX` / `anchorZ`: world coordinates of the image's top-left corner.
- `blocksPerPixel`: horizontal world blocks represented by one image pixel. For example, `2.0` means one pixel spans 2 blocks.
- `image`: PNG filename inside `config/terrainoverlay/images/`.
- `enabled`: master visibility switch (rendering is not implemented yet).

Place the image at `config/terrainoverlay/images/overlay.png`, then run `/terrainoverlay reload` in-game.

## Build

Requires JDK 17 and a compatible Gradle installation (the wrapper will be added with the build pipeline).

```sh
gradle build
```

## License

GPL-3.0-or-later. Commercial use is permitted; distribution of covered modified versions must comply with GPL source and notice requirements.
