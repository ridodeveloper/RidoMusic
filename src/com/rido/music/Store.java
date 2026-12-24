package com.rido.music;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;

import java.util.ArrayList;
import java.util.List;

/** Favorit + riwayat, tersimpan lokal di HP (SharedPreferences, JSON). */
public class Store {
    private static final String PREF = "rido_music";
    private static final String KEY_FAV = "favorit";
    private static final String KEY_HIST = "riwayat";
    private static final int MAX_HIST = 50;

    private final SharedPreferences sp;

    public Store(Context ctx) {
        sp = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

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

    public List<Track> favorites() {
        return read(KEY_FAV);
    }

    public boolean isFavorite(Track t) {
        return favorites().contains(t);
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
        return true;
    }

    public List<Track> history() {
        return read(KEY_HIST);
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
        List<Track> hist = history();
        hist.remove(t);
        hist.add(0, t);
        while (hist.size() > MAX_HIST) hist.remove(hist.size() - 1);
        write(KEY_HIST, hist);
    }
}
