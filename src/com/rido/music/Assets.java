package com.rido.music;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Typeface;

import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * Aset bawaan Rido Music: font display (Noto Sans Display, lisensi OFL)
 * lima ketebalan, plus artwork original hitam/amber di assets/art/
 * (kartu suasana, ilustrasi kosong, banner akun, sampul playlist).
 */
public final class Assets {
    private static Typeface displayRegular;
    private static Typeface displayMedium;
    private static Typeface displaySemiBold;
    private static Typeface displayBold;
    private static Typeface displayExtraBold;

    private static final Map<String, Bitmap> bitmapCache = new HashMap<>();

    private Assets() {
    }

    private static Typeface loadFont(Context ctx, String file, Typeface fallback) {
        try {
            return Typeface.createFromAsset(ctx.getAssets(), "fonts/" + file);
        } catch (Exception e) {
            return fallback;
        }
    }

    public static Typeface regular(Context ctx) {
        if (displayRegular == null) {
            displayRegular = loadFont(ctx, "display_regular.ttf", Typeface.DEFAULT);
        }
        return displayRegular;
    }

    public static Typeface medium(Context ctx) {
        if (displayMedium == null) {
            displayMedium = loadFont(ctx, "display_medium.ttf", Typeface.DEFAULT);
        }
        return displayMedium;
    }

    public static Typeface semibold(Context ctx) {
        if (displaySemiBold == null) {
            displaySemiBold = loadFont(ctx, "display_semibold.ttf", Typeface.DEFAULT_BOLD);
        }
        return displaySemiBold;
    }

    public static Typeface bold(Context ctx) {
        if (displayBold == null) {
            displayBold = loadFont(ctx, "display_bold.ttf", Typeface.DEFAULT_BOLD);
        }
        return displayBold;
    }

    public static Typeface extrabold(Context ctx) {
        if (displayExtraBold == null) {
            displayExtraBold = loadFont(ctx, "display_extrabold.ttf", Typeface.DEFAULT_BOLD);
        }
        return displayExtraBold;
    }

    /**
     * Muat artwork dari assets/art/&lt;namaFile&gt;, contoh "mood_santai.jpg".
     * Hasilnya di-cache; bitmap milik cache, jangan di-recycle pemanggil.
     * Mengembalikan null kalau file tidak ada atau gagal dibaca.
     */
    public static Bitmap bitmap(Context ctx, String namaFile) {
        synchronized (bitmapCache) {
            Bitmap cached = bitmapCache.get(namaFile);
            if (cached != null && !cached.isRecycled()) {
                return cached;
            }
        }
        Bitmap bmp = null;
        InputStream in = null;
        try {
            in = ctx.getAssets().open("art/" + namaFile);
            bmp = BitmapFactory.decodeStream(in);
        } catch (Exception e) {
            bmp = null;
        } finally {
            if (in != null) {
                try {
                    in.close();
                } catch (Exception ignored) {
                }
            }
        }
        if (bmp != null) {
            synchronized (bitmapCache) {
                bitmapCache.put(namaFile, bmp);
            }
        }
        return bmp;
    }
}
