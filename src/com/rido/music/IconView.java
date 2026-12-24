package com.rido.music;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

/**
 * Ikon UI original satu gaya. Semua digambar di grid 24 yang sama,
 * ketebalan garis tetap 1,9dp di semua ukuran view, ujung membulat.
 * Glyph sengaja lebih kecil dari area sentuh (48dp) supaya terlihat
 * rapi seperti aplikasi musik beneran, bukan besar kasar.
 */
public class IconView extends View {
    public static final int PLAY = 0;
    public static final int PAUSE = 1;
    public static final int NEXT = 2;
    public static final int PREV = 3;
    public static final int SHUFFLE = 4;
    public static final int REPEAT = 5;
    public static final int HEART = 6;
    public static final int HEART_FULL = 7;
    public static final int CHEVRON_DOWN = 8;
    public static final int SEARCH = 9;
    public static final int HOME = 10;
    public static final int LIBRARY = 11;
    public static final int DOTS = 12;
    public static final int DOWNLOAD = 13;
    public static final int CHECK = 14;
    public static final int SHARE = 15;
    public static final int QUEUE = 16;
    public static final int MUSIC = 17;
    public static final int TRENDING = 18;
    public static final int CLOCK = 19;
    public static final int CLOSE = 20;
    public static final int CHEVRON_UP = 21;
    public static final int MOON = 22;
    public static final int GAUGE = 23;
    public static final int LOGO = 24;
    public static final int COMPASS = 25;
    public static final int PLUS = 26;
    public static final int RADIO = 27;
    public static final int THUMB_DOWN = 28;
    public static final int GEAR = 29;
    public static final int PERSON = 30;
    public static final int DISC = 31;
    public static final int TRASH = 32;
    public static final int PENCIL = 33;
    public static final int CHART = 34;
    public static final int CHEVRON_LEFT = 35;
    public static final int BOOKMARK = 36;
    public static final int SORT = 37;
    public static final int MIC = 38;
    public static final int SAMPLE = 39;
    public static final int ARROW_UP = 40;
    public static final int ARROW_DOWN = 41;

    private static final float STROKE_DP = 1.9f;

    private int type;
    private int color = 0xFFFFFFFF;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public IconView(Context ctx, int type) {
        super(ctx);
        this.type = type;
        setClickable(true);
        setFocusable(true);
    }

    public void setType(int type) {
        this.type = type;
        invalidate();
    }

    public int getType() {
        return type;
    }

    public void setColor(int color) {
        this.color = color;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        float density = getResources().getDisplayMetrics().density;
        float viewDp = Math.min(w, h) / density;
        // Glyph 18-30dp walau area sentuhnya 44-68dp.
        float glyphDp = Math.max(18f, Math.min(30f, viewDp * 0.55f));
        float u = glyphDp * density / 24f; // satu satuan grid 24
        float cx = w / 2f;
        float cy = h / 2f;
        // x/y dalam satuan grid, titik asal di tengah glyph.
        java.util.function.Function<Float, Float> X = v -> cx + v * u;
        java.util.function.Function<Float, Float> Y = v -> cy + v * u;

        paint.setColor(color);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(STROKE_DP * density);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);

        switch (type) {
            case PLAY: {
                paint.setStyle(Paint.Style.FILL);
                Path p = new Path();
                p.moveTo(X.apply(-4.5f), Y.apply(-7f));
                p.lineTo(X.apply(7f), Y.apply(0f));
                p.lineTo(X.apply(-4.5f), Y.apply(7f));
                p.close();
                canvas.drawPath(p, paint);
                break;
            }
            case PAUSE: {
                paint.setStyle(Paint.Style.FILL);
                float bw = 3.4f * u;
                float r = bw / 2f;
                canvas.drawRoundRect(X.apply(-5.6f), Y.apply(-7f),
                        X.apply(-5.6f) + bw, Y.apply(7f), r, r, paint);
                canvas.drawRoundRect(X.apply(5.6f) - bw, Y.apply(-7f),
                        X.apply(5.6f), Y.apply(7f), r, r, paint);
                break;
            }
            case NEXT:
            case PREV: {
                float dir = type == NEXT ? 1f : -1f;
                paint.setStyle(Paint.Style.FILL);
                Path p = new Path();
                p.moveTo(X.apply(dir * -6.5f), Y.apply(-6.5f));
                p.lineTo(X.apply(dir * 3.5f), Y.apply(0f));
                p.lineTo(X.apply(dir * -6.5f), Y.apply(6.5f));
                p.close();
                canvas.drawPath(p, paint);
                float barX = X.apply(dir * 6.2f);
                float bw = 2.8f * u;
                canvas.drawRoundRect(barX - bw / 2f, Y.apply(-6.5f),
                        barX + bw / 2f, Y.apply(6.5f), bw / 2f, bw / 2f, paint);
                break;
            }
            case SHUFFLE: {
                Path a = new Path();
                a.moveTo(X.apply(-9f), Y.apply(-5.5f));
                a.cubicTo(X.apply(-3f), Y.apply(-5.5f), X.apply(1f), Y.apply(5.5f),
                        X.apply(6f), Y.apply(5.5f));
                canvas.drawPath(a, paint);
                Path b = new Path();
                b.moveTo(X.apply(-9f), Y.apply(5.5f));
                b.cubicTo(X.apply(-3f), Y.apply(5.5f), X.apply(1f), Y.apply(-5.5f),
                        X.apply(6f), Y.apply(-5.5f));
                canvas.drawPath(b, paint);
                arrowHead(canvas, X.apply(9.5f), Y.apply(-5.5f), 4.2f * u, true);
                arrowHead(canvas, X.apply(9.5f), Y.apply(5.5f), 4.2f * u, true);
                break;
            }
            case REPEAT: {
                Path a = new Path();
                a.moveTo(X.apply(-7f), Y.apply(2f));
                a.lineTo(X.apply(-7f), Y.apply(-4f));
                a.quadTo(X.apply(-7f), Y.apply(-7f), X.apply(-4f), Y.apply(-7f));
                a.lineTo(X.apply(4.5f), Y.apply(-7f));
                canvas.drawPath(a, paint);
                Path b = new Path();
                b.moveTo(X.apply(7f), Y.apply(-2f));
                b.lineTo(X.apply(7f), Y.apply(4f));
                b.quadTo(X.apply(7f), Y.apply(7f), X.apply(4f), Y.apply(7f));
                b.lineTo(X.apply(-4.5f), Y.apply(7f));
                canvas.drawPath(b, paint);
                arrowHead(canvas, X.apply(8.5f), Y.apply(-7f), 4.2f * u, true);
                arrowHead(canvas, X.apply(-8.5f), Y.apply(7f), 4.2f * u, false);
                break;
            }
            case HEART:
            case HEART_FULL: {
                Path p = heartPath(cx, cy, u);
                if (type == HEART_FULL) {
                    paint.setStyle(Paint.Style.FILL);
                }
                canvas.drawPath(p, paint);
                break;
            }
            case CHEVRON_DOWN: {
                Path p = new Path();
                p.moveTo(X.apply(-6.5f), Y.apply(-2.8f));
                p.lineTo(X.apply(0f), Y.apply(3.8f));
                p.lineTo(X.apply(6.5f), Y.apply(-2.8f));
                canvas.drawPath(p, paint);
                break;
            }
            case CHEVRON_UP: {
                Path p = new Path();
                p.moveTo(X.apply(-6.5f), Y.apply(2.8f));
                p.lineTo(X.apply(0f), Y.apply(-3.8f));
                p.lineTo(X.apply(6.5f), Y.apply(2.8f));
                canvas.drawPath(p, paint);
                break;
            }
            case SEARCH: {
                canvas.drawCircle(X.apply(-1.8f), Y.apply(-1.8f), 6.2f * u, paint);
                canvas.drawLine(X.apply(2.8f), Y.apply(2.8f),
                        X.apply(8f), Y.apply(8f), paint);
                break;
            }
            case HOME: {
                Path p = new Path();
                p.moveTo(X.apply(-8.5f), Y.apply(-0.5f));
                p.lineTo(X.apply(0f), Y.apply(-8.5f));
                p.lineTo(X.apply(8.5f), Y.apply(-0.5f));
                canvas.drawPath(p, paint);
                Path body = new Path();
                body.moveTo(X.apply(-6f), Y.apply(-2.5f));
                body.lineTo(X.apply(-6f), Y.apply(8f));
                body.lineTo(X.apply(6f), Y.apply(8f));
                body.lineTo(X.apply(6f), Y.apply(-2.5f));
                canvas.drawPath(body, paint);
                break;
            }
            case LIBRARY: {
                canvas.drawRoundRect(X.apply(-4.5f), Y.apply(-8.5f),
                        X.apply(8.5f), Y.apply(4.5f), 2.2f * u, 2.2f * u, paint);
                Path back = new Path();
                back.moveTo(X.apply(-8.5f), Y.apply(-3.5f));
                back.lineTo(X.apply(-8.5f), Y.apply(6f));
                back.quadTo(X.apply(-8.5f), Y.apply(8.5f),
                        X.apply(-6f), Y.apply(8.5f));
                back.lineTo(X.apply(3.5f), Y.apply(8.5f));
                canvas.drawPath(back, paint);
                paint.setStyle(Paint.Style.FILL);
                Path play = new Path();
                play.moveTo(X.apply(0.2f), Y.apply(-5f));
                play.lineTo(X.apply(5f), Y.apply(-2f));
                play.lineTo(X.apply(0.2f), Y.apply(1f));
                play.close();
                canvas.drawPath(play, paint);
                break;
            }
            case DOTS: {
                paint.setStyle(Paint.Style.FILL);
                float r = 1.7f * u;
                canvas.drawCircle(cx, Y.apply(-6.5f), r, paint);
                canvas.drawCircle(cx, cy, r, paint);
                canvas.drawCircle(cx, Y.apply(6.5f), r, paint);
                break;
            }
            case DOWNLOAD: {
                canvas.drawLine(cx, Y.apply(-8.5f), cx, Y.apply(3f), paint);
                Path head = new Path();
                head.moveTo(X.apply(-4.8f), Y.apply(-1.5f));
                head.lineTo(cx, Y.apply(3.8f));
                head.lineTo(X.apply(4.8f), Y.apply(-1.5f));
                canvas.drawPath(head, paint);
                Path tray = new Path();
                tray.moveTo(X.apply(-7.5f), Y.apply(5f));
                tray.lineTo(X.apply(-7.5f), Y.apply(8f));
                tray.lineTo(X.apply(7.5f), Y.apply(8f));
                tray.lineTo(X.apply(7.5f), Y.apply(5f));
                canvas.drawPath(tray, paint);
                break;
            }
            case CHECK: {
                Path p = new Path();
                p.moveTo(X.apply(-7.5f), Y.apply(0.5f));
                p.lineTo(X.apply(-2.2f), Y.apply(5.8f));
                p.lineTo(X.apply(8f), Y.apply(-6f));
                canvas.drawPath(p, paint);
                break;
            }
            case SHARE: {
                canvas.drawLine(X.apply(-4f), Y.apply(1f),
                        X.apply(4.2f), Y.apply(-4.8f), paint);
                canvas.drawLine(X.apply(-4f), Y.apply(3f),
                        X.apply(4.2f), Y.apply(6.8f), paint);
                paint.setStyle(Paint.Style.FILL);
                float r = 2.7f * u;
                canvas.drawCircle(X.apply(6f), Y.apply(-6f), r, paint);
                canvas.drawCircle(X.apply(-6f), Y.apply(2f), r, paint);
                canvas.drawCircle(X.apply(6f), Y.apply(8f), r, paint);
                break;
            }
            case QUEUE: {
                canvas.drawLine(X.apply(-8.5f), Y.apply(-6.5f),
                        X.apply(8.5f), Y.apply(-6.5f), paint);
                canvas.drawLine(X.apply(-8.5f), Y.apply(-0.8f),
                        X.apply(2.5f), Y.apply(-0.8f), paint);
                canvas.drawLine(X.apply(-8.5f), Y.apply(4.8f),
                        X.apply(2.5f), Y.apply(4.8f), paint);
                paint.setStyle(Paint.Style.FILL);
                Path play = new Path();
                play.moveTo(X.apply(4.5f), Y.apply(0.8f));
                play.lineTo(X.apply(9f), Y.apply(4.8f));
                play.lineTo(X.apply(4.5f), Y.apply(8.8f));
                play.close();
                canvas.drawPath(play, paint);
                break;
            }
            case MUSIC: {
                canvas.drawLine(X.apply(5f), Y.apply(-8.5f),
                        X.apply(5f), Y.apply(4.8f), paint);
                Path beam = new Path();
                beam.moveTo(X.apply(5f), Y.apply(-8.5f));
                beam.lineTo(X.apply(-4f), Y.apply(-6.2f));
                beam.lineTo(X.apply(-4f), Y.apply(7f));
                canvas.drawPath(beam, paint);
                paint.setStyle(Paint.Style.FILL);
                canvas.drawOval(X.apply(-8.6f), Y.apply(4f),
                        X.apply(-2.6f), Y.apply(8.6f), paint);
                canvas.drawOval(X.apply(0.4f), Y.apply(1.8f),
                        X.apply(6.4f), Y.apply(6.4f), paint);
                break;
            }
            case TRENDING: {
                Path p = new Path();
                p.moveTo(X.apply(-8.5f), Y.apply(6f));
                p.lineTo(X.apply(-1.8f), Y.apply(-1f));
                p.lineTo(X.apply(2.2f), Y.apply(2.5f));
                p.lineTo(X.apply(7.5f), Y.apply(-4.8f));
                canvas.drawPath(p, paint);
                Path head = new Path();
                head.moveTo(X.apply(2.8f), Y.apply(-5.2f));
                head.lineTo(X.apply(8f), Y.apply(-5.4f));
                head.lineTo(X.apply(7.8f), Y.apply(0f));
                canvas.drawPath(head, paint);
                break;
            }
            case CLOCK: {
                canvas.drawCircle(cx, cy, 8.2f * u, paint);
                canvas.drawLine(cx, cy, cx, Y.apply(-4.8f), paint);
                canvas.drawLine(cx, cy, X.apply(4f), Y.apply(1.8f), paint);
                break;
            }
            case CLOSE: {
                canvas.drawLine(X.apply(-6f), Y.apply(-6f),
                        X.apply(6f), Y.apply(6f), paint);
                canvas.drawLine(X.apply(6f), Y.apply(-6f),
                        X.apply(-6f), Y.apply(6f), paint);
                break;
            }
            case MOON: {
                paint.setStyle(Paint.Style.FILL);
                Path moon = new Path();
                moon.addCircle(cx, cy, 8.2f * u, Path.Direction.CW);
                Path cut = new Path();
                cut.addCircle(X.apply(3.8f), Y.apply(-3f), 7f * u, Path.Direction.CW);
                moon.op(cut, Path.Op.DIFFERENCE);
                canvas.drawPath(moon, paint);
                break;
            }
            case GAUGE: {
                canvas.drawArc(X.apply(-8.5f), Y.apply(-8.5f),
                        X.apply(8.5f), Y.apply(8.5f), 150f, 240f, false, paint);
                canvas.drawLine(cx, cy, X.apply(5.2f), Y.apply(-5.2f), paint);
                paint.setStyle(Paint.Style.FILL);
                canvas.drawCircle(cx, cy, 1.6f * u, paint);
                break;
            }
            case LOGO: {
                // Logo Rido Music: huruf R putih tebal, segitiga play
                // amber di rongga atasnya. Satu bentuk, terbaca kecil.
                paint.setStyle(Paint.Style.FILL);
                float lu = Math.min(w, h) / 108f * 1.12f;
                float ox = cx - 54f * lu;
                float oy = cy - 54f * lu;
                Path r = new Path();
                r.moveTo(ox + 34f * lu, oy + 78f * lu);
                r.lineTo(ox + 34f * lu, oy + 30f * lu);
                r.lineTo(ox + 58f * lu, oy + 30f * lu);
                r.cubicTo(ox + 70f * lu, oy + 30f * lu, ox + 77f * lu, oy + 37f * lu,
                        ox + 77f * lu, oy + 46f * lu);
                r.cubicTo(ox + 77f * lu, oy + 55f * lu, ox + 70f * lu, oy + 62f * lu,
                        ox + 60f * lu, oy + 63f * lu);
                r.lineTo(ox + 77f * lu, oy + 78f * lu);
                r.lineTo(ox + 62f * lu, oy + 78f * lu);
                r.lineTo(ox + 50f * lu, oy + 63f * lu);
                r.lineTo(ox + 46f * lu, oy + 63f * lu);
                r.lineTo(ox + 46f * lu, oy + 78f * lu);
                r.close();
                canvas.drawPath(r, paint);
                paint.setColor(0xFFE8B44A);
                Path play = new Path();
                play.moveTo(ox + 52f * lu, oy + 39f * lu);
                play.lineTo(ox + 52f * lu, oy + 54f * lu);
                play.lineTo(ox + 65f * lu, oy + 46.5f * lu);
                play.close();
                canvas.drawPath(play, paint);
                break;
            }

            case COMPASS: {
                canvas.drawCircle(cx, cy, 8.5f * u, paint);
                Path needle = new Path();
                needle.moveTo(X.apply(4.8f), Y.apply(-4.8f));
                needle.lineTo(X.apply(1.4f), Y.apply(1.4f));
                needle.lineTo(X.apply(-4.8f), Y.apply(4.8f));
                needle.lineTo(X.apply(-1.4f), Y.apply(-1.4f));
                needle.close();
                canvas.drawPath(needle, paint);
                break;
            }
            case PLUS: {
                canvas.drawLine(cx, Y.apply(-7.5f), cx, Y.apply(7.5f), paint);
                canvas.drawLine(X.apply(-7.5f), cy, X.apply(7.5f), cy, paint);
                break;
            }
            case RADIO: {
                paint.setStyle(Paint.Style.FILL);
                canvas.drawCircle(cx, cy, 2.2f * u, paint);
                paint.setStyle(Paint.Style.STROKE);
                canvas.drawArc(X.apply(-6f), Y.apply(-6f), X.apply(6f), Y.apply(6f),
                        -50f, 100f, false, paint);
                canvas.drawArc(X.apply(-6f), Y.apply(-6f), X.apply(6f), Y.apply(6f),
                        130f, 100f, false, paint);
                canvas.drawArc(X.apply(-9.5f), Y.apply(-9.5f), X.apply(9.5f), Y.apply(9.5f),
                        -50f, 100f, false, paint);
                canvas.drawArc(X.apply(-9.5f), Y.apply(-9.5f), X.apply(9.5f), Y.apply(9.5f),
                        130f, 100f, false, paint);
                break;
            }
            case THUMB_DOWN: {
                Path p = new Path();
                p.moveTo(X.apply(-2f), Y.apply(-8.5f));
                p.lineTo(X.apply(-2f), Y.apply(-1f));
                p.lineTo(X.apply(7.5f), Y.apply(-1f));
                p.lineTo(X.apply(5.2f), Y.apply(6.5f));
                p.quadTo(X.apply(5f), Y.apply(8.5f), X.apply(2.8f), Y.apply(8.5f));
                p.lineTo(X.apply(-2f), Y.apply(8.5f));
                canvas.drawPath(p, paint);
                canvas.drawRoundRect(X.apply(-8.5f), Y.apply(-8.5f),
                        X.apply(-4.5f), Y.apply(-1f), 1.4f * u, 1.4f * u, paint);
                break;
            }
            case GEAR: {
                canvas.drawCircle(cx, cy, 3.2f * u, paint);
                for (int i = 0; i < 8; i++) {
                    double a = Math.PI * i / 4.0;
                    canvas.drawLine(cx + (float) Math.cos(a) * 5.6f * u,
                            cy + (float) Math.sin(a) * 5.6f * u,
                            cx + (float) Math.cos(a) * 8.6f * u,
                            cy + (float) Math.sin(a) * 8.6f * u, paint);
                }
                break;
            }
            case PERSON: {
                canvas.drawCircle(cx, Y.apply(-3.8f), 4.2f * u, paint);
                Path p = new Path();
                p.moveTo(X.apply(-7.5f), Y.apply(8.5f));
                p.cubicTo(X.apply(-7.5f), Y.apply(3f), X.apply(-3.5f), Y.apply(1.2f),
                        cx, Y.apply(1.2f));
                p.cubicTo(X.apply(3.5f), Y.apply(1.2f), X.apply(7.5f), Y.apply(3f),
                        X.apply(7.5f), Y.apply(8.5f));
                canvas.drawPath(p, paint);
                break;
            }
            case DISC: {
                canvas.drawCircle(cx, cy, 8.5f * u, paint);
                canvas.drawCircle(cx, cy, 2.6f * u, paint);
                canvas.drawArc(X.apply(-5.8f), Y.apply(-5.8f), X.apply(5.8f), Y.apply(5.8f),
                        -120f, 70f, false, paint);
                break;
            }
            case TRASH: {
                canvas.drawLine(X.apply(-8f), Y.apply(-6f), X.apply(8f), Y.apply(-6f), paint);
                Path p = new Path();
                p.moveTo(X.apply(-5.8f), Y.apply(-6f));
                p.lineTo(X.apply(-4.6f), Y.apply(7f));
                p.quadTo(X.apply(-4.4f), Y.apply(8.5f), X.apply(-2.8f), Y.apply(8.5f));
                p.lineTo(X.apply(2.8f), Y.apply(8.5f));
                p.quadTo(X.apply(4.4f), Y.apply(8.5f), X.apply(4.6f), Y.apply(7f));
                p.lineTo(X.apply(5.8f), Y.apply(-6f));
                canvas.drawPath(p, paint);
                Path lid = new Path();
                lid.moveTo(X.apply(-2.8f), Y.apply(-6f));
                lid.lineTo(X.apply(-1.8f), Y.apply(-8.8f));
                lid.lineTo(X.apply(1.8f), Y.apply(-8.8f));
                lid.lineTo(X.apply(2.8f), Y.apply(-6f));
                canvas.drawPath(lid, paint);
                canvas.drawLine(X.apply(-1.8f), Y.apply(-2f), X.apply(-1.5f), Y.apply(5f), paint);
                canvas.drawLine(X.apply(1.8f), Y.apply(-2f), X.apply(1.5f), Y.apply(5f), paint);
                break;
            }
            case PENCIL: {
                Path p = new Path();
                p.moveTo(X.apply(-6.5f), Y.apply(6.5f));
                p.lineTo(X.apply(-5.2f), Y.apply(1.8f));
                p.lineTo(X.apply(4.2f), Y.apply(-7.6f));
                p.lineTo(X.apply(7.6f), Y.apply(-4.2f));
                p.lineTo(X.apply(-1.8f), Y.apply(5.2f));
                p.close();
                canvas.drawPath(p, paint);
                canvas.drawLine(X.apply(2.2f), Y.apply(-5.6f),
                        X.apply(5.6f), Y.apply(-2.2f), paint);
                break;
            }
            case CHART: {
                canvas.drawLine(X.apply(-8.5f), Y.apply(8.5f), X.apply(8.5f), Y.apply(8.5f), paint);
                canvas.drawLine(X.apply(-5.5f), Y.apply(8.5f), X.apply(-5.5f), Y.apply(2f), paint);
                canvas.drawLine(cx, Y.apply(8.5f), cx, Y.apply(-3.5f), paint);
                canvas.drawLine(X.apply(5.5f), Y.apply(8.5f), X.apply(5.5f), Y.apply(-7.5f), paint);
                break;
            }
            case CHEVRON_LEFT: {
                Path p = new Path();
                p.moveTo(X.apply(3f), Y.apply(-7f));
                p.lineTo(X.apply(-4f), cy);
                p.lineTo(X.apply(3f), Y.apply(7f));
                canvas.drawPath(p, paint);
                break;
            }
            case BOOKMARK: {
                Path p = new Path();
                p.moveTo(X.apply(-5.5f), Y.apply(-8.5f));
                p.lineTo(X.apply(5.5f), Y.apply(-8.5f));
                p.lineTo(X.apply(5.5f), Y.apply(8.5f));
                p.lineTo(cx, Y.apply(4f));
                p.lineTo(X.apply(-5.5f), Y.apply(8.5f));
                p.close();
                canvas.drawPath(p, paint);
                break;
            }
            case SORT: {
                canvas.drawLine(X.apply(-8f), Y.apply(-6f), X.apply(8f), Y.apply(-6f), paint);
                canvas.drawLine(X.apply(-5.5f), cy, X.apply(5.5f), cy, paint);
                canvas.drawLine(X.apply(-3f), Y.apply(6f), X.apply(3f), Y.apply(6f), paint);
                break;
            }
            case MIC: {
                canvas.drawRoundRect(X.apply(-3.4f), Y.apply(-8.5f),
                        X.apply(3.4f), Y.apply(1.5f), 3.4f * u, 3.4f * u, paint);
                Path arc = new Path();
                arc.moveTo(X.apply(-6.5f), Y.apply(-1f));
                arc.cubicTo(X.apply(-6.5f), Y.apply(4.5f), X.apply(-3f), Y.apply(6.5f),
                        cx, Y.apply(6.5f));
                arc.cubicTo(X.apply(3f), Y.apply(6.5f), X.apply(6.5f), Y.apply(4.5f),
                        X.apply(6.5f), Y.apply(-1f));
                canvas.drawPath(arc, paint);
                canvas.drawLine(cx, Y.apply(6.5f), cx, Y.apply(8.8f), paint);
                break;
            }
            case SAMPLE: {
                canvas.drawRoundRect(X.apply(-6f), Y.apply(-8.5f),
                        X.apply(8.5f), Y.apply(6f), 2.4f * u, 2.4f * u, paint);
                Path back = new Path();
                back.moveTo(X.apply(-8.5f), Y.apply(-4f));
                back.lineTo(X.apply(-8.5f), Y.apply(6f));
                back.quadTo(X.apply(-8.5f), Y.apply(8.5f), X.apply(-6f), Y.apply(8.5f));
                back.lineTo(X.apply(4f), Y.apply(8.5f));
                canvas.drawPath(back, paint);
                paint.setStyle(Paint.Style.FILL);
                Path play = new Path();
                play.moveTo(X.apply(-1f), Y.apply(-5.2f));
                play.lineTo(X.apply(4.6f), Y.apply(-1.2f));
                play.lineTo(X.apply(-1f), Y.apply(2.8f));
                play.close();
                canvas.drawPath(play, paint);
                break;
            }
            case ARROW_UP:
            case ARROW_DOWN: {
                float dir = type == ARROW_UP ? -1f : 1f;
                canvas.drawLine(cx, Y.apply(dir * 8f), cx, Y.apply(dir * -3f), paint);
                Path head = new Path();
                head.moveTo(X.apply(-5f), Y.apply(dir * 2.5f));
                head.lineTo(cx, Y.apply(dir * -3.5f));
                head.lineTo(X.apply(5f), Y.apply(dir * 2.5f));
                canvas.drawPath(head, paint);
                break;
            }
            default:
                break;
        }
    }

    private void arrowHead(Canvas canvas, float tipX, float tipY, float size,
                           boolean pointingRight) {
        float dir = pointingRight ? 1f : -1f;
        paint.setStyle(Paint.Style.FILL);
        Path p = new Path();
        p.moveTo(tipX, tipY);
        p.lineTo(tipX - dir * size, tipY - size * 0.62f);
        p.lineTo(tipX - dir * size, tipY + size * 0.62f);
        p.close();
        canvas.drawPath(p, paint);
        paint.setStyle(Paint.Style.STROKE);
    }

    private Path heartPath(float cx, float cy, float u) {
        Path p = new Path();
        p.moveTo(cx, cy + 8.2f * u);
        p.cubicTo(cx - 11.5f * u, cy + 0.4f * u, cx - 8.2f * u, cy - 9f * u,
                cx - 3.6f * u, cy - 9f * u);
        p.cubicTo(cx - 1.2f * u, cy - 9f * u, cx, cy - 7f * u, cx, cy - 5.2f * u);
        p.cubicTo(cx, cy - 7f * u, cx + 1.2f * u, cy - 9f * u,
                cx + 3.6f * u, cy - 9f * u);
        p.cubicTo(cx + 8.2f * u, cy - 9f * u, cx + 11.5f * u, cy + 0.4f * u,
                cx, cy + 8.2f * u);
        p.close();
        return p;
    }
}
