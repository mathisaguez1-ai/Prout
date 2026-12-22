package com.mathisaguez.prout;

import org.junit.Test;

import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.Collections;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public final class RideStatisticsTest {
    @Test
    public void aggregatesMonthlyAndYearlyTotals() {
        ZoneId utc = ZoneId.of("UTC");
        java.util.List<RideRecord> rides = Arrays.asList(
                ride("2026-01-15T10:00:00Z", 3600000L, 10000.0),
                ride("2026-01-20T10:00:00Z", 1800000L, 5000.0),
                ride("2026-02-01T10:00:00Z", 7200000L, 20000.0),
                ride("2025-12-31T10:00:00Z", 600000L, 1000.0));

        Map<YearMonth, RideStatistics.Totals> monthly = RideStatistics.monthly(rides, utc);
        assertEquals(3, monthly.size());
        assertEquals(YearMonth.of(2026, 2), monthly.keySet().iterator().next());
        assertEquals(5400000L, monthly.get(YearMonth.of(2026, 1)).getDurationMillis());
        assertEquals(15000.0, monthly.get(YearMonth.of(2026, 1)).getDistanceMeters(), 0.0001);

        Map<Integer, RideStatistics.Totals> yearly = RideStatistics.yearly(rides, utc);
        assertEquals(2, yearly.size());
        assertEquals(Integer.valueOf(2026), yearly.keySet().iterator().next());
        assertEquals(12600000L, yearly.get(2026).getDurationMillis());
        assertEquals(35000.0, yearly.get(2026).getDistanceMeters(), 0.0001);
        assertEquals(600000L, yearly.get(2025).getDurationMillis());
    }

    @Test
    public void usesTheSuppliedTimezoneForPeriods() {
        java.util.List<RideRecord> rides = Collections.singletonList(
                ride("2026-01-01T00:30:00Z", 60000L, 1000.0));

        assertTrue(RideStatistics.monthly(rides, ZoneId.of("UTC")).containsKey(YearMonth.of(2026, 1)));
        assertTrue(RideStatistics.monthly(rides, ZoneId.of("America/New_York"))
                .containsKey(YearMonth.of(2025, 12)));
    }

    @Test
    public void emptyHistoryProducesEmptySummaries() {
        assertTrue(RideStatistics.monthly(Collections.emptyList(), ZoneId.of("UTC")).isEmpty());
        assertTrue(RideStatistics.yearly(Collections.emptyList(), ZoneId.of("UTC")).isEmpty());
    }

    private RideRecord ride(String startTime, long durationMillis, double distanceMeters) {
        return new RideRecord(0L, Instant.parse(startTime).toEpochMilli(), durationMillis, distanceMeters);
    }
}
