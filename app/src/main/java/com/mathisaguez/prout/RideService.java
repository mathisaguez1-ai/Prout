package com.mathisaguez.prout;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Binder;
import android.os.Build;
import android.os.IBinder;
import android.os.Looper;
import android.os.SystemClock;

import java.util.List;

public final class RideService extends Service implements LocationListener {
    public static final String ACTION_START = "com.mathisaguez.prout.action.START";
    private static final String CHANNEL_ID = "ride_tracking";
    private static final int NOTIFICATION_ID = 1;
    private static final long LOCATION_INTERVAL_MS = 1000L;
    private static final float LOCATION_MIN_DISTANCE_METERS = 2.0f;
    private static final float MAX_ACCURACY_METERS = 50.0f;

    private final IBinder binder = new LocalBinder();
    private final RideSession session = new RideSession();
    private LocationManager locationManager;
    private Listener listener;
    private RideRepository repository;
    private long startedAtEpochMillis;
    private boolean rideArchived;

    public final class LocalBinder extends Binder {
        public RideService getService() {
            return RideService.this;
        }
    }

    public interface Listener {
        void onRideChanged();
    }

    @Override
    public void onCreate() {
        super.onCreate();
        locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);
        repository = RideRepository.getInstance(getApplicationContext());
        createNotificationChannel();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return binder;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_START.equals(intent.getAction()) && hasLocationPermission()) {
            startTracking();
        } else if (intent != null && ACTION_START.equals(intent.getAction())) {
            stopSelf(startId);
        }
        return START_NOT_STICKY;
    }

    @Override
    public void onDestroy() {
        if (session.isTracking()) {
            long now = SystemClock.elapsedRealtime();
            session.stop(now);
            archiveRide(now);
        }
        removeLocationUpdates();
        listener = null;
        super.onDestroy();
    }

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    public boolean isTracking() {
        return session.isTracking();
    }

    public boolean hasSession() {
        return session.isStarted();
    }

    public double getDistanceMeters() {
        return session.getDistanceMeters();
    }

    public long getDurationMillis() {
        return session.getDurationMillis(SystemClock.elapsedRealtime());
    }

    public double getAverageSpeedKilometersPerHour() {
        return session.getAverageSpeedMetersPerSecond(SystemClock.elapsedRealtime()) * 3.6;
    }

    public List<GeoPoint> getPoints() {
        return session.getPoints();
    }

    public void startTracking() {
        if (session.isTracking() || !hasLocationPermission()) {
            return;
        }
        startedAtEpochMillis = System.currentTimeMillis();
        rideArchived = false;
        session.start(SystemClock.elapsedRealtime());
        startTrackingForeground();
        requestLocationUpdates();
        notifyChanged();
    }

    public void stopTracking() {
        if (!session.isTracking()) {
            stopSelf();
            return;
        }
        long now = SystemClock.elapsedRealtime();
        session.stop(now);
        archiveRide(now);
        removeLocationUpdates();
        stopTrackingForeground();
        notifyChanged();
        stopSelf();
    }

    private void archiveRide(long elapsedRealtime) {
        if (rideArchived || !session.isStarted()) {
            return;
        }
        long durationMillis = session.getDurationMillis(elapsedRealtime);
        if (durationMillis > 0L) {
            repository.addRide(startedAtEpochMillis, durationMillis, session.getDistanceMeters());
        }
        rideArchived = true;
    }

    @Override
    public void onLocationChanged(Location location) {
        if (!session.isTracking()) {
            return;
        }
        if (location.hasAccuracy() && location.getAccuracy() > MAX_ACCURACY_METERS) {
            return;
        }
        session.addPoint(new GeoPoint(location.getLatitude(), location.getLongitude()));
        notifyChanged();
    }

    private boolean hasLocationPermission() {
        return hasFineLocationPermission() || hasCoarseLocationPermission();
    }

    private boolean hasFineLocationPermission() {
        return checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    private boolean hasCoarseLocationPermission() {
        return checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    @SuppressLint("MissingPermission")
    private void requestLocationUpdates() {
        removeLocationUpdates();
        if (!hasLocationPermission() || locationManager == null) {
            return;
        }
        if (hasFineLocationPermission() && locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
            locationManager.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    LOCATION_INTERVAL_MS,
                    LOCATION_MIN_DISTANCE_METERS,
                    this,
                    Looper.getMainLooper());
        } else if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
            locationManager.requestLocationUpdates(
                    LocationManager.NETWORK_PROVIDER,
                    LOCATION_INTERVAL_MS,
                    LOCATION_MIN_DISTANCE_METERS,
                    this,
                    Looper.getMainLooper());
        } else {
            locationManager.requestLocationUpdates(
                    LocationManager.PASSIVE_PROVIDER,
                    0L,
                    0.0f,
                    this,
                    Looper.getMainLooper());
        }
    }

    private void removeLocationUpdates() {
        if (locationManager != null) {
            locationManager.removeUpdates(this);
        }
    }

    private void createNotificationChannel() {
        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW);
        NotificationManager manager = getSystemService(NotificationManager.class);
        manager.createNotificationChannel(channel);
    }

    private void startTrackingForeground() {
        Notification notification = buildNotification();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION);
        } else {
            startForeground(NOTIFICATION_ID, notification);
        }
    }

    private void stopTrackingForeground() {
        stopForeground(STOP_FOREGROUND_REMOVE);
    }

    private Notification buildNotification() {
        Intent intent = new Intent(this, MainActivity.class);
        PendingIntent contentIntent = PendingIntent.getActivity(
                this,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Builder(this, CHANNEL_ID)
                .setContentTitle(getString(R.string.notification_title))
                .setContentText(getString(R.string.notification_text))
                .setSmallIcon(R.drawable.ic_notification)
                .setContentIntent(contentIntent)
                .setOngoing(true)
                .setCategory(Notification.CATEGORY_SERVICE)
                .build();
    }

    private void notifyChanged() {
        if (listener != null) {
            listener.onRideChanged();
        }
    }
}
