package com.picora.heritage;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

/**
 * Interactive offline-capable Blue & White Heritage Map rendered on Canvas.
 * Supports both India Focus View and World Heritage View, with pinch-to-zoom,
 * drag panning, region filtering, and selectable pins.
 */
public class IndiaMapView extends View {
    public interface OnPinSelectedListener {
        void onPinSelected(HeritageItem item);
    }

    // Simplified outline of India in (longitude, latitude) degrees
    private static final double[][] INDIA_OUTLINE = {
            {68.2, 23.8}, {68.7, 22.8}, {69.5, 22.2}, {71.5, 20.9}, {72.8, 20.8},
            {72.9, 19.0}, {73.3, 16.9}, {74.2, 14.8}, {75.0, 12.6}, {76.2, 10.0},
            {77.5, 8.1},  {78.3, 8.8},  {79.9, 10.3}, {80.3, 13.1}, {80.2, 15.1},
            {82.3, 16.9}, {84.9, 19.1}, {86.9, 20.6}, {88.2, 21.7}, {89.0, 22.2},
            {88.6, 23.8}, {89.2, 25.1}, {90.0, 26.2}, {91.4, 26.0}, {92.5, 25.0},
            {92.9, 23.0}, {93.4, 22.3}, {94.4, 24.1}, {95.2, 26.0}, {96.9, 27.9},
            {95.9, 29.1}, {93.2, 28.4}, {91.8, 27.6}, {89.8, 27.0}, {88.2, 27.8},
            {87.8, 26.5}, {84.4, 27.4}, {81.3, 28.3}, {79.8, 30.2}, {78.6, 31.4},
            {77.9, 32.8}, {76.8, 34.4}, {75.2, 35.6}, {73.9, 34.8}, {74.0, 32.7},
            {73.6, 30.3}, {71.0, 28.0}, {69.5, 26.2}, {69.0, 24.7}
    };

    // Simplified Eurasia/Africa silhouette for Global Heritage View
    private static final double[][][] WORLD_REGIONS = {
            // Europe + Mediterranean + Middle East + Asia
            {
                    {5, 48}, {12, 46}, {18, 42}, {25, 38}, {32, 36}, {36, 32}, {44, 28},
                    {52, 24}, {60, 25}, {68, 24}, {74, 15}, {78, 8},  {84, 18}, {90, 22},
                    {98, 16}, {104, 12}, {110, 18}, {118, 26}, {122, 36}, {124, 46},
                    {116, 52}, {100, 56}, {78, 56}, {56, 54}, {36, 52}, {18, 52}
            },
            // North-East Africa (Egypt & Nile corridor)
            {
                    {8, 35}, {20, 32}, {33, 31}, {36, 22}, {40, 12}, {34, 6}, {22, 4}, {10, 12}, {6, 26}
            }
    };

    private boolean globalMode = false;

    private final List<HeritageItem> items = new ArrayList<>();
    private final ThemeHelper th;
    private final ScaleGestureDetector scaleDetector;
    private OnPinSelectedListener listener;
    private String selectedId;
    private String lang = "en";

    private float scale = 1.0f;
    private float panX = 0f;
    private float panY = 0f;
    private float lastTouchX = 0f;
    private float lastTouchY = 0f;
    private float downX = 0f;
    private float downY = 0f;
    private boolean dragging = false;

    private final Paint landPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pinPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint haloPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pinStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint oceanPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public IndiaMapView(Context ctx, ThemeHelper th) {
        super(ctx);
        this.th = th;
        setFocusable(true);
        setContentDescription("Interactive Blue and White cultural heritage map");

        oceanPaint.setColor(th.dark ? Color.parseColor("#0D1E31") : Color.parseColor("#EAF3FF"));
        landPaint.setColor(th.dark ? Color.parseColor("#183250") : Color.parseColor("#FFFFFF"));
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setColor(th.primary);
        borderPaint.setStrokeWidth(ThemeHelper.dp(ctx, 2.2f));
        borderPaint.setStrokeJoin(Paint.Join.ROUND);

        gridPaint.setStyle(Paint.Style.STROKE);
        gridPaint.setColor(th.dark ? Color.parseColor("#1F3957") : Color.parseColor("#C9DCF5"));
        gridPaint.setStrokeWidth(ThemeHelper.dp(ctx, 1.0f));
        gridPaint.setPathEffect(new DashPathEffect(new float[]{8, 10}, 0));

        pinStrokePaint.setStyle(Paint.Style.STROKE);
        pinStrokePaint.setColor(Color.WHITE);
        pinStrokePaint.setStrokeWidth(ThemeHelper.dp(ctx, 2.2f));

        labelPaint.setColor(th.dark ? Color.WHITE : th.darkNavy);
        labelPaint.setTextSize(ThemeHelper.dp(ctx, 11.5f));
        labelPaint.setFakeBoldText(true);
        labelBgPaint.setColor(th.dark ? Color.parseColor("#E6112238") : Color.parseColor("#F5FFFFFF"));

        scaleDetector = new ScaleGestureDetector(ctx, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override
            public boolean onScale(ScaleGestureDetector detector) {
                scale = Math.max(1.0f, Math.min(3.5f, scale * detector.getScaleFactor()));
                clampPan();
                invalidate();
                return true;
            }
        });
    }

    public void setData(List<HeritageItem> newItems, String selectedId, String lang, boolean globalMode) {
        items.clear();
        items.addAll(newItems);
        this.selectedId = selectedId;
        this.lang = lang;
        if (this.globalMode != globalMode) {
            this.globalMode = globalMode;
            scale = 1.0f;
            panX = 0f;
            panY = 0f;
        }
        invalidate();
    }

    public void setSelectedId(String id) {
        this.selectedId = id;
        invalidate();
    }

    public void setOnPinSelectedListener(OnPinSelectedListener l) {
        this.listener = l;
    }

    public void zoomBy(float factor) {
        scale = Math.max(1.0f, Math.min(3.5f, scale * factor));
        clampPan();
        invalidate();
    }

    public void resetView() {
        scale = 1.0f;
        panX = 0f;
        panY = 0f;
        invalidate();
    }

    private double minLon() { return globalMode ? 5.0 : 66.5; }
    private double maxLon() { return globalMode ? 124.0 : 98.5; }
    private double minLat() { return globalMode ? 5.0 : 6.5; }
    private double maxLat() { return globalMode ? 54.0 : 37.0; }

    private float[] project(double lon, double lat, float w, float h) {
        float pad = ThemeHelper.dp(getContext(), 20);
        float availW = Math.max(1, w - pad * 2);
        float availH = Math.max(1, h - pad * 2);
        double lonSpan = maxLon() - minLon();
        double latSpan = maxLat() - minLat();
        float ratio = (float) Math.min(availW / lonSpan, availH / latSpan);
        float mapW = (float) (lonSpan * ratio);
        float mapH = (float) (latSpan * ratio);
        float offsetX = (w - mapW) / 2f;
        float offsetY = (h - mapH) / 2f;
        float x = offsetX + (float) ((lon - minLon()) * ratio);
        float y = offsetY + (float) ((maxLat() - lat) * ratio);
        return new float[]{x, y};
    }

    private float[] toScreen(double lon, double lat, float w, float h) {
        float[] p = project(lon, lat, w, h);
        float cx = w / 2f;
        float cy = h / 2f;
        return new float[]{
                (p[0] - cx) * scale + cx + panX,
                (p[1] - cy) * scale + cy + panY
        };
    }

    private void clampPan() {
        float maxPanX = getWidth() * (scale - 1f) * 0.55f + ThemeHelper.dp(getContext(), 24);
        float maxPanY = getHeight() * (scale - 1f) * 0.55f + ThemeHelper.dp(getContext(), 24);
        panX = Math.max(-maxPanX, Math.min(maxPanX, panX));
        panY = Math.max(-maxPanY, Math.min(maxPanY, panY));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) return;

        // Blue & white ocean backdrop
        canvas.drawRoundRect(new RectF(0, 0, w, h),
                ThemeHelper.dp(getContext(), 20), ThemeHelper.dp(getContext(), 20), oceanPaint);

        // Coordinate grid
        int latStep = globalMode ? 10 : 5;
        int lonStep = globalMode ? 20 : 5;
        for (int lat = (int) minLat(); lat <= (int) maxLat(); lat += latStep) {
            float[] a = toScreen(minLon(), lat, w, h);
            float[] b = toScreen(maxLon(), lat, w, h);
            canvas.drawLine(a[0], a[1], b[0], b[1], gridPaint);
        }
        for (int lon = (int) minLon(); lon <= (int) maxLon(); lon += lonStep) {
            float[] a = toScreen(lon, minLat(), w, h);
            float[] b = toScreen(lon, maxLat(), w, h);
            canvas.drawLine(a[0], a[1], b[0], b[1], gridPaint);
        }

        if (globalMode) {
            for (double[][] region : WORLD_REGIONS) {
                Path path = new Path();
                for (int i = 0; i < region.length; i++) {
                    float[] pt = toScreen(region[i][0], region[i][1], w, h);
                    if (i == 0) path.moveTo(pt[0], pt[1]);
                    else path.lineTo(pt[0], pt[1]);
                }
                path.close();
                canvas.drawPath(path, landPaint);
                canvas.drawPath(path, borderPaint);
            }
        } else {
            Path path = new Path();
            for (int i = 0; i < INDIA_OUTLINE.length; i++) {
                float[] pt = toScreen(INDIA_OUTLINE[i][0], INDIA_OUTLINE[i][1], w, h);
                if (i == 0) path.moveTo(pt[0], pt[1]);
                else path.lineTo(pt[0], pt[1]);
            }
            path.close();
            canvas.drawPath(path, landPaint);
            canvas.drawPath(path, borderPaint);
        }

        // Draw heritage pins
        float baseR = ThemeHelper.dp(getContext(), 7.5f);
        float selR = ThemeHelper.dp(getContext(), 11.5f);
        for (HeritageItem item : items) {
            if (!globalMode && "Global".equals(item.region)) continue;
            boolean isSel = item.id.equals(selectedId);
            float[] pt = toScreen(item.longitude, item.latitude, w, h);
            if (isSel) {
                haloPaint.setColor(th.dark ? Color.parseColor("#5542A5F5") : Color.parseColor("#441565C0"));
                canvas.drawCircle(pt[0], pt[1], selR + ThemeHelper.dp(getContext(), 8), haloPaint);
                pinPaint.setColor(th.dark ? th.secondary : th.darkNavy);
                canvas.drawCircle(pt[0], pt[1], selR, pinPaint);
                canvas.drawCircle(pt[0], pt[1], selR, pinStrokePaint);
            } else {
                pinPaint.setColor("Global".equals(item.region)
                        ? Color.parseColor("#1E88E5") : th.primary);
                canvas.drawCircle(pt[0], pt[1], baseR, pinPaint);
                canvas.drawCircle(pt[0], pt[1], baseR, pinStrokePaint);
            }
        }

        // Draw crisp label pill for selected pin on top
        for (HeritageItem item : items) {
            if (!item.id.equals(selectedId)) continue;
            if (!globalMode && "Global".equals(item.region)) continue;
            float[] pt = toScreen(item.longitude, item.latitude, w, h);
            String title = item.content(lang).title;
            float tw = labelPaint.measureText(title);
            float padH = ThemeHelper.dp(getContext(), 10);
            float padV = ThemeHelper.dp(getContext(), 5);
            float lx = Math.max(8, Math.min(w - tw - padH * 2 - 8, pt[0] - tw / 2f - padH));
            float ly = pt[1] - selR - ThemeHelper.dp(getContext(), 34);
            if (ly < 8) ly = pt[1] + selR + ThemeHelper.dp(getContext(), 8);
            RectF bg = new RectF(lx, ly, lx + tw + padH * 2, ly + ThemeHelper.dp(getContext(), 24));
            canvas.drawRoundRect(bg, ThemeHelper.dp(getContext(), 12), ThemeHelper.dp(getContext(), 12), labelBgPaint);
            Paint pillBorder = new Paint(Paint.ANTI_ALIAS_FLAG);
            pillBorder.setStyle(Paint.Style.STROKE);
            pillBorder.setColor(th.cardBorder);
            pillBorder.setStrokeWidth(ThemeHelper.dp(getContext(), 1.2f));
            canvas.drawRoundRect(bg, ThemeHelper.dp(getContext(), 12), ThemeHelper.dp(getContext(), 12), pillBorder);
            canvas.drawText(title, lx + padH, bg.bottom - padV - 2, labelPaint);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        scaleDetector.onTouchEvent(event);
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            lastTouchX = event.getX();
            lastTouchY = event.getY();
            downX = event.getX();
            downY = event.getY();
            dragging = false;
            return true;
        } else if (action == MotionEvent.ACTION_MOVE) {
            if (!scaleDetector.isInProgress()) {
                float dx = event.getX() - lastTouchX;
                float dy = event.getY() - lastTouchY;
                if (Math.hypot(event.getX() - downX, event.getY() - downY) > ThemeHelper.dp(getContext(), 6)) {
                    dragging = true;
                }
                panX += dx;
                panY += dy;
                clampPan();
                invalidate();
            }
            lastTouchX = event.getX();
            lastTouchY = event.getY();
            return true;
        } else if (action == MotionEvent.ACTION_UP) {
            if (!dragging && !scaleDetector.isInProgress()) {
                handleTap(event.getX(), event.getY());
            }
            performClick();
            return true;
        }
        return super.onTouchEvent(event);
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    private void handleTap(float tx, float ty) {
        float hitRadius = ThemeHelper.dp(getContext(), 28);
        HeritageItem closest = null;
        float bestDist = hitRadius;
        float w = getWidth();
        float h = getHeight();
        for (HeritageItem item : items) {
            if (!globalMode && "Global".equals(item.region)) continue;
            float[] pt = toScreen(item.longitude, item.latitude, w, h);
            float d = (float) Math.hypot(tx - pt[0], ty - pt[1]);
            if (d < bestDist) {
                bestDist = d;
                closest = item;
            }
        }
        if (closest != null) {
            selectedId = closest.id;
            invalidate();
            if (listener != null) listener.onPinSelected(closest);
        }
    }
}
