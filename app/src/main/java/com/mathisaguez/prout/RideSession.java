package com.mathisaguez.prout;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class RideSession {
    private static final double MIN_POINT_DISTANCE_METERS = 1.0;

    private final List<GeoPoint> points = new ArrayList<>();
    private boolean started;
    private boolean tracking;
    private long startedAtElapsedRealtime;
    private long stoppedAtElapsedRealtime;
    private double distanceMeters;

    public void start(long elapsedRealtime) {
        points.clear();
        distanceMeters = 0.0;
        started = true;
        tracking = true;
        startedAtElapsedRealtime = elapsedRealtime;
        stoppedAtElapsedRealtime = 0L;
    }

    public void stop(long elapsedRealtime) {
        if (started && tracking) {
            stoppedAtElapsedRealtime = elapsedRealtime;
            tracking = false;
        }
    }

    public void addPoint(GeoPoint point) {
        if (!tracking) {
            return;
        }
        if (points.isEmpty()) {
            points.add(point);
            return;
        }
        GeoPoint previous = points.get(points.size() - 1);
        double segmentDistance = previous.distanceTo(point);
        if (segmentDistance < MIN_POINT_DISTANCE_METERS) {
            return;
        }
        distanceMeters += segmentDistance;
        points.add(point);
    }

    public boolean isStarted() {
        return started;
    }

    public boolean isTracking() {
        return tracking;
    }

    public List<GeoPoint> getPoints() {
        return Collections.unmodifiableList(new ArrayList<>(points));
    }

    public double getDistanceMeters() {
        return distanceMeters;
    }

    public long getDurationMillis(long elapsedRealtime) {
        if (!started) {
            return 0L;
        }
        long end = tracking ? elapsedRealtime : stoppedAtElapsedRealtime;
        return Math.max(0L, end - startedAtElapsedRealtime);
    }

    public double getAverageSpeedMetersPerSecond(long elapsedRealtime) {
        long durationMillis = getDurationMillis(elapsedRealtime);
        if (durationMillis == 0L) {
            return 0.0;
        }
        return distanceMeters * 1000.0 / durationMillis;
    }
}
