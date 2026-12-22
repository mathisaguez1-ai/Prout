package com.mathisaguez.prout;

import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public final class RideStatistics {
    private RideStatistics() {
    }

    public static Map<YearMonth, Totals> monthly(List<RideRecord> rides, ZoneId zone) {
        Map<YearMonth, Totals> result = new TreeMap<>(Collections.reverseOrder());
        for (RideRecord ride : rides) {
            YearMonth month = YearMonth.from(Instant.ofEpochMilli(ride.getStartTimeEpochMillis()).atZone(zone));
            result.computeIfAbsent(month, ignored -> new Totals()).add(ride);
        }
        return result;
    }

    public static Map<Integer, Totals> yearly(List<RideRecord> rides, ZoneId zone) {
        Map<Integer, Totals> result = new TreeMap<>(Collections.reverseOrder());
        for (RideRecord ride : rides) {
            int year = Instant.ofEpochMilli(ride.getStartTimeEpochMillis()).atZone(zone).getYear();
            result.computeIfAbsent(year, ignored -> new Totals()).add(ride);
        }
        return result;
    }

    public static final class Totals {
        private long durationMillis;
        private double distanceMeters;

        private void add(RideRecord ride) {
            durationMillis += ride.getDurationMillis();
            distanceMeters += ride.getDistanceMeters();
        }

        public long getDurationMillis() {
            return durationMillis;
        }

        public double getDistanceMeters() {
            return distanceMeters;
        }
    }
}
