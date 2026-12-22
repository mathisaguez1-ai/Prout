package com.mathisaguez.prout;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

public final class RideRepository {
    private static final String DATABASE_NAME = "prout_rides.db";
    private static final int DATABASE_VERSION = 1;
    private static final String TABLE_RIDES = "rides";
    private static final String COLUMN_ID = "id";
    private static final String COLUMN_START_TIME = "start_time";
    private static final String COLUMN_DURATION = "duration_ms";
    private static final String COLUMN_DISTANCE = "distance_m";
    private static final String[] COLUMNS = {COLUMN_ID, COLUMN_START_TIME, COLUMN_DURATION, COLUMN_DISTANCE};

    private static RideRepository instance;

    private final SQLiteOpenHelper helper;

    private RideRepository(Context context) {
        helper = new SQLiteOpenHelper(context.getApplicationContext(), DATABASE_NAME, null, DATABASE_VERSION) {
            @Override
            public void onCreate(SQLiteDatabase database) {
                database.execSQL("CREATE TABLE " + TABLE_RIDES + " ("
                        + COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                        + COLUMN_START_TIME + " INTEGER NOT NULL, "
                        + COLUMN_DURATION + " INTEGER NOT NULL, "
                        + COLUMN_DISTANCE + " REAL NOT NULL)");
            }

            @Override
            public void onUpgrade(SQLiteDatabase database, int oldVersion, int newVersion) {
                database.execSQL("DROP TABLE IF EXISTS " + TABLE_RIDES);
                onCreate(database);
            }
        };
    }

    public static synchronized RideRepository getInstance(Context context) {
        if (instance == null) {
            instance = new RideRepository(context);
        }
        return instance;
    }

    public long addRide(long startTimeEpochMillis, long durationMillis, double distanceMeters) {
        ContentValues values = new ContentValues();
        values.put(COLUMN_START_TIME, startTimeEpochMillis);
        values.put(COLUMN_DURATION, durationMillis);
        values.put(COLUMN_DISTANCE, distanceMeters);
        return helper.getWritableDatabase().insert(TABLE_RIDES, null, values);
    }

    public List<RideRecord> getAllRides() {
        List<RideRecord> rides = new ArrayList<>();
        Cursor cursor = helper.getReadableDatabase().query(
                TABLE_RIDES,
                COLUMNS,
                null,
                null,
                null,
                null,
                COLUMN_START_TIME + " DESC");
        try {
            while (cursor.moveToNext()) {
                rides.add(new RideRecord(
                        cursor.getLong(0),
                        cursor.getLong(1),
                        cursor.getLong(2),
                        cursor.getDouble(3)));
            }
        } finally {
            cursor.close();
        }
        return rides;
    }
}
