package com.rido.music;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Data lokal Rido Music (SharedPreferences, JSON).
 * v11: favorit + riwayat. v12 menambah playlist buatan sendiri,
 * artis diikuti, album tersimpan, tidak suka, hitungan putar, dan
 * pengaturan. Semua kunci baru terpisah; data lama tidak diubah
 * bentuknya, jadi update menimpa aman.
 */
public class Store {
    private static final String PREF = "rido_music";
    private static final String KEY_FAV = "favorit";
    private static final String KEY_HIST = "riwayat";
    private static final String KEY_PLAYLISTS = "playlist_v12";
    private static final String KEY_FOLLOWED = "artis_diikuti_v12";
    private static final String KEY_ALBUMS = "album_tersimpan_v12";
    private static final String KEY_DISLIKED = "tidak_suka_v12";
    private static final String KEY_COUNTS = "hitungan_putar_v12";
    private static final String KEY_AUTOPLAY = "pengaturan_autoplay_v12";
    private static final String KEY_PAUSE_HIST = "pengaturan_jeda_riwayat_v12";
    private static final String KEY_DOWNLOADS = "unduhan_v13";
    private static final String KEY_DATA_SAVER = "pengaturan_hemat_data_v13";
    private static final String KEY_RELEASE_NOTIFY = "pengaturan_notif_rilisan_v13";
    private static final int MAX_HIST = 50;

    private final SharedPreferences sp;
    // Penjaga anti dobel hitung: startCurrent yang sama (retry sesudah
    // gagal) tidak menghitung putaran dua kali dalam jeda singkat.
    private static String lastCountedId = "";
    private static long lastCountedAt = 0;

    public Store(Context ctx) {
        sp = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    // ================= model v12 =================

    public static class Playlist {
        public String id;
        public String name;
        public long createdAt;
        public final List<Track> tracks = new ArrayList<>();

        public Playlist(String id, String name, long createdAt) {
            this.id = id;
            this.name = name;
            this.createdAt = createdAt;
        }
    }

    public static class FollowedArtist {
        public final String name;
        public final String cover;
        public final long followedAt;

        public FollowedArtist(String name, String cover, long followedAt) {
            this.name = name;
            this.cover = cover == null ? "" : cover;
            this.followedAt = followedAt;
        }
    }

    public static class SavedAlbum {
        public final String name;
        public final String artist;
        public final String cover;
        public final long savedAt;
        public final List<Track> tracks = new ArrayList<>();

        public SavedAlbum(String name, String artist, String cover, long savedAt) {
            this.name = name;
            this.artist = artist;
            this.cover = cover == null ? "" : cover;
            this.savedAt = savedAt;
        }

        public String key() {
            return albumKey(name, artist);
        }
    }

    public static class PlayStat {
        public final Track track;
        public int count;
        public long lastPlayedAt;

        public PlayStat(Track track, int count, long lastPlayedAt) {
            this.track = track;
            this.count = count;
            this.lastPlayedAt = lastPlayedAt;
        }
    }

    public static String albumKey(String name, String artist) {
        return (name == null ? "" : name.trim().toLowerCase(Locale.US)) + "|"
                + (artist == null ? "" : artist.trim().toLowerCase(Locale.US));
    }

    // ================= baca/tulis dasar =================

    private List<Track> read(String key) {
        List<Track> out = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(sp.getString(key, "[]"));
            for (int i = 0; i < arr.length(); i++) out.add(Track.fromJson(arr.getJSONObject(i)));
        } catch (Exception ignored) {
        }
        return out;
    }

    private void write(String key, List<Track> list) {
        JSONArray arr = new JSONArray();
        for (Track t : list) arr.put(t.toJson());
        sp.edit().putString(key, arr.toString()).apply();
    }

    private JSONArray readArray(String key) {
        try {
            return new JSONArray(sp.getString(key, "[]"));
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    private void writeArray(String key, JSONArray arr) {
        sp.edit().putString(key, arr.toString()).apply();
    }

    private static JSONArray tracksToJson(List<Track> tracks) {
        JSONArray arr = new JSONArray();
        for (Track t : tracks) arr.put(t.toJson());
        return arr;
    }

    private static List<Track> tracksFromJson(JSONArray arr) {
        List<Track> out = new ArrayList<>();
        if (arr == null) return out;
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o != null) out.add(Track.fromJson(o));
        }
        return out;
    }

    // ================= favorit + riwayat (v11) =================

    public List<Track> favorites() {
        return read(KEY_FAV);
    }

    public boolean isFavorite(Track t) {
        return t != null && favorites().contains(t);
    }

    /** @return true kalau sekarang jadi favorit, false kalau dihapus dari favorit. */
    public boolean toggleFavorite(Track t) {
        List<Track> fav = favorites();
        if (fav.contains(t)) {
            fav.remove(t);
            write(KEY_FAV, fav);
            return false;
        }
        fav.add(0, t);
        write(KEY_FAV, fav);
        // Suka dan tidak suka tidak boleh dua-duanya.
        if (isDisliked(t)) toggleDislike(t);
        return true;
    }

    public List<Track> history() {
        return read(KEY_HIST);
    }

    public void clearHistory() {
        write(KEY_HIST, new ArrayList<>());
    }

    /** Ganti isi lokal dengan hasil gabungan akun (lokal + server). */
    public void replaceMerged(List<Track> favorites, List<Track> history) {
        if (favorites != null) write(KEY_FAV, favorites);
        if (history != null) {
            List<Track> hist = new ArrayList<>(history);
            while (hist.size() > MAX_HIST) hist.remove(hist.size() - 1);
            write(KEY_HIST, hist);
        }
    }

    public void pushHistory(Track t) {
        if (t == null || pauseHistory()) return;
        List<Track> hist = history();
        hist.remove(t);
        hist.add(0, t);
        while (hist.size() > MAX_HIST) hist.remove(hist.size() - 1);
        write(KEY_HIST, hist);
    }

    // ================= pengaturan =================

    /** Autoplay lagu terkait saat antrean habis. Default nyala. */
    public boolean autoplay() {
        return sp.getBoolean(KEY_AUTOPLAY, true);
    }

    public void setAutoplay(boolean on) {
        sp.edit().putBoolean(KEY_AUTOPLAY, on).apply();
    }

    /** Jeda riwayat: lagu yang diputar tidak dicatat ke riwayat. */
    public boolean pauseHistory() {
        return sp.getBoolean(KEY_PAUSE_HIST, false);
    }

    public void setPauseHistory(boolean on) {
        sp.edit().putBoolean(KEY_PAUSE_HIST, on).apply();
    }

    /** Hemat data: cover diminta ukuran kecil. Default mati. */
    public boolean dataSaver() {
        return sp.getBoolean(KEY_DATA_SAVER, false);
    }

    public void setDataSaver(boolean on) {
        sp.edit().putBoolean(KEY_DATA_SAVER, on).apply();
    }

    /** Pemberitahuan rilisan artis diikuti di dalam aplikasi. Default nyala. */
    public boolean releaseNotify() {
        return sp.getBoolean(KEY_RELEASE_NOTIFY, true);
    }

    public void setReleaseNotify(boolean on) {
        sp.edit().putBoolean(KEY_RELEASE_NOTIFY, on).apply();
    }

    // ================= unduhan offline v13 =================

    /** Metadata lagu terunduh; file audionya di penyimpanan aplikasi. */
    public List<Track> downloads() {
        List<Track> out = new ArrayList<>();
        for (Track t : read(KEY_DOWNLOADS)) {
            if (t.isLocal()) out.add(t);
        }
        return out;
    }

    public boolean isDownloaded(Track t) {
        if (t == null) return false;
        for (Track d : downloads()) if (d.id.equals(t.id)) return true;
        return false;
    }

    public Track downloadedTrack(Track t) {
        if (t == null) return null;
        for (Track d : downloads()) if (d.id.equals(t.id)) return d;
        return null;
    }

    /** Catat unduhan selesai. File harus sudah tervalidasi pemanggil. */
    public void addDownload(Track t) {
        if (t == null || !t.isLocal()) return;
        List<Track> list = downloads();
        list.remove(t);
        list.add(0, t);
        write(KEY_DOWNLOADS, list);
    }

    /** Hapus metadata unduhan. @return lagu yang terhapus, atau null. */
    public Track removeDownload(Track t) {
        if (t == null) return null;
        List<Track> list = downloads();
        Track found = null;
        for (Track d : list) if (d.id.equals(t.id)) found = d;
        if (found == null) return null;
        list.remove(found);
        write(KEY_DOWNLOADS, list);
        return found;
    }

    public void clearDownloads() {
        write(KEY_DOWNLOADS, new ArrayList<>());
    }

    // ================= playlist buatan sendiri =================

    public List<Playlist> playlists() {
        List<Playlist> out = new ArrayList<>();
        JSONArray arr = readArray(KEY_PLAYLISTS);
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o == null) continue;
            Playlist p = new Playlist(o.optString("id"),
                    o.optString("name", "Playlist"), o.optLong("createdAt"));
            p.tracks.addAll(tracksFromJson(o.optJSONArray("tracks")));
            if (!p.id.isEmpty()) out.add(p);
        }
        return out;
    }

    private void writePlaylists(List<Playlist> list) {
        JSONArray arr = new JSONArray();
        for (Playlist p : list) {
            JSONObject o = new JSONObject();
            try {
                o.put("id", p.id);
                o.put("name", p.name);
                o.put("createdAt", p.createdAt);
                o.put("tracks", tracksToJson(p.tracks));
            } catch (Exception ignored) {
            }
            arr.put(o);
        }
        writeArray(KEY_PLAYLISTS, arr);
    }

    public Playlist playlistById(String id) {
        for (Playlist p : playlists()) if (p.id.equals(id)) return p;
        return null;
    }

    public Playlist createPlaylist(String name, List<Track> initial) {
        List<Playlist> all = playlists();
        Playlist p = new Playlist("pl" + System.currentTimeMillis() + "_"
                + Integer.toHexString((int) (Math.random() * 0xFFFFFF)),
                name == null || name.trim().isEmpty() ? "Playlist baru" : name.trim(),
                System.currentTimeMillis());
        if (initial != null) {
            Set<String> seen = new HashSet<>();
            for (Track t : initial) if (seen.add(t.id)) p.tracks.add(t);
        }
        all.add(0, p);
        writePlaylists(all);
        return p;
    }

    public boolean renamePlaylist(String id, String name) {
        if (name == null || name.trim().isEmpty()) return false;
        List<Playlist> all = playlists();
        for (Playlist p : all) {
            if (p.id.equals(id)) {
                p.name = name.trim();
                writePlaylists(all);
                return true;
            }
        }
        return false;
    }

    public boolean deletePlaylist(String id) {
        List<Playlist> all = playlists();
        boolean removed = all.removeIf(p -> p.id.equals(id));
        if (removed) writePlaylists(all);
        return removed;
    }

    /** @return true kalau lagu baru masuk, false kalau sudah ada/playlist tidak ketemu. */
    public boolean addToPlaylist(String playlistId, Track track) {
        List<Playlist> all = playlists();
        for (Playlist p : all) {
            if (p.id.equals(playlistId)) {
                if (p.tracks.contains(track)) return false;
                p.tracks.add(track);
                writePlaylists(all);
                return true;
            }
        }
        return false;
    }

    /** Tambah banyak lagu sekaligus. @return jumlah yang baru masuk. */
    public int addAllToPlaylist(String playlistId, List<Track> tracks) {
        List<Playlist> all = playlists();
        for (Playlist p : all) {
            if (p.id.equals(playlistId)) {
                int added = 0;
                for (Track t : tracks) {
                    if (!p.tracks.contains(t)) {
                        p.tracks.add(t);
                        added++;
                    }
                }
                if (added > 0) writePlaylists(all);
                return added;
            }
        }
        return 0;
    }

    public boolean removeFromPlaylist(String playlistId, Track track) {
        List<Playlist> all = playlists();
        for (Playlist p : all) {
            if (p.id.equals(playlistId)) {
                boolean removed = p.tracks.remove(track);
                if (removed) writePlaylists(all);
                return removed;
            }
        }
        return false;
    }

    // ================= artis diikuti =================

    public List<FollowedArtist> followedArtists() {
        List<FollowedArtist> out = new ArrayList<>();
        JSONArray arr = readArray(KEY_FOLLOWED);
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o == null) continue;
            String name = o.optString("name");
            if (!name.isEmpty()) {
                out.add(new FollowedArtist(name, o.optString("cover"),
                        o.optLong("followedAt")));
            }
        }
        return out;
    }

    public boolean isFollowing(String artist) {
        if (artist == null) return false;
        for (FollowedArtist a : followedArtists()) {
            if (a.name.equalsIgnoreCase(artist.trim())) return true;
        }
        return false;
    }

    /** @return true kalau sekarang mengikuti, false kalau berhenti. */
    public boolean toggleFollow(String artist, String cover) {
        if (artist == null || artist.trim().isEmpty()) return false;
        List<FollowedArtist> all = followedArtists();
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).name.equalsIgnoreCase(artist.trim())) {
                all.remove(i);
                writeFollowed(all);
                return false;
            }
        }
        all.add(0, new FollowedArtist(artist.trim(), cover, System.currentTimeMillis()));
        writeFollowed(all);
        return true;
    }

    private void writeFollowed(List<FollowedArtist> all) {
        JSONArray arr = new JSONArray();
        for (FollowedArtist a : all) {
            JSONObject o = new JSONObject();
            try {
                o.put("name", a.name);
                o.put("cover", a.cover);
                o.put("followedAt", a.followedAt);
            } catch (Exception ignored) {
            }
            arr.put(o);
        }
        writeArray(KEY_FOLLOWED, arr);
    }

    // ================= album tersimpan =================

    public List<SavedAlbum> savedAlbums() {
        List<SavedAlbum> out = new ArrayList<>();
        JSONArray arr = readArray(KEY_ALBUMS);
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o == null) continue;
            SavedAlbum a = new SavedAlbum(o.optString("name"), o.optString("artist"),
                    o.optString("cover"), o.optLong("savedAt"));
            a.tracks.addAll(tracksFromJson(o.optJSONArray("tracks")));
            if (!a.name.isEmpty()) out.add(a);
        }
        return out;
    }

    public boolean isAlbumSaved(String name, String artist) {
        String key = albumKey(name, artist);
        for (SavedAlbum a : savedAlbums()) if (a.key().equals(key)) return true;
        return false;
    }

    /** @return true kalau sekarang tersimpan, false kalau dihapus dari simpanan. */
    public boolean toggleSavedAlbum(String name, String artist, String cover,
                                    List<Track> tracks) {
        List<SavedAlbum> all = savedAlbums();
        String key = albumKey(name, artist);
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).key().equals(key)) {
                all.remove(i);
                writeAlbums(all);
                return false;
            }
        }
        SavedAlbum a = new SavedAlbum(name, artist, cover, System.currentTimeMillis());
        if (tracks != null) a.tracks.addAll(tracks);
        all.add(0, a);
        writeAlbums(all);
        return true;
    }

    private void writeAlbums(List<SavedAlbum> all) {
        JSONArray arr = new JSONArray();
        for (SavedAlbum a : all) {
            JSONObject o = new JSONObject();
            try {
                o.put("name", a.name);
                o.put("artist", a.artist);
                o.put("cover", a.cover);
                o.put("savedAt", a.savedAt);
                o.put("tracks", tracksToJson(a.tracks));
            } catch (Exception ignored) {
            }
            arr.put(o);
        }
        writeArray(KEY_ALBUMS, arr);
    }

    // ================= tidak suka =================

    public List<Track> disliked() {
        return read(KEY_DISLIKED);
    }

    public Set<String> dislikedIds() {
        Set<String> out = new HashSet<>();
        for (Track t : disliked()) out.add(t.id);
        return out;
    }

    public boolean isDisliked(Track t) {
        return t != null && disliked().contains(t);
    }

    /** @return true kalau sekarang tidak suka, false kalau dibatalkan. */
    public boolean toggleDislike(Track t) {
        List<Track> all = disliked();
        if (all.contains(t)) {
            all.remove(t);
            write(KEY_DISLIKED, all);
            return false;
        }
        all.add(0, t);
        write(KEY_DISLIKED, all);
        // Tidak suka sekaligus cabut dari favorit.
        List<Track> fav = favorites();
        if (fav.remove(t)) write(KEY_FAV, fav);
        return true;
    }

    // ================= hitungan putar + statistik =================

    /**
     * Catat satu putaran. Dipanggil sekali saat lagu mulai diputar
     * (tempat pushHistory). Putaran yang sama dalam 8 detik (retry
     * sesudah gagal) tidak dihitung dobel.
     */
    public void recordPlay(Track t) {
        if (t == null) return;
        long now = System.currentTimeMillis();
        synchronized (Store.class) {
            if (t.id.equals(lastCountedId) && now - lastCountedAt < 8000) return;
            lastCountedId = t.id;
            lastCountedAt = now;
        }
        Map<String, PlayStat> map = playStatsMap();
        PlayStat s = map.get(t.id);
        if (s == null) {
            s = new PlayStat(t, 0, 0);
            map.put(t.id, s);
        }
        s.count++;
        s.lastPlayedAt = now;
        writePlayStats(map);
    }

    private Map<String, PlayStat> playStatsMap() {
        Map<String, PlayStat> map = new HashMap<>();
        JSONArray arr = readArray(KEY_COUNTS);
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o == null) continue;
            JSONObject trackJson = o.optJSONObject("track");
            if (trackJson == null) continue;
            Track t = Track.fromJson(trackJson);
            if (t.id.isEmpty()) continue;
            map.put(t.id, new PlayStat(t, o.optInt("count"), o.optLong("lastPlayedAt")));
        }
        return map;
    }

    private void writePlayStats(Map<String, PlayStat> map) {
        JSONArray arr = new JSONArray();
        for (PlayStat s : map.values()) {
            JSONObject o = new JSONObject();
            try {
                o.put("track", s.track.toJson());
                o.put("count", s.count);
                o.put("lastPlayedAt", s.lastPlayedAt);
            } catch (Exception ignored) {
            }
            arr.put(o);
        }
        writeArray(KEY_COUNTS, arr);
    }

    /** Statistik terurut putaran terbanyak dulu. */
    public List<PlayStat> playStats() {
        List<PlayStat> out = new ArrayList<>(playStatsMap().values());
        Collections.sort(out, (a, b) -> {
            int byCount = Integer.compare(b.count, a.count);
            return byCount != 0 ? byCount
                    : Long.compare(b.lastPlayedAt, a.lastPlayedAt);
        });
        return out;
    }

    public int totalPlays() {
        int total = 0;
        for (PlayStat s : playStats()) total += s.count;
        return total;
    }

    /** Perkiraan menit dengar: putaran x durasi lagu dari API. */
    public long estimatedMinutes() {
        long sec = 0;
        for (PlayStat s : playStats()) sec += (long) s.count * s.track.durationSec();
        return sec / 60;
    }

    /** Artis teratas: [nama, total putaran] terurut menurun. */
    public List<String[]> topArtists(int limit) {
        Map<String, Integer> byArtist = new HashMap<>();
        for (PlayStat s : playStats()) {
            Integer cur = byArtist.get(s.track.artist);
            byArtist.put(s.track.artist, (cur == null ? 0 : cur) + s.count);
        }
        List<String[]> out = new ArrayList<>();
        for (Map.Entry<String, Integer> e : byArtist.entrySet()) {
            out.add(new String[]{e.getKey(), String.valueOf(e.getValue())});
        }
        Collections.sort(out, (a, b) ->
                Integer.compare(Integer.parseInt(b[1]), Integer.parseInt(a[1])));
        if (out.size() > limit) return new ArrayList<>(out.subList(0, limit));
        return out;
    }

    /**
     * Favorit terlupakan: favorit yang tidak ada di 10 riwayat
     * terakhir, yang paling lama tidak diputar di depan.
     */
    public List<Track> forgottenFavorites() {
        List<Track> hist = history();
        Set<String> recent = new HashSet<>();
        for (int i = 0; i < Math.min(10, hist.size()); i++) recent.add(hist.get(i).id);
        Map<String, PlayStat> stats = playStatsMap();
        List<Track> out = new ArrayList<>();
        for (Track t : favorites()) {
            if (!recent.contains(t.id)) out.add(t);
        }
        Collections.sort(out, (a, b) -> {
            PlayStat sa = stats.get(a.id);
            PlayStat sb = stats.get(b.id);
            long la = sa == null ? 0 : sa.lastPlayedAt;
            long lb = sb == null ? 0 : sb.lastPlayedAt;
            return Long.compare(la, lb);
        });
        return out;
    }
}
