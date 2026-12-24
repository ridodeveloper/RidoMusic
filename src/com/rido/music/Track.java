package com.rido.music;

import org.json.JSONException;
import org.json.JSONObject;

/** Satu lagu dari API RidoTools. */
public class Track {
    public final String id;
    public final String title;
    public final String artist;
    public final String duration;
    public final String cover;

    public Track(String id, String title, String artist, String duration, String cover) {
        this.id = id;
        this.title = title == null || title.isEmpty() ? "Tanpa judul" : title;
        this.artist = artist == null || artist.isEmpty() ? "Artis tidak diketahui" : artist;
        this.duration = duration == null ? "" : duration;
        this.cover = cover == null ? "" : cover;
    }

    public static Track fromJson(JSONObject o) {
        return new Track(o.optString("id"), o.optString("title"), o.optString("artist"),
                o.optString("duration"), o.optString("cover"));
    }

    public JSONObject toJson() {
        JSONObject o = new JSONObject();
        try {
            o.put("id", id);
            o.put("title", title);
            o.put("artist", artist);
            o.put("duration", duration);
            o.put("cover", cover);
        } catch (JSONException ignored) {
        }
        return o;
    }

    /** Durasi lagu dalam detik dari teks API ("3:49" / "1:02:03"), 0 kalau tidak tahu. */
    public int durationSec() {
        if (duration == null || duration.isEmpty()) return 0;
        try {
            String[] p = duration.trim().split(":");
            int sec = 0;
            for (String part : p) sec = sec * 60 + Integer.parseInt(part.trim());
            return sec;
        } catch (Exception e) {
            return 0;
        }
    }

    /** Cover bawaan API cuma 60px; minta ukuran lebih besar buat daftar/player. */
    public String coverSized(int px) {
        if (cover.isEmpty()) return cover;
        return cover.replaceAll("=w\\d+-h\\d+", "=w" + px + "-h" + px);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Track && id.equals(((Track) other).id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }
}
