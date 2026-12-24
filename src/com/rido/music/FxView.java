package com.rido.music;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.PowerManager;
import android.os.SystemClock;
import android.view.View;

/**
 * Dua indikator kecil saja: equalizer lagu aktif dan cincin buffering.
 * Tidak ada latar bergerak atau partikel. Berhenti menggambar saat
 * di luar layar, aplikasi di latar, atau lagu dijeda.
 */
public class FxView extends View {
    public static final int EQ = 1;
    public static final int RING = 3;
    public static final int SHIMMER = 4;

    private static volatile boolean globalPaused = false;

    public static void setGlobalPaused(boolean paused) {
        globalPaused = paused;
    }

    private final int mode;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int accent = 0xFFE8B44A;
    private boolean playing = true;
    private boolean loopRunning = false;

    private final Runnable frame = new Runnable() {
        @Override
        public void run() {
            loopRunning = false;
            if (!isAttachedToWindow() || getVisibility() != VISIBLE) return;
            if (shouldAnimate()) {
                invalidate();
                schedule();
            } else {
                loopRunning = true;
                postDelayed(frame, 400);
            }
        }
    };

    public FxView(Context ctx, int mode) {
        super(ctx);
        this.mode = mode;
        setClickable(false);
        setFocusable(false);
    }

    public void setAccent(int color) {
        accent = color;
        invalidate();
    }

    public void setPlaying(boolean playing) {
        this.playing = playing;
        invalidate();
        kick();
    }

    private void kick() {
        if (!loopRunning && isAttachedToWindow() && getVisibility() == VISIBLE) schedule();
    }

    private void schedule() {
        loopRunning = true;
        postDelayed(frame, powerSave() ? 160 : 50);
    }

    private boolean powerSave() {
        try {
            PowerManager pm = (PowerManager) getContext().getSystemService(Context.POWER_SERVICE);
            return pm != null && pm.isPowerSaveMode();
        } catch (Exception e) {
            return false;
        }
    }

    private boolean shouldAnimate() {
        if (globalPaused || !isAttachedToWindow()) return false;
        if (getVisibility() != VISIBLE || getWindowVisibility() != VISIBLE) return false;
        android.graphics.Rect rect = new android.graphics.Rect();
        if (!getGlobalVisibleRect(rect) || rect.isEmpty()) return false;
        return mode != EQ || playing;
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        kick();
    }

    @Override
    protected void onDetachedFromWindow() {
        removeCallbacks(frame);
        loopRunning = false;
        super.onDetachedFromWindow();
    }

    @Override
    protected void onVisibilityChanged(View changedView, int visibility) {
        super.onVisibilityChanged(changedView, visibility);
        if (visibility == VISIBLE) kick();
    }

    @Override
    public void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        if (visibility == VISIBLE) kick();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) return;
        double t = SystemClock.uptimeMillis() / 1000.0;
        if (powerSave()) t = Math.floor(t * 4) / 4.0;
        if (mode == EQ) drawEq(canvas, w, h, t);
        else if (mode == RING) drawRing(canvas, w, h, t);
        else if (mode == SHIMMER) drawShimmer(canvas, w, h, t);
        if (shouldAnimate()) kick();
    }

    private void drawEq(Canvas canvas, float w, float h, double t) {
        int bars = 3;
        float bw = w / (bars * 2f - 1f);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(accent);
        for (int i = 0; i < bars; i++) {
            float level = playing
                    ? 0.35f + 0.65f * (float) Math.abs(Math.sin(t * (4.0 + i * 1.1) + i * 1.9))
                    : 0.25f;
            float bh = h * level;
            float x = i * bw * 2f;
            canvas.drawRoundRect(x, h - bh, x + bw, h, bw / 2f, bw / 2f, paint);
        }
    }

    /** Sapuan terang sangat halus di skeleton, hanya saat memuat. */
    private void drawShimmer(Canvas canvas, float w, float h, double t) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFF1C1C1C);
        canvas.drawRoundRect(0, 0, w, h, 16f, 16f, paint);
        float phase = (float) ((t * 0.55) % 1.6) - 0.3f;
        float cx = phase * w;
        android.graphics.LinearGradient grad = new android.graphics.LinearGradient(
                cx - w * 0.35f, 0, cx + w * 0.35f, 0,
                new int[]{0x001C1C1C, 0xFF2B2B2B, 0x001C1C1C},
                null, android.graphics.Shader.TileMode.CLAMP);
        paint.setShader(grad);
        canvas.drawRoundRect(0, 0, w, h, 16f, 16f, paint);
        paint.setShader(null);
    }

    private void drawRing(Canvas canvas, float w, float h, double t) {
        float cx = w / 2f;
        float cy = h / 2f;
        float r = Math.min(w, h) / 2f - 2f;
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(Math.max(2f, r * 0.18f));
        paint.setColor(0xFF2E2E2E);
        canvas.drawCircle(cx, cy, r, paint);
        paint.setColor(accent);
        float start = (float) (t * 240 % 360);
        canvas.drawArc(cx - r, cy - r, cx + r, cy + r, start, 100f, false, paint);
    }
}
