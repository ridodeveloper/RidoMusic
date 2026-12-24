package com.rido.music;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.LruCache;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.PriorityBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Semua jaringan lewat backend Rido yang sudah hidup (RidoTools).
 * Pencarian: GET /api/music?q=...
 * Audio:     GET /api/ytstream/hls?id=...  (playlist HLS, jalur utama v7.0)
 *            GET /api/ytstream?id=...      (file utuh, cadangan)
 *
 * v7.0 STREAMING HLS LANGSUNG: ketuk lagu, ExoPlayer memutar playlist
 * HLS dari server, segmen pertama datang dalam hitungan detik, tidak
 * menunggu file utuh disusun di server (itu yang bikin user menunggu
 * 25-35 detik di v6.0). Jalur file utuh + pemanasan parts/chunk hanya
 * cadangan kalau HLS gagal total. Tidak ada file lagu disimpan di HP.
 */
public class Api {
    public static final String BASE = "https://toolsrido.ridodomain.web.id";
    public static final String USER_AGENT =
            "RidoMusic/13.0 (Android; https://toolsrido.ridodomain.web.id)";

    public static final ExecutorService IO = Executors.newFixedThreadPool(4);

    // Cover punya pool sendiri. Di v10 cover player ikut antre di pool
    // IO yang sama dengan pencarian dan ratusan cover rak Beranda
    // (12 rak x 12 kartu 360px dimuat sekaligus), jadi kotak cover
    // player kosong lama di HP user. Antrean berprioritas: cover
    // player/mini/notifikasi melompat ke depan, cover rak di belakang.
    private static final AtomicLong COVER_SEQ = new AtomicLong();
    private static final ThreadPoolExecutor COVER_IO = new ThreadPoolExecutor(
            6, 6, 30, TimeUnit.SECONDS, new PriorityBlockingQueue<>(),
            r -> {
                Thread t = new Thread(r, "rido-cover");
                t.setDaemon(true);
                return t;
            });
    private static final Map<String, List<CoverCallback>> COVER_IN_FLIGHT =
            new HashMap<>();

    private static class CoverTask implements Runnable, Comparable<CoverTask> {
        final int priority; // kecil = duluan
        final long seq = COVER_SEQ.incrementAndGet();
        final Runnable body;

        CoverTask(int priority, Runnable body) {
            this.priority = priority;
            this.body = body;
        }

        @Override
        public void run() {
            body.run();
        }

        @Override
        public int compareTo(CoverTask other) {
            int byPriority = Integer.compare(priority, other.priority);
            return byPriority != 0 ? byPriority : Long.compare(seq, other.seq);
        }
    }

    private static final LruCache<String, Bitmap> COVERS = new LruCache<String, Bitmap>(24 * 1024) {
        @Override
        protected int sizeOf(String key, Bitmap value) {
            return value.getByteCount() / 1024;
        }
    };

    private Api() {
    }

    // ================= pencarian =================

    public interface SearchCallback {
        void onResult(List<Track> items);

        void onError(String message);
    }

    public static void search(String query, SearchCallback cb) {
        IO.execute(() -> {
            String lastError = "Gagal mencari lagu.";
            for (int attempt = 1; attempt <= 3; attempt++) {
                try {
                    String url = BASE + "/api/music?q=" + URLEncoder.encode(query, "UTF-8");
                    HttpURLConnection c = open(url, 15000);
                    int code = c.getResponseCode();
                    String body = readAll(code >= 200 && code < 300 ? c.getInputStream() : c.getErrorStream());
                    if (code < 200 || code >= 300) {
                        String msg = new JSONObject(body.isEmpty() ? "{}" : body).optString("error");
                        lastError = msg.isEmpty() ? "Server balas HTTP " + code + "." : msg;
                        if (code >= 400 && code < 500 && code != 429) break;
                    } else {
                        JSONArray arr = new JSONObject(body).optJSONArray("items");
                        List<Track> out = new ArrayList<>();
                        if (arr != null) {
                            for (int i = 0; i < arr.length(); i++) {
                                Track t = Track.fromJson(arr.getJSONObject(i));
                                if (!t.id.isEmpty()) out.add(t);
                            }
                        }
                        cb.onResult(out);
                        return;
                    }
                } catch (Exception e) {
                    lastError = friendly(e);
                }
                sleep(500L * attempt);
            }
            cb.onError(lastError);
        });
    }

    // ================= cover =================

    public interface CoverCallback {
        void onCover(Bitmap bmp);
    }

    public static Bitmap cachedCover(String url) {
        return url == null ? null : COVERS.get(url);
    }

    /** Cover biasa (rak, daftar, antrean): antre di belakang. */
    public static void loadCover(String url, CoverCallback cb) {
        loadCoverQueued(url, 10, cb);
    }

    /** Cover yang sedang dilihat user (player, mini, notifikasi). */
    public static void loadCoverPriority(String url, CoverCallback cb) {
        loadCoverQueued(url, 0, cb);
    }

    private static void loadCoverQueued(String url, int priority, CoverCallback cb) {
        if (url == null || url.isEmpty()) {
            cb.onCover(null);
            return;
        }
        Bitmap hit = COVERS.get(url);
        if (hit != null) {
            cb.onCover(hit);
            return;
        }
        // Satu URL cukup diunduh sekali; peminta lain menunggu hasil
        // yang sama, bukan mengunduh ulang dan memadati antrean.
        synchronized (COVER_IN_FLIGHT) {
            List<CoverCallback> waiting = COVER_IN_FLIGHT.get(url);
            if (waiting != null) {
                waiting.add(cb);
                return;
            }
            List<CoverCallback> list = new ArrayList<>();
            list.add(cb);
            COVER_IN_FLIGHT.put(url, list);
        }
        COVER_IO.execute(new CoverTask(priority, () -> {
            Bitmap bmp = fetchBitmap(url);
            if (bmp == null) bmp = fetchBitmap(url);
            if (bmp != null) COVERS.put(url, bmp);
            List<CoverCallback> waiting;
            synchronized (COVER_IN_FLIGHT) {
                waiting = COVER_IN_FLIGHT.remove(url);
            }
            if (waiting != null) {
                for (CoverCallback c : waiting) c.onCover(bmp);
            }
        }));
    }

    public static Bitmap fetchBitmap(String url) {
        try {
            HttpURLConnection c = open(url, 8000);
            if (c.getResponseCode() != 200) return null;
            try (InputStream in = c.getInputStream()) {
                return BitmapFactory.decodeStream(in);
            }
        } catch (Exception e) {
            return null;
        }
    }

    // ================= streaming =================

    /**
     * URL stream lagu. Percobaan ulang pakai cache-buster &t= persis
     * pola plugin user, biar tidak kena jawaban gagal yang kecache.
     */
    public static String streamUrl(Track track, int attempt) {
        try {
            String url = BASE + "/api/ytstream?id=" + URLEncoder.encode(track.id, "UTF-8");
            if (attempt > 0) url += "&t=" + System.currentTimeMillis();
            return url;
        } catch (Exception e) {
            return BASE + "/api/ytstream?id=" + track.id;
        }
    }

    /**
     * URL playlist HLS lagu. fresh=true meminta playlist baru ke server
     * (URL segmen lama mungkin kedaluwarsa), dipakai saat retry.
     */
    public static String hlsUrl(Track track, boolean fresh) {
        try {
            String url = BASE + "/api/ytstream/hls?id=" + URLEncoder.encode(track.id, "UTF-8");
            if (fresh) url += "&fresh=1&t=" + System.currentTimeMillis();
            return url;
        } catch (Exception e) {
            return BASE + "/api/ytstream/hls?id=" + track.id;
        }
    }

    /**
     * URL playlist untuk percobaan HLS ke-n (0 = pertama).
     * v8, dari loop diagnosis: playlist fresh adalah lotere
     * ytPlayer di Worker (terukur 422 1-4 dari 6, tiap gagal
     * ~1,5-3 detik), sedangkan playlist non-fresh dilayani dari
     * cache Worker/edge dan segmennya punya fallback sendiri.
     * Jadi retry awal TIDAK meminta fresh; fresh hanya percobaan
     * akhir kalau URL segmen lama memang kedaluwarsa.
     */
    public static String hlsUrlAttempt(Track track, int attempt) {
        try {
            String url = BASE + "/api/ytstream/hls?id=" + URLEncoder.encode(track.id, "UTF-8");
            if (attempt >= 4) {
                url += "&fresh=1&t=" + System.currentTimeMillis();
            } else if (attempt > 0) {
                url += "&t=" + System.currentTimeMillis();
            }
            return url;
        } catch (Exception e) {
            return BASE + "/api/ytstream/hls?id=" + track.id;
        }
    }

    public interface ProbeCallback {
        void onResult(boolean cached);
    }

    /**
     * Cek cepat apakah file utuh lagu sudah kecache di server
     * (206 = ada, 404 = belum). Dipakai saat HLS gagal pertama:
     * lagu kecache langsung pindah ke jalur file yang satu
     * permintaan, bukan mengulang lotere playlist.
     */
    public static void probeCached(Track track, ProbeCallback cb) {
        IO.execute(() -> {
            boolean cached = false;
            try {
                String url = BASE + "/api/ytstream?id="
                        + URLEncoder.encode(track.id, "UTF-8") + "&cacheonly=1";
                HttpURLConnection c = open(url, 5000);
                c.setRequestProperty("Range", "bytes=0-0");
                int code = c.getResponseCode();
                cached = code == 200 || code == 206;
                c.disconnect();
            } catch (Exception ignored) {
            }
            cb.onResult(cached);
        });
    }

    public interface WarmCallback {
        /** Teks status buat player/mini player, mis. "Menyiapkan lagu… 45%". */
        void onStatus(String status);

        /** percent -1 kalau belum diketahui. */
        void onProgress(int percent);

        /** true kalau pemanasan ini sudah tidak dibutuhkan (user ganti lagu). */
        boolean isCancelled();
    }

    /**
     * Panaskan cache lagu di server persis jalur web HTML Music:
     * /api/ytstream/parts dapat jumlah potongan, lalu
     * /api/ytstream/chunk per 20 potongan (3 paralel, retry seperti web).
     * Dipanggil dari thread latar. true kalau semua potongan beres.
     */
    public static boolean warmCache(Track track, WarmCallback cb, long deadline) {
        cb.onStatus("Menyiapkan lagu di server…");
        cb.onProgress(-1);
        int count = -1;
        for (int attempt = 1; attempt <= 15; attempt++) {
            if (cb.isCancelled() || System.currentTimeMillis() > deadline) return false;
            try {
                String url = BASE + "/api/ytstream/parts?id="
                        + URLEncoder.encode(track.id, "UTF-8");
                HttpURLConnection c = open(url, 30000);
                int code = c.getResponseCode();
                String body = readAll(code >= 200 && code < 300
                        ? c.getInputStream() : c.getErrorStream());
                if (code >= 200 && code < 300) {
                    count = new JSONObject(body).optInt("count", -1);
                    if (count > 0) break;
                }
            } catch (Exception ignored) {
            }
            sleep(Math.min(700L * attempt, 5000));
        }
        if (count <= 0) return false;

        List<Integer> starts = new ArrayList<>();
        for (int x = 0; x < count; x += 20) starts.add(x);
        final int totalChunks = starts.size();
        final int totalParts = count;
        final AtomicLong doneChunks = new AtomicLong(0);
        final AtomicBoolean allOk = new AtomicBoolean(true);
        ExecutorService pool = Executors.newFixedThreadPool(3);
        CountDownLatch latch = new CountDownLatch(totalChunks);
        for (int from : starts) {
            final int f = from;
            final int to = Math.min(from + 20, totalParts);
            pool.execute(() -> {
                try {
                    boolean ok = false;
                    for (int attempt = 1; attempt <= 8; attempt++) {
                        if (cb.isCancelled() || System.currentTimeMillis() > deadline) break;
                        try {
                            String url = BASE + "/api/ytstream/chunk?id="
                                    + URLEncoder.encode(track.id, "UTF-8")
                                    + "&from=" + f + "&to=" + to;
                            HttpURLConnection c = open(url, 60000);
                            int code = c.getResponseCode();
                            readAll(code >= 200 && code < 300
                                    ? c.getInputStream() : c.getErrorStream());
                            if (code >= 200 && code < 300) {
                                ok = true;
                                break;
                            }
                        } catch (Exception ignored) {
                        }
                        sleep(Math.min(800L * attempt, 5000));
                    }
                    if (!ok) allOk.set(false);
                    long done = doneChunks.incrementAndGet();
                    int pct = (int) (done * 100 / totalChunks);
                    cb.onStatus("Menyiapkan lagu… " + pct + "%");
                    cb.onProgress(pct);
                } finally {
                    latch.countDown();
                }
            });
        }
        pool.shutdown();
        try {
            while (!latch.await(2, java.util.concurrent.TimeUnit.SECONDS)) {
                if (cb.isCancelled() || System.currentTimeMillis() > deadline) {
                    pool.shutdownNow();
                    return false;
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            pool.shutdownNow();
            return false;
        }
        return allOk.get();
    }

    /**
     * Siapkan lagu berikutnya selagi lagu sekarang streaming: minta
     * playlist HLS-nya sekali supaya cache playlist di server hangat
     * dan lagu berikutnya bunyi tanpa jeda. Tidak mengunduh lagu.
     */
    public static void warmNextQuietly(Track track) {
        if (track == null) return;
        IO.execute(() -> {
            try {
                HttpURLConnection c = open(hlsUrl(track, false), 20000);
                int code = c.getResponseCode();
                readAll(code >= 200 && code < 300 ? c.getInputStream() : c.getErrorStream());
            } catch (Exception ignored) {
            }
        });
    }

    // ================= util =================

    static HttpURLConnection open(String url, int timeoutMs) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(timeoutMs);
        c.setReadTimeout(timeoutMs);
        c.setInstanceFollowRedirects(true);
        c.setRequestProperty("User-Agent", USER_AGENT);
        return c;
    }

    static String readAll(InputStream in) {
        if (in == null) return "";
        StringBuilder sb = new StringBuilder();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = r.readLine()) != null) sb.append(line);
        } catch (Exception ignored) {
        }
        return sb.toString();
    }

    private static String friendly(Exception e) {
        String m = e.getMessage();
        if (e instanceof java.net.SocketTimeoutException) return "Server kelamaan balas, coba lagi.";
        if (e instanceof java.net.UnknownHostException) return "Tidak ada koneksi internet.";
        return m == null || m.isEmpty() ? "Koneksi bermasalah, coba lagi." : m;
    }

    static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
        }
    }
}
