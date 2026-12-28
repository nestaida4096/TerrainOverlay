package io.github.nestaida4096.terrainoverlay;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class OverlayService {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path ROOT = FabricLoader.getInstance().getConfigDir().resolve("terrainoverlay");
    private static final Path IMAGE_DIR = ROOT.resolve("images");
    private static final Identifier TEXTURE_ID = new Identifier(TerrainOverlay.MOD_ID, "overlay");
    private static volatile OverlayConfig config = new OverlayConfig();
    private static volatile BufferedImage image;
    private static NativeImageBackedTexture texture;
    private static long imageRevision;
    private static long uploadedRevision = -1L;
    private OverlayService() {}

    public static void initialize() {
        try {
            Files.createDirectories(IMAGE_DIR);
            Path path = ROOT.resolve("overlay.json");
            if (Files.notExists(path)) Files.writeString(path, GSON.toJson(config));
            reload();
        } catch (Exception e) {
            TerrainOverlay.LOGGER.error("Could not initialize TerrainOverlay files.", e);
        }
    }

    public static synchronized void saveAndReload(OverlayConfig updated) throws IOException {
        updated.validate();
        Files.createDirectories(IMAGE_DIR);
        Files.writeString(ROOT.resolve("overlay.json"), GSON.toJson(updated));
        reload();
    }

    public static synchronized void reload() throws IOException {
        OverlayConfig loaded = GSON.fromJson(Files.readString(ROOT.resolve("overlay.json")), OverlayConfig.class);
        if (loaded == null) throw new IOException("overlay.json contains no configuration object.");
        loaded.validate();
        Path path = IMAGE_DIR.resolve(loaded.image).normalize();
        if (!path.startsWith(IMAGE_DIR.normalize())) throw new IOException("Image path escapes images directory.");
        BufferedImage decoded = null;
        if (Files.exists(path)) {
            decoded = ImageIO.read(path.toFile());
            if (decoded == null) throw new IOException("Unsupported or invalid image: " + path);
            if ((long) decoded.getWidth() * decoded.getHeight() > 64_000_000L)
                throw new IOException("Image is too large (maximum 64 million pixels).");
        } else TerrainOverlay.LOGGER.warn("Overlay image is missing: {}", path);
        config = loaded;
        image = decoded;
        imageRevision++;
        TerrainOverlay.LOGGER.info("Overlay config reloaded; image={}", decoded == null ? "missing" : decoded.getWidth() + "x" + decoded.getHeight());
    }

    /** Must be called on the render thread. */
    public static Identifier getTextureId() {
        BufferedImage current = image;
        if (current == null) return null;
        if (uploadedRevision != imageRevision) {
            NativeImage nativeImage = new NativeImage(current.getWidth(), current.getHeight(), false);
            for (int y = 0; y < current.getHeight(); y++) for (int x = 0; x < current.getWidth(); x++) {
                int argb = current.getRGB(x, y);
                int abgr = (argb & 0xFF00FF00) | ((argb & 0x00FF0000) >>> 16) | ((argb & 0x000000FF) << 16);
                nativeImage.setColor(x, y, abgr);
            }
            if (texture != null) texture.close();
            texture = new NativeImageBackedTexture(nativeImage);
            MinecraftClient.getInstance().getTextureManager().registerTexture(TEXTURE_ID, texture);
            uploadedRevision = imageRevision;
        }
        return TEXTURE_ID;
    }
    public static OverlayConfig getConfig() { return config; }
    public static BufferedImage getImage() { return image; }
}
