package com.rido.music;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Lirik dari LRCLib (https://lrclib.net), sumber yang sama dengan yang
 * dipakai APK contoh. Diambil otomatis begitu lagu mulai disiapkan,
 * dicache lokal per lagu biar putar ulang langsung tampil.
 */
public class Lyrics {
    private static final String API = "https://lrclib.net/api";
    private static final ExecutorService IO = Executors.newCachedThreadPool();
    private static final Map<String, List<Callback>> IN_FLIGHT = new HashMap<>();
    private static final Pattern SYNC_LINE =
            Pattern.compile("^\\[(\\d+):(\\d+(?:\\.\\d+)?)\\]\\s?(.*)$");

    public static class Line {
        public final long timeMs;
        public final String text;

        Line(long timeMs, String text) {
            this.timeMs = timeMs;
            this.text = text;
        }
    }

    public static class Result {
        public boolean found = false;
        public boolean instrumental = false;
        public String synced = "";
        public String plain = "";
        public List<Line> lines = new ArrayList<>();

        public boolean hasSynced() {
            return !lines.isEmpty();
        }
    }

    public interface Callback {
        void onResult(Result result);

        void onError(String message);
    }

    private Lyrics() {
    }

    /** Ambil lirik di latar tanpa peduli hasilnya (cache saja). */
    public static void prefetch(File cacheDir, Track track) {
        if (track == null) return;
        fetch(cacheDir, track, false, new Callback() {
            @Override
            public void onResult(Result result) {
            }

            @Override
            public void onError(String message) {
            }
        });
    }

    public static void fetch(File cacheDir, Track track, boolean force, Callback cb) {
        if (track == null) {
            cb.onError("Lagu tidak diketahui.");
            return;
        }
        File cacheFile = cacheFile(cacheDir, track);
        if (!force) {
            Result cached = readCache(cacheFile);
            if (cached != null) {
                cb.onResult(cached);
                return;
            }
        }
        synchronized (IN_FLIGHT) {
            List<Callback> waiting = IN_FLIGHT.get(track.id);
            if (waiting != null) {
                waiting.add(cb);
                return;
            }
            List<Callback> list = new ArrayList<>();
            list.add(cb);
            IN_FLIGHT.put(track.id, list);
        }
        IO.execute(() -> {
            Result result = null;
            String error = null;
            try {
                result = fetchNetwork(track);
                writeCache(cacheFile, result);
            } catch (Exception e) {
                error = "Lirik gagal diambil, cek koneksi lalu coba lagi.";
            }
            List<Callback> waiting;
            synchronized (IN_FLIGHT) {
                waiting = IN_FLIGHT.remove(track.id);
            }
            if (waiting == null) return;
            for (Callback c : waiting) {
                if (result != null) c.onResult(result);
                else c.onError(error);
            }
        });
    }

    // ================= jaringan LRCLib =================

    private static Result fetchNetwork(Track track) throws Exception {
        String title = cleanTitle(track.title);
        String artist = cleanArtist(track.artist);
        int duration = track.durationSec();

        // 1) Cocok persis: judul + artis + durasi.
        StringBuilder get = new StringBuilder(API + "/get?track_name=")
                .append(URLEncoder.encode(title, "UTF-8"))
                .append("&artist_name=").append(URLEncoder.encode(artist, "UTF-8"));
        if (duration > 0) get.append("&duration=").append(duration);
        JSONObject exact = getJsonObject(get.toString());
        Result r = fromJson(exact);
        if (r != null && (r.instrumental || r.found)) return r;

        // 2) Cari, pilih yang durasinya paling dekat dan punya lirik sinkron.
        String search = API + "/search?track_name=" + URLEncoder.encode(title, "UTF-8")
                + "&artist_name=" + URLEncoder.encode(artist, "UTF-8");
        JSONArray arr = getJsonArray(search);
        r = pickBest(arr, title, duration);
        if (r != null) return r;

        // 3) Cari bebas judul + artis (judul hasil scrape kadang berantakan).
        String free = API + "/search?q=" + URLEncoder.encode(title + " " + artist, "UTF-8");
        arr = getJsonArray(free);
        r = pickBest(arr, title, duration);
        if (r != null) return r;

        Result empty = new Result();
        empty.found = false;
        return empty;
    }

    private static Result pickBest(JSONArray arr, String title, int durationSec) {
        if (arr == null || arr.length() == 0) return null;
        String wantTitle = normalize(title);
        JSONObject best = null;
        double bestScore = -1;
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o == null) continue;
            boolean instrumental = o.optBoolean("instrumental", false);
            String synced = o.optString("syncedLyrics", "");
            String plain = o.optString("plainLyrics", "");
            if (!instrumental && synced.isEmpty() && plain.isEmpty()) continue;
            double score = 0;
            if (!synced.isEmpty()) score += 40;
            if (!plain.isEmpty()) score += 10;
            String name = normalize(o.optString("trackName", ""));
            if (name.equals(wantTitle)) score += 30;
            else if (name.contains(wantTitle) || wantTitle.contains(name)) score += 15;
            double dur = o.optDouble("duration", 0);
            if (durationSec > 0 && dur > 0) {
                double diff = Math.abs(dur - durationSec);
                if (diff <= 3) score += 30;
                else if (diff <= 10) score += 20;
                else if (diff <= 30) score += 5;
                else score -= 20;
            }
            if (score > bestScore) {
                bestScore = score;
                best = o;
            }
        }
        return best == null ? null : fromJson(best);
    }

    private static Result fromJson(JSONObject o) {
        if (o == null) return null;
        Result r = new Result();
        r.instrumental = o.optBoolean("instrumental", false);
        r.synced = nullToEmpty(o.optString("syncedLyrics", ""));
        r.plain = nullToEmpty(o.optString("plainLyrics", ""));
        r.lines = parseSynced(r.synced);
        r.found = r.instrumental || !r.lines.isEmpty() || !r.plain.trim().isEmpty();
        return r;
    }

    static List<Line> parseSynced(String synced) {
        List<Line> out = new ArrayList<>();
        if (synced == null || synced.isEmpty()) return out;
        for (String raw : synced.split("\n")) {
            Matcher m = SYNC_LINE.matcher(raw.trim());
            if (!m.matches()) continue;
            try {
                long min = Long.parseLong(m.group(1));
                double sec = Double.parseDouble(m.group(2));
                long ms = min * 60000 + Math.round(sec * 1000);
                out.add(new Line(ms, m.group(3).trim()));
            } catch (Exception ignored) {
            }
        }
        out.sort((a, b) -> Long.compare(a.timeMs, b.timeMs));
        return out;
    }

    private static JSONObject getJsonObject(String url) {
        try {
            HttpURLConnection c = Api.open(url, 20000);
            int code = c.getResponseCode();
            String body = Api.readAll(code >= 200 && code < 300
                    ? c.getInputStream() : c.getErrorStream());
            if (code < 200 || code >= 300 || body.isEmpty()) return null;
            return new JSONObject(body);
        } catch (Exception e) {
            return null;
        }
    }

    private static JSONArray getJsonArray(String url) {
        try {
            HttpURLConnection c = Api.open(url, 20000);
            int code = c.getResponseCode();
            String body = Api.readAll(code >= 200 && code < 300
                    ? c.getInputStream() : c.getErrorStream());
            if (code < 200 || code >= 300 || body.isEmpty()) return null;
            return new JSONArray(body);
        } catch (Exception e) {
            return null;
        }
    }

    // ================= bersihkan judul/artis =================

    /** Buang embel-embel hasil scrape: (Official Video), [Lyrics], feat. … */
    static String cleanTitle(String title) {
        if (title == null) return "";
        String t = title;
        t = t.replaceAll("\\([^)]*\\)", " ");
        t = t.replaceAll("\\[[^]]*\\]", " ");
        t = t.replaceAll("(?i)\\b(official\\s*(music\\s*)?(video|audio|lyric[s]?\\s*video)?|lyrics?|audio|video|mv|hd|4k|remaster(ed)?(\\s*\\d{4})?)\\b", " ");
        t = t.replaceAll("(?i)\\b(feat\\.?|ft\\.?|featuring)\\b.*$", " ");
        t = t.replaceAll("\\s+[-–—]\\s+.*$", " ");
        t = t.replaceAll("\\s{2,}", " ").trim();
        return t.isEmpty() ? title.trim() : t;
    }

    static String cleanArtist(String artist) {
        if (artist == null) return "";
        String a = artist;
        a = a.replaceAll("(?i)\\s*-\\s*topic\\s*$", "");
        a = a.replaceAll("(?i)\\b(feat\\.?|ft\\.?|featuring)\\b.*$", "");
        a = a.split("[,&/]")[0];
        a = a.replaceAll("\\s{2,}", " ").trim();
        return a.isEmpty() ? artist.trim() : a;
    }

    private static String normalize(String s) {
        return s == null ? "" : s.toLowerCase()
                .replaceAll("[^a-z0-9 ]", " ")
                .replaceAll("\\s{2,}", " ").trim();
    }

    private static String nullToEmpty(String s) {
        return s == null || s.equals("null") ? "" : s;
    }

    // ================= cache lokal =================

    private static File cacheFile(File cacheDir, Track track) {
        File dir = new File(cacheDir, "lirik");
        String safe = track.id.replaceAll("[^A-Za-z0-9_-]", "_");
        return new File(dir, safe + ".json");
    }

    private static Result readCache(File file) {
        try {
            if (!file.exists() || file.length() == 0) return null;
            String body = new String(java.nio.file.Files.readAllBytes(file.toPath()),
                    StandardCharsets.UTF_8);
            JSONObject o = new JSONObject(body);
            Result r = new Result();
            r.found = o.optBoolean("found", false);
            r.instrumental = o.optBoolean("instrumental", false);
            r.synced = o.optString("synced", "");
            r.plain = o.optString("plain", "");
            r.lines = parseSynced(r.synced);
            return r;
        } catch (Exception e) {
            return null;
        }
    }

    private static void writeCache(File file, Result r) {
        try {
            file.getParentFile().mkdirs();
            JSONObject o = new JSONObject();
            o.put("found", r.found);
            o.put("instrumental", r.instrumental);
            o.put("synced", r.synced);
            o.put("plain", r.plain);
            o.put("ts", System.currentTimeMillis());
            try (OutputStream out = new FileOutputStream(file)) {
                out.write(o.toString().getBytes(StandardCharsets.UTF_8));
            }
        } catch (Exception ignored) {
        }
    }
}
