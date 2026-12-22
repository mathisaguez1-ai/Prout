package com.mathisaguez.prout;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public final class RideSessionTest {
    @Test
    public void calculatesDistanceDurationAndAverageSpeed() {
        RideSession session = new RideSession();
        GeoPoint start = new GeoPoint(0.0, 0.0);
        GeoPoint end = new GeoPoint(0.0, 0.001);
        session.start(1000L);
        session.addPoint(start);
        session.addPoint(end);
        session.stop(11000L);

        double expectedDistance = start.distanceTo(end);
        assertEquals(expectedDistance, session.getDistanceMeters(), 0.0001);
        assertEquals(10000L, session.getDurationMillis(99000L));
        assertEquals(expectedDistance / 10.0, session.getAverageSpeedMetersPerSecond(99000L), 0.0001);
        assertFalse(session.isTracking());
    }

    @Test
    public void stopFreezesDurationAndIgnoresNewPoints() {
        RideSession session = new RideSession();
        session.start(0L);
        session.addPoint(new GeoPoint(0.0, 0.0));
        session.stop(5000L);
        session.addPoint(new GeoPoint(0.0, 0.001));

        assertEquals(1, session.getPoints().size());
        assertEquals(0.0, session.getDistanceMeters(), 0.0);
        assertEquals(5000L, session.getDurationMillis(10000L));
    }

    @Test
    public void startResetsPreviousRide() {
        RideSession session = new RideSession();
        session.start(0L);
        session.addPoint(new GeoPoint(0.0, 0.0));
        session.addPoint(new GeoPoint(0.0, 0.001));
        session.stop(5000L);

        session.start(20000L);

        assertTrue(session.isTracking());
        assertEquals(0, session.getPoints().size());
        assertEquals(0.0, session.getDistanceMeters(), 0.0);
        assertEquals(5000L, session.getDurationMillis(25000L));
    }

    @Test
    public void ignoresGpsNoiseBelowOneMeter() {
        RideSession session = new RideSession();
        session.start(0L);
        session.addPoint(new GeoPoint(0.0, 0.0));
        session.addPoint(new GeoPoint(0.0, 0.000001));

        assertEquals(1, session.getPoints().size());
        assertEquals(0.0, session.getDistanceMeters(), 0.0);
    }

    @Test
    public void averageSpeedIsZeroWithoutElapsedTime() {
        RideSession session = new RideSession();
        session.start(1000L);

        assertEquals(0.0, session.getAverageSpeedMetersPerSecond(1000L), 0.0);
    }
}
