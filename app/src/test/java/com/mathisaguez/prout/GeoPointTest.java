package com.mathisaguez.prout;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public final class GeoPointTest {
    @Test
    public void distanceToUsesGreatCircleDistance() {
        GeoPoint origin = new GeoPoint(0.0, 0.0);
        GeoPoint oneDegreeEast = new GeoPoint(0.0, 1.0);

        assertEquals(111194.9, origin.distanceTo(oneDegreeEast), 1.0);
        assertEquals(origin.distanceTo(oneDegreeEast), oneDegreeEast.distanceTo(origin), 0.0001);
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsInvalidLatitude() {
        new GeoPoint(91.0, 0.0);
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsInvalidLongitude() {
        new GeoPoint(0.0, 181.0);
    }
}
