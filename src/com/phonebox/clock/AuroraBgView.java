package com.phonebox.clock;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;

/**
 * Lightweight procedural aurora/wave background drawn on Canvas.
 * Renders crisp dark navy, cyan, teal, violet, and magenta light ribbons
 * on any resolution with zero bitmap bloat (compatible with Android 4.1+).
 */
public class AuroraBgView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private int lastW = -1;
    private int lastH = -1;

    private Shader baseShader;
    private Shader glowCyan;
    private Shader glowViolet;
    private Shader wave1Shader;
    private Shader wave2Shader;
    private Shader wave3Shader;

    public AuroraBgView(Context context) {
        super(context);
    }

    public AuroraBgView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public AuroraBgView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    private void buildShaders(int w, int h) {
        baseShader = new LinearGradient(0, 0, w, h,
                new int[] { 0xFF040712, 0xFF090F29, 0xFF120B2B, 0xFF050814 },
                new float[] { 0f, 0.35f, 0.72f, 1f },
                Shader.TileMode.CLAMP);

        glowCyan = new RadialGradient(w * 0.62f, h * 0.14f, Math.max(w, h) * 0.52f,
                new int[] { 0x5500D8E8, 0x22007AA8, 0x00000000 },
                new float[] { 0f, 0.45f, 1f },
                Shader.TileMode.CLAMP);

        glowViolet = new RadialGradient(w * 0.34f, h * 0.58f, Math.max(w, h) * 0.58f,
                new int[] { 0x488E44EC, 0x224A238C, 0x00000000 },
                new float[] { 0f, 0.5f, 1f },
                Shader.TileMode.CLAMP);

        wave1Shader = new LinearGradient(w * 0.15f, h, w * 0.85f, 0,
                new int[] { 0x0000B4D8, 0x5500C8E0, 0x6640E0D0, 0x001E3A8A },
                new float[] { 0f, 0.35f, 0.65f, 1f },
                Shader.TileMode.CLAMP);

        wave2Shader = new LinearGradient(0, h * 0.45f, w, h * 0.55f,
                new int[] { 0x005B21B6, 0x667C3AED, 0x77C026D3, 0x005B21B6 },
                new float[] { 0f, 0.38f, 0.7f, 1f },
                Shader.TileMode.CLAMP);

        wave3Shader = new LinearGradient(w * 0.25f, h * 0.8f, w * 0.95f, h * 0.25f,
                new int[] { 0x0000E5FF, 0x4400B8D4, 0x55D946EF, 0x00EC4899 },
                new float[] { 0f, 0.3f, 0.68f, 1f },
                Shader.TileMode.CLAMP);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        if (w != lastW || h != lastH) {
            buildShaders(w, h);
            lastW = w;
            lastH = h;
        }

        // 1. Deep navy-indigo base gradient
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(baseShader);
        canvas.drawRect(0, 0, w, h, paint);

        // 2. Soft ambient radial glows
        paint.setShader(glowViolet);
        canvas.drawRect(0, 0, w, h, paint);
        paint.setShader(glowCyan);
        canvas.drawRect(0, 0, w, h, paint);

        // 3. Flowing cyan ribbon rising toward top-right
        path.reset();
        path.moveTo(w * 0.18f, h);
        path.cubicTo(w * 0.36f, h * 0.72f, w * 0.62f, h * 0.56f, w * 0.84f, 0);
        path.lineTo(w * 0.98f, 0);
        path.cubicTo(w * 0.74f, h * 0.52f, w * 0.50f, h * 0.76f, w * 0.34f, h);
        path.close();
        paint.setShader(wave1Shader);
        canvas.drawPath(path, paint);

        // 4. Sweeping purple-magenta wave across the middle
        path.reset();
        path.moveTo(0, h * 0.78f);
        path.cubicTo(w * 0.24f, h * 0.32f, w * 0.54f, h * 0.88f, w, h * 0.50f);
        path.lineTo(w, h * 0.86f);
        path.cubicTo(w * 0.56f, h * 0.96f, w * 0.28f, h * 0.52f, 0, h);
        path.close();
        paint.setShader(wave2Shader);
        canvas.drawPath(path, paint);

        // 5. Crisp glowing thin accent ribbons
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Math.max(2f, h * 0.008f));
        paint.setShader(wave3Shader);

        path.reset();
        path.moveTo(w * 0.22f, h);
        path.cubicTo(w * 0.42f, h * 0.66f, w * 0.68f, h * 0.38f, w * 0.81f, 0);
        canvas.drawPath(path, paint);

        paint.setStrokeWidth(Math.max(1.5f, h * 0.005f));
        paint.setShader(wave2Shader);
        path.reset();
        path.moveTo(0, h * 0.48f);
        path.cubicTo(w * 0.28f, h * 0.24f, w * 0.58f, h * 0.92f, w, h * 0.58f);
        canvas.drawPath(path, paint);

        paint.setShader(null);
    }
}
