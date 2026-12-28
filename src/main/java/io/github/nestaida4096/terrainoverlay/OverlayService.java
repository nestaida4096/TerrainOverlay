package io.github.nestaida4096.terrainoverlay;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Owns the on-disk overlay definition and decoded source image.
 * Rendering is deliberately kept separate from file/configuration handling.
 */
public final class OverlayService {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path ROOT = FabricLoader.getInstance().getConfigDir().resolve("terrainoverlay");
    private static final Path IMAGE_DIR = ROOT.resolve("images");

    private static OverlayConfig config = new OverlayConfig();
    private static BufferedImage image;

    private OverlayService() {
    }

    public static void initialize() {
        try {
            Files.createDirectories(IMAGE_DIR);
            Path configPath = ROOT.resolve("overlay.json");
            if (Files.notExists(configPath)) {
                Files.writeString(configPath, GSON.toJson(config));
            }
            reload();
        } catch (IOException exception) {
            TerrainOverlay.LOGGER.error("Could not initialize TerrainOverlay files.", exception);
        }
    }

    public static synchronized void reload() throws IOException {
        Path configPath = ROOT.resolve("overlay.json");
        OverlayConfig loaded = GSON.fromJson(Files.readString(configPath), OverlayConfig.class);
        if (loaded == null) {
            throw new IOException("overlay.json contains no configuration object.");
        }
        loaded.validate();

        Path imagePath = IMAGE_DIR.resolve(loaded.image).normalize();
        if (!imagePath.startsWith(IMAGE_DIR.normalize())) {
            throw new IOException("Image path must stay inside config/terrainoverlay/images.");
        }
        if (Files.notExists(imagePath)) {
            config = loaded;
            image = null;
            TerrainOverlay.LOGGER.warn("Overlay image is missing: {}", imagePath);
            return;
        }

        BufferedImage decoded = ImageIO.read(imagePath.toFile());
        if (decoded == null) {
            throw new IOException("Unsupported or invalid image: " + imagePath);
        }
        config = loaded;
        image = decoded;
        TerrainOverlay.LOGGER.info("Loaded overlay image {} ({}x{}).",
                imagePath.getFileName(), decoded.getWidth(), decoded.getHeight());
    }

    public static OverlayConfig getConfig() {
        return config;
    }

    public static BufferedImage getImage() {
        return image;
    }
}
