package com.mathisaguez.prout;

public final class RideRecord {
    private final long id;
    private final long startTimeEpochMillis;
    private final long durationMillis;
    private final double distanceMeters;

    public RideRecord(long id, long startTimeEpochMillis, long durationMillis, double distanceMeters) {
        this.id = id;
        this.startTimeEpochMillis = startTimeEpochMillis;
        this.durationMillis = durationMillis;
        this.distanceMeters = distanceMeters;
    }

    public long getId() {
        return id;
    }

    public long getStartTimeEpochMillis() {
        return startTimeEpochMillis;
    }

    public long getDurationMillis() {
        return durationMillis;
    }

    public double getDistanceMeters() {
        return distanceMeters;
    }
}
