package io.github.nestaida4096.terrainoverlay;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class OverlayConfigTest {
    @Test void acceptsDefaultConfiguration() {
        assertDoesNotThrow(() -> new OverlayConfig().validate());
    }
    @Test void rejectsEmptyImageName() {
        OverlayConfig c = new OverlayConfig(); c.image = " ";
        assertThrows(IllegalArgumentException.class, c::validate);
    }
    @Test void rejectsPathTraversal() {
        OverlayConfig c = new OverlayConfig(); c.image = "../outside.png";
        assertThrows(IllegalArgumentException.class, c::validate);
    }
    @Test void rejectsNonPositiveScale() {
        OverlayConfig c = new OverlayConfig(); c.blocksPerPixel = 0;
        assertThrows(IllegalArgumentException.class, c::validate);
    }
    @Test void rejectsInvalidSamplingInterval() {
        OverlayConfig c = new OverlayConfig(); c.sampleSpacingPixels = 0;
        assertThrows(IllegalArgumentException.class, c::validate);
    }
    @Test void rejectsOpacityOutsideUnitInterval() {
        OverlayConfig c = new OverlayConfig(); c.opacity = 1.1F;
        assertThrows(IllegalArgumentException.class, c::validate);
    }
}
