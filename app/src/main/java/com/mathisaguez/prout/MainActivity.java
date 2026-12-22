package com.mathisaguez.prout;

import android.Manifest;
import android.app.Activity;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.widget.Button;
import android.widget.TextView;

import java.util.Collections;
import java.util.Locale;

public final class MainActivity extends Activity implements RideService.Listener {
    private static final int PERMISSIONS_REQUEST = 1001;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final ServiceConnection connection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder binder) {
            if (!(binder instanceof RideService.LocalBinder)) {
                return;
            }
            rideService = ((RideService.LocalBinder) binder).getService();
            rideService.setListener(MainActivity.this);
            if (startWhenConnected) {
                startWhenConnected = false;
                rideService.startTracking();
            }
            renderRide();
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            rideService = null;
            handler.removeCallbacks(ticker);
        }
    };

    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            if (rideService != null && rideService.isTracking()) {
                renderRide();
            }
        }
    };

    private RideService rideService;
    private boolean bound;
    private boolean startWhenConnected;
    private TextView statusText;
    private TextView durationText;
    private TextView distanceText;
    private TextView speedText;
    private Button toggleButton;
    private RouteView routeView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        statusText = findViewById(R.id.statusText);
        durationText = findViewById(R.id.durationText);
        distanceText = findViewById(R.id.distanceText);
        speedText = findViewById(R.id.speedText);
        toggleButton = findViewById(R.id.toggleButton);
        routeView = findViewById(R.id.routeView);
        toggleButton.setOnClickListener(view -> onToggleClicked());
        findViewById(R.id.historyButton).setOnClickListener(view ->
                startActivity(new Intent(this, RideHistoryActivity.class)));
        renderIdle();
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (hasLocationPermission()) {
            bindRideService();
        } else {
            statusText.setText(R.string.location_permission_required);
        }
    }

    @Override
    protected void onStop() {
        unbindRideService();
        super.onStop();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != PERMISSIONS_REQUEST) {
            return;
        }
        if (hasLocationPermission()) {
            startTrackingWhenPossible();
        } else {
            startWhenConnected = false;
            statusText.setText(R.string.location_permission_required);
        }
    }

    @Override
    public void onRideChanged() {
        renderRide();
    }

    private void onToggleClicked() {
        if (rideService != null && rideService.isTracking()) {
            startWhenConnected = false;
            rideService.stopTracking();
            renderRide();
            unbindRideService();
            return;
        }
        if (!hasLocationPermission() || needsNotificationPermission()) {
            startWhenConnected = true;
            requestTrackingPermissions();
            return;
        }
        startTrackingWhenPossible();
    }

    private void startTrackingWhenPossible() {
        if (!hasLocationPermission()) {
            statusText.setText(R.string.location_permission_required);
            return;
        }
        startWhenConnected = true;
        if (rideService != null) {
            startWhenConnected = false;
            rideService.startTracking();
            renderRide();
        } else {
            bindRideService();
        }
    }

    private void bindRideService() {
        if (bound || !hasLocationPermission()) {
            return;
        }
        Intent intent = new Intent(this, RideService.class);
        bound = bindService(intent, connection, Context.BIND_AUTO_CREATE);
        if (!bound && startWhenConnected) {
            startWhenConnected = false;
            statusText.setText(R.string.start_error);
        }
    }

    private void unbindRideService() {
        handler.removeCallbacks(ticker);
        if (rideService != null) {
            rideService.setListener(null);
        }
        if (bound) {
            unbindService(connection);
            bound = false;
        }
        rideService = null;
    }

    private void renderIdle() {
        statusText.setText(R.string.status_ready);
        durationText.setText(R.string.duration_initial);
        distanceText.setText(getString(R.string.distance_format, 0.0));
        speedText.setText(getString(R.string.speed_format, 0.0));
        toggleButton.setText(R.string.start);
        toggleButton.setContentDescription(getString(R.string.start));
        routeView.setEmptyMessage(getString(R.string.route_empty));
        routeView.setPoints(Collections.emptyList());
    }

    private void renderRide() {
        if (rideService == null) {
            return;
        }
        boolean tracking = rideService.isTracking();
        boolean started = rideService.hasSession();
        statusText.setText(tracking ? R.string.status_tracking : started ? R.string.status_finished : R.string.status_ready);
        toggleButton.setText(tracking ? R.string.stop : started ? R.string.new_ride : R.string.start);
        toggleButton.setContentDescription(getString(tracking ? R.string.stop : started ? R.string.new_ride : R.string.start));
        durationText.setText(formatDuration(rideService.getDurationMillis()));
        distanceText.setText(getString(R.string.distance_format, rideService.getDistanceMeters() / 1000.0));
        speedText.setText(getString(R.string.speed_format, rideService.getAverageSpeedKilometersPerHour()));
        routeView.setEmptyMessage(getString(tracking ? R.string.route_waiting : R.string.route_no_points));
        routeView.setPoints(rideService.getPoints());
        handler.removeCallbacks(ticker);
        if (tracking) {
            handler.postDelayed(ticker, 1000L);
        }
    }

    private String formatDuration(long durationMillis) {
        long totalSeconds = durationMillis / 1000L;
        long hours = totalSeconds / 3600L;
        long minutes = (totalSeconds % 3600L) / 60L;
        long seconds = totalSeconds % 60L;
        return String.format(Locale.getDefault(), "%02d:%02d:%02d", hours, minutes, seconds);
    }

    private boolean hasLocationPermission() {
        return checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    private boolean needsNotificationPermission() {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED;
    }

    private void requestTrackingPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestPermissions(
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.POST_NOTIFICATIONS},
                    PERMISSIONS_REQUEST);
        } else {
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, PERMISSIONS_REQUEST);
        }
    }
}
