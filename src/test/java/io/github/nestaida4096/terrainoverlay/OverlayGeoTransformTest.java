package io.github.nestaida4096.terrainoverlay;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class OverlayGeoTransformTest {
    @Test void supportsIndependentEastWestAndNorthSouthDistances() {
        OverlayConfig c=new OverlayConfig();
        c.eastWestDistanceMeters=36_867.0;
        c.northSouthDistanceMeters=12_345.0;
        var p=OverlayGeoTransform.toWorld(c,4724,1000,4724,1000);
        assertEquals(36_867.0,p.x(),1.0e-9);
        assertEquals(12_345.0,p.z(),1.0e-9);
    }

    @Test void appliesLatitudeDependentEastWestGroundScale() {
        OverlayConfig c=new OverlayConfig();
        c.eastWestDistanceMeters=10_000.0;
        c.northSouthDistanceMeters=10_000.0;
        c.northLatitude=50.0;
        c.southLatitude=30.0;
        c.projection="EQUIRECTANGULAR";
        var north=OverlayGeoTransform.toWorld(c,100,100,100,0);
        var middle=OverlayGeoTransform.toWorld(c,100,100,100,50);
        var south=OverlayGeoTransform.toWorld(c,100,100,100,100);
        assertTrue(north.x()<middle.x());
        assertTrue(south.x()>middle.x());
        assertEquals(10_000.0,middle.x(),1.0e-6);
    }

    @Test void webMercatorAndEquirectangularProduceDifferentLatitudeRows() {
        OverlayConfig c=new OverlayConfig();
        c.northLatitude=60.0;c.southLatitude=0.0;
        c.projection="WEB_MERCATOR";
        double mercator=OverlayGeoTransform.latitudeAt(c,0.5);
        c.projection="EQUIRECTANGULAR";
        double equi=OverlayGeoTransform.latitudeAt(c,0.5);
        assertNotEquals(mercator,equi,1.0e-3);
        assertTrue(mercator>30.0);
    }

    @Test void arnisLocalUsesLinearLatitudeAndNoCosineWidthCorrection() {
        OverlayConfig c=new OverlayConfig();
        c.anchorX=-2447.1518561249213;
        c.anchorZ=-280.3507715666301;
        c.eastWestDistanceMeters=34661.08922327276;
        c.northSouthDistanceMeters=23528.192797322292;
        c.northLatitude=35.273635;
        c.southLatitude=35.062039;
        c.projection="ARNIS_LOCAL";
        var topRight=OverlayGeoTransform.toWorld(c,8886,6032,8886,0);
        var bottomLeft=OverlayGeoTransform.toWorld(c,8886,6032,0,6032);
        assertEquals(32213.937367147835,topRight.x(),1.0e-6);
        assertEquals(23247.84202575566,bottomLeft.z(),1.0e-6);
        assertEquals(1.0,OverlayGeoTransform.horizontalScaleFactor(c,0.0),1.0e-12);
        assertEquals(1.0,OverlayGeoTransform.horizontalScaleFactor(c,1.0),1.0e-12);
        double[] pixel=OverlayGeoTransform.toPixel(c,8886,6032,topRight.x(),topRight.z());
        assertEquals(8886.0,pixel[0],1.0e-6);
        assertEquals(0.0,pixel[1],1.0e-6);
    }

    @Test void geographicTransformRoundTripsWorldCoordinates() {
        OverlayConfig c=new OverlayConfig();c.eastWestDistanceMeters=20_000;c.northSouthDistanceMeters=12_000;
        c.northLatitude=55.0;c.southLatitude=35.0;c.projection="WEB_MERCATOR";
        var world=OverlayGeoTransform.toWorld(c,2000,1200,875,640);
        double[] pixel=OverlayGeoTransform.toPixel(c,2000,1200,world.x(),world.z());
        assertEquals(875,pixel[0],1.0e-7);assertEquals(640,pixel[1],1.0e-7);
    }

    @Test void rejectsIncompleteOrInvalidGeographicBounds() {
        OverlayConfig c=new OverlayConfig();c.northLatitude=40.0;
        assertThrows(IllegalArgumentException.class,c::validate);
        c.northLatitude=86.0;c.southLatitude=35.0;
        assertThrows(IllegalArgumentException.class,c::validate);
        c.northLatitude=40.0;c.southLatitude=35.0;c.projection="UNKNOWN";
        assertThrows(IllegalArgumentException.class,c::validate);
    }

    @Test void acceptsArnisLocalProjection() {
        OverlayConfig c=new OverlayConfig();
        c.projection="ARNIS_LOCAL";
        assertDoesNotThrow(c::validate);
    }
}
