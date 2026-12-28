package io.github.nestaida4096.terrainoverlay;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class TerrainOverlay implements ModInitializer {
    public static final String MOD_ID = "terrainoverlay";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        OverlayService.initialize();
        LOGGER.info("TerrainOverlay initialized.");
    }
}
