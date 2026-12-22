package com.mathisaguez.prout;

import android.app.Activity;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class RideHistoryActivity extends Activity {
    private RideRepository repository;
    private LinearLayout monthlyContainer;
    private LinearLayout yearlyContainer;
    private LinearLayout ridesContainer;
    private TextView emptyText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);
        repository = RideRepository.getInstance(getApplicationContext());
        monthlyContainer = findViewById(R.id.monthlyContainer);
        yearlyContainer = findViewById(R.id.yearlyContainer);
        ridesContainer = findViewById(R.id.ridesContainer);
        emptyText = findViewById(R.id.emptyHistoryText);
        findViewById(R.id.backButton).setOnClickListener(view -> finish());
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadHistory();
    }

    private void loadHistory() {
        List<RideRecord> rides = repository.getAllRides();
        monthlyContainer.removeAllViews();
        yearlyContainer.removeAllViews();
        ridesContainer.removeAllViews();
        emptyText.setVisibility(rides.isEmpty() ? View.VISIBLE : View.GONE);
        if (rides.isEmpty()) {
            return;
        }

        ZoneId zone = ZoneId.systemDefault();
        for (Map.Entry<YearMonth, RideStatistics.Totals> entry : RideStatistics.monthly(rides, zone).entrySet()) {
            addRow(monthlyContainer, formatMonth(entry.getKey()), formatTotals(entry.getValue()));
        }
        for (Map.Entry<Integer, RideStatistics.Totals> entry : RideStatistics.yearly(rides, zone).entrySet()) {
            addRow(yearlyContainer, String.valueOf(entry.getKey()), formatTotals(entry.getValue()));
        }
        for (RideRecord ride : rides) {
            String stats = formatDuration(ride.getDurationMillis()) + " · "
                    + getString(R.string.distance_format, ride.getDistanceMeters() / 1000.0);
            addRow(ridesContainer, formatDate(ride.getStartTimeEpochMillis(), zone), stats);
        }
    }

    private void addRow(LinearLayout container, String primaryText, String secondaryText) {
        View row = LayoutInflater.from(this).inflate(R.layout.item_history_row, container, false);
        TextView primary = row.findViewById(R.id.historyPrimaryText);
        TextView secondary = row.findViewById(R.id.historySecondaryText);
        primary.setText(primaryText);
        secondary.setText(secondaryText);
        container.addView(row);
    }

    private String formatMonth(YearMonth month) {
        return month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()));
    }

    private String formatDate(long startTimeEpochMillis, ZoneId zone) {
        return DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", Locale.getDefault())
                .format(Instant.ofEpochMilli(startTimeEpochMillis).atZone(zone));
    }

    private String formatTotals(RideStatistics.Totals totals) {
        return formatDuration(totals.getDurationMillis()) + " · "
                + getString(R.string.distance_format, totals.getDistanceMeters() / 1000.0);
    }

    private String formatDuration(long durationMillis) {
        long totalMinutes = durationMillis / 60000L;
        long hours = totalMinutes / 60L;
        long minutes = totalMinutes % 60L;
        if (hours > 0L) {
            return String.format(Locale.getDefault(), "%d h %02d min", hours, minutes);
        }
        if (totalMinutes > 0L) {
            return String.format(Locale.getDefault(), "%d min", totalMinutes);
        }
        return String.format(Locale.getDefault(), "%d s", durationMillis / 1000L);
    }
}
