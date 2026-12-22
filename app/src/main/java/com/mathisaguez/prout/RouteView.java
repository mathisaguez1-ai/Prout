package com.mathisaguez.prout;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class RouteView extends View {
    private final Paint routePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint startPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint endPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private List<GeoPoint> points = Collections.emptyList();
    private double[] projectedX = new double[0];
    private double[] projectedY = new double[0];
    private float[] screenX = new float[0];
    private float[] screenY = new float[0];
    private String emptyMessage;

    public RouteView(Context context, AttributeSet attrs) {
        super(context, attrs);
        float density = getResources().getDisplayMetrics().density;
        routePaint.setColor(Color.parseColor("#00696D"));
        routePaint.setStyle(Paint.Style.STROKE);
        routePaint.setStrokeWidth(5.0f * density);
        routePaint.setStrokeCap(Paint.Cap.ROUND);
        routePaint.setStrokeJoin(Paint.Join.ROUND);
        startPaint.setColor(Color.parseColor("#2E7D32"));
        endPaint.setColor(Color.parseColor("#C62828"));
        textPaint.setColor(Color.parseColor("#5F6368"));
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTextSize(16.0f * density);
        emptyMessage = getContext().getString(R.string.route_empty);
        setContentDescription(getContext().getString(R.string.route_description));
    }

    public void setPoints(List<GeoPoint> points) {
        this.points = new ArrayList<>(points);
        int count = this.points.size();
        projectedX = new double[count];
        projectedY = new double[count];
        screenX = new float[count];
        screenY = new float[count];
        invalidate();
    }

    public void setEmptyMessage(String emptyMessage) {
        this.emptyMessage = emptyMessage;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawColor(Color.WHITE);
        float width = getWidth();
        float height = getHeight();
        float density = getResources().getDisplayMetrics().density;
        if (points.isEmpty()) {
            canvas.drawText(emptyMessage, width / 2.0f, height / 2.0f, textPaint);
            return;
        }
        if (points.size() == 1) {
            canvas.drawCircle(width / 2.0f, height / 2.0f, 8.0f * density, startPaint);
            return;
        }

        int count = points.size();
        double minX = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE;
        double minY = Double.MAX_VALUE;
        double maxY = -Double.MAX_VALUE;
        double longitudeScale = Math.cos(Math.toRadians(points.get(0).getLatitude()));
        for (int i = 0; i < count; i++) {
            GeoPoint point = points.get(i);
            double x = point.getLongitude() * longitudeScale;
            double y = -point.getLatitude();
            projectedX[i] = x;
            projectedY[i] = y;
            minX = Math.min(minX, x);
            maxX = Math.max(maxX, x);
            minY = Math.min(minY, y);
            maxY = Math.max(maxY, y);
        }

        float padding = 24.0f * density;
        float availableWidth = Math.max(1.0f, width - 2.0f * padding);
        float availableHeight = Math.max(1.0f, height - 2.0f * padding);
        double rangeX = maxX - minX;
        double rangeY = maxY - minY;
        float scaleX = rangeX == 0.0 ? Float.MAX_VALUE : (float) (availableWidth / rangeX);
        float scaleY = rangeY == 0.0 ? Float.MAX_VALUE : (float) (availableHeight / rangeY);
        float scale = Math.min(scaleX, scaleY);
        if (scale <= 0.0f || Float.isNaN(scale) || Float.isInfinite(scale)) {
            scale = 1.0f;
        }
        double centerX = (minX + maxX) / 2.0;
        double centerY = (minY + maxY) / 2.0;
        path.reset();
        for (int i = 0; i < count; i++) {
            screenX[i] = (float) (width / 2.0 + (projectedX[i] - centerX) * scale);
            screenY[i] = (float) (height / 2.0 + (projectedY[i] - centerY) * scale);
            if (i == 0) {
                path.moveTo(screenX[i], screenY[i]);
            } else {
                path.lineTo(screenX[i], screenY[i]);
            }
        }
        canvas.drawPath(path, routePaint);
        canvas.drawCircle(screenX[0], screenY[0], 7.0f * density, startPaint);
        canvas.drawCircle(screenX[count - 1], screenY[count - 1], 7.0f * density, endPaint);
    }
}
