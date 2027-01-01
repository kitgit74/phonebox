package com.phonebox.clock;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

/**
 * Lightweight vector-style weather icon drawn directly on Canvas.
 * Works identically on old Android 4.1+ devices with no emoji font needed.
 */
public class WeatherIconView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int weatherCode = -1;
    private boolean isDay = true;
    private final RectF oval = new RectF();

    public WeatherIconView(Context context) {
        super(context);
    }

    public WeatherIconView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public WeatherIconView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    public void setWeather(int weatherCode, boolean isDay) {
        this.weatherCode = weatherCode;
        this.isDay = isDay;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        float s = Math.min(w, h);
        float cx = w / 2f;
        float cy = h / 2f;

        if (weatherCode < 0) {
            // Neutral loading ring
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(s * 0.06f);
            paint.setColor(0x55FFFFFF);
            canvas.drawCircle(cx, cy, s * 0.28f, paint);
            return;
        }

        if (weatherCode == 0 || weatherCode == 1) {
            if (isDay) {
                drawSun(canvas, cx, cy, s * 0.22f, s * 0.38f, s * 0.055f);
            } else {
                drawMoon(canvas, cx, cy, s * 0.25f);
            }
            if (weatherCode == 1) {
                drawCloud(canvas, cx + s * 0.1f, cy + s * 0.15f, s * 0.56f, 0xFFE0E6ED);
            }
        } else if (weatherCode == 2) {
            if (isDay) {
                drawSun(canvas, cx - s * 0.14f, cy - s * 0.14f, s * 0.14f, s * 0.25f, s * 0.04f);
            } else {
                drawMoon(canvas, cx - s * 0.14f, cy - s * 0.14f, s * 0.16f);
            }
            drawCloud(canvas, cx + s * 0.03f, cy + s * 0.12f, s * 0.72f, 0xFFD9E1EB);
        } else if (weatherCode == 3) {
            drawCloud(canvas, cx - s * 0.08f, cy - s * 0.04f, s * 0.62f, 0xFF8E99A8);
            drawCloud(canvas, cx + s * 0.04f, cy + s * 0.12f, s * 0.76f, 0xFFCBD5E1);
        } else if (weatherCode == 45 || weatherCode == 48) {
            drawCloud(canvas, cx, cy - s * 0.06f, s * 0.68f, 0xFFAEB9C7);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeWidth(s * 0.055f);
            paint.setColor(0xFF94A3B8);
            canvas.drawLine(cx - s * 0.28f, cy + s * 0.18f, cx + s * 0.28f, cy + s * 0.18f, paint);
            canvas.drawLine(cx - s * 0.22f, cy + s * 0.30f, cx + s * 0.22f, cy + s * 0.30f, paint);
        } else if ((weatherCode >= 51 && weatherCode <= 67) || (weatherCode >= 80 && weatherCode <= 82)) {
            drawCloud(canvas, cx, cy - s * 0.08f, s * 0.74f, 0xFFB0BEC5);
            drawRain(canvas, cx, cy + s * 0.14f, s);
        } else if ((weatherCode >= 71 && weatherCode <= 77) || weatherCode == 85 || weatherCode == 86) {
            drawCloud(canvas, cx, cy - s * 0.08f, s * 0.74f, 0xFFDCE6F2);
            drawSnow(canvas, cx, cy + s * 0.18f, s);
        } else if (weatherCode >= 95) {
            drawCloud(canvas, cx, cy - s * 0.10f, s * 0.74f, 0xFF90A4AE);
            drawBolt(canvas, cx, cy + s * 0.04f, s);
        } else {
            drawCloud(canvas, cx, cy + s * 0.04f, s * 0.74f, 0xFFCBD5E1);
        }
    }

    private void drawSun(Canvas c, float cx, float cy, float r, float rayOuter, float rayWidth) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(rayWidth);
        paint.setColor(0xFFFFCA28);
        float rayInner = r + rayWidth * 1.1f;
        for (int i = 0; i < 8; i++) {
            double angle = i * Math.PI / 4.0;
            float x1 = cx + (float) (Math.cos(angle) * rayInner);
            float y1 = cy + (float) (Math.sin(angle) * rayInner);
            float x2 = cx + (float) (Math.cos(angle) * rayOuter);
            float y2 = cy + (float) (Math.sin(angle) * rayOuter);
            c.drawLine(x1, y1, x2, y2, paint);
        }
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFFFFD54F);
        c.drawCircle(cx, cy, r, paint);
    }

    private void drawMoon(Canvas c, float cx, float cy, float r) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFFFFE082);
        c.drawCircle(cx, cy, r, paint);
        paint.setColor(0xFF12161E);
        c.drawCircle(cx + r * 0.42f, cy - r * 0.25f, r * 0.85f, paint);
    }

    private void drawCloud(Canvas c, float cx, float cy, float width, int color) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(color);
        float h = width * 0.34f;
        oval.set(cx - width * 0.5f, cy - h * 0.35f, cx + width * 0.5f, cy + h * 0.65f);
        c.drawRoundRect(oval, h * 0.5f, h * 0.5f, paint);
        c.drawCircle(cx - width * 0.16f, cy - h * 0.22f, width * 0.22f, paint);
        c.drawCircle(cx + width * 0.15f, cy - h * 0.10f, width * 0.17f, paint);
    }

    private void drawRain(Canvas c, float cx, float topY, float s) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(s * 0.055f);
        paint.setColor(0xFF4FC3F7);
        float dx = s * 0.18f;
        float len = s * 0.14f;
        float slant = -s * 0.05f;
        for (int i = -1; i <= 1; i++) {
            float x = cx + i * dx;
            float y = topY + (i == 0 ? s * 0.06f : 0f);
            c.drawLine(x, y, x + slant, y + len, paint);
        }
    }

    private void drawSnow(Canvas c, float cx, float topY, float s) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFFE3F2FD);
        float r = s * 0.045f;
        c.drawCircle(cx - s * 0.18f, topY + s * 0.03f, r, paint);
        c.drawCircle(cx, topY + s * 0.12f, r, paint);
        c.drawCircle(cx + s * 0.18f, topY + s * 0.03f, r, paint);
    }

    private void drawBolt(Canvas c, float cx, float topY, float s) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        paint.setStrokeWidth(s * 0.06f);
        paint.setColor(0xFFFFD54F);
        c.drawLine(cx + s * 0.04f, topY, cx - s * 0.07f, topY + s * 0.17f, paint);
        c.drawLine(cx - s * 0.07f, topY + s * 0.17f, cx + s * 0.04f, topY + s * 0.17f, paint);
        c.drawLine(cx + s * 0.04f, topY + s * 0.17f, cx - s * 0.06f, topY + s * 0.34f, paint);
    }
}
