package com.rido.music;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Akun Rido Music v4.0: email+password dan Google, backend
 * https://auth.ridodomain.web.id (Worker+KV, password PBKDF2 di server).
 * Token sesi di HP dienkripsi AES-GCM pakai Android Keystore.
 */
public class Auth {
    public static final String BASE = "https://auth.ridodomain.web.id";
    public static final String REDIRECT = BASE + "/oauth/callback";

    public interface Callback {
        void onOk(String name, String email, String provider,
                  List<Track> favorites, List<Track> history);
        void onError(String message);
    }

    private static final ExecutorService IO = Executors.newSingleThreadExecutor();
    private final SharedPreferences sp;

    public Auth(Context ctx) {
        sp = ctx.getSharedPreferences("rido_music_auth", Context.MODE_PRIVATE);
    }

    public boolean loggedIn() {
        return !token().isEmpty();
    }

    public String name() {
        return sp.getString("name", "");
    }

    public String email() {
        return sp.getString("email", "");
    }

    public String provider() {
        return sp.getString("provider", "");
    }

    public String clientId() {
        return sp.getString("google_client_id", "");
    }

    public void setClientId(String id) {
        sp.edit().putString("google_client_id", id == null ? "" : id.trim()).apply();
    }

    public String token() {
        String stored = sp.getString("token_enc", "");
        if (stored.isEmpty()) return "";
        try {
            return decrypt(stored);
        } catch (Exception e) {
            return "";
        }
    }

    private void saveSession(String token, JSONObject user) {
        try {
            sp.edit()
                    .putString("token_enc", encrypt(token))
                    .putString("name", user.optString("name"))
                    .putString("email", user.optString("email"))
                    .putString("provider", user.optString("provider", "email"))
                    .apply();
        } catch (Exception ignored) {
        }
    }

    public void clearLocal() {
        sp.edit().remove("token_enc").remove("name").remove("email")
                .remove("provider").apply();
    }

    // ---------- panggilan backend ----------

    public void register(String name, String email, String password, Callback cb) {
        JSONObject body = new JSONObject();
        try {
            body.put("name", name);
            body.put("email", email);
            body.put("password", password);
        } catch (Exception ignored) {
        }
        call("/api/register", body, cb);
    }

    public void login(String email, String password, Callback cb) {
        JSONObject body = new JSONObject();
        try {
            body.put("email", email);
            body.put("password", password);
        } catch (Exception ignored) {
        }
        call("/api/login", body, cb);
    }

    public void google(String idToken, Callback cb) {
        JSONObject body = new JSONObject();
        try {
            body.put("idToken", idToken);
            body.put("clientId", clientId());
        } catch (Exception ignored) {
        }
        call("/api/google", body, cb);
    }

    public void me(Callback cb) {
        IO.execute(() -> {
            try {
                JSONObject res = request("GET", "/api/me", null, token());
                deliver(res, cb);
            } catch (Exception e) {
                cb.onError(friendly(e));
            }
        });
    }

    /** Gabungkan favorit+riwayat lokal ke akun, balas hasil gabungan server. */
    public void sync(List<Track> favorites, List<Track> history, Callback cb) {
        if (!loggedIn()) {
            if (cb != null) cb.onError("Belum login.");
            return;
        }
        IO.execute(() -> {
            try {
                JSONObject body = new JSONObject();
                body.put("favorites", toArray(favorites));
                body.put("history", toArray(history));
                JSONObject res = request("POST", "/api/sync", body, token());
                if (cb != null) deliver(res, cb);
            } catch (Exception e) {
                if (cb != null) cb.onError(friendly(e));
            }
        });
    }

    public void logout(Runnable done) {
        String t = token();
        clearLocal();
        IO.execute(() -> {
            try {
                request("POST", "/api/logout", new JSONObject(), t);
            } catch (Exception ignored) {
            }
            if (done != null) done.run();
        });
    }

    private void call(String path, JSONObject body, Callback cb) {
        IO.execute(() -> {
            try {
                JSONObject res = request("POST", path, body, "");
                String token = res.optString("token");
                JSONObject user = res.optJSONObject("user");
                if (token.isEmpty() || user == null) {
                    cb.onError("Balasan server tidak lengkap, coba lagi.");
                    return;
                }
                saveSession(token, user);
                deliver(res, cb);
            } catch (Exception e) {
                cb.onError(friendly(e));
            }
        });
    }

    private void deliver(JSONObject res, Callback cb) {
        JSONObject user = res.optJSONObject("user");
        cb.onOk(user != null ? user.optString("name") : name(),
                user != null ? user.optString("email") : email(),
                user != null ? user.optString("provider", "email") : provider(),
                parseTracks(res.optJSONArray("favorites")),
                parseTracks(res.optJSONArray("history")));
    }

    private JSONObject request(String method, String path, JSONObject body, String token)
            throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(BASE + path).openConnection();
        c.setRequestMethod(method);
        c.setConnectTimeout(20000);
        c.setReadTimeout(20000);
        c.setRequestProperty("User-Agent", "RidoMusic/4.0 (Android)");
        if (token != null && !token.isEmpty()) {
            c.setRequestProperty("Authorization", "Bearer " + token);
        }
        if (body != null) {
            c.setDoOutput(true);
            c.setRequestProperty("Content-Type", "application/json");
            try (OutputStream out = c.getOutputStream()) {
                out.write(body.toString().getBytes(StandardCharsets.UTF_8));
            }
        }
        int code = c.getResponseCode();
        InputStream in = code >= 400 ? c.getErrorStream() : c.getInputStream();
        String text = readAll(in);
        JSONObject res;
        try {
            res = new JSONObject(text.isEmpty() ? "{}" : text);
        } catch (Exception e) {
            throw new Exception("Server akun balas aneh (HTTP " + code + "), coba lagi sebentar.");
        }
        if (code >= 400) {
            String msg = res.optString("error");
            throw new Exception(msg.isEmpty() ? "Gagal (HTTP " + code + ")." : msg);
        }
        return res;
    }

    private String friendly(Exception e) {
        String m = e.getMessage();
        if (m == null || m.isEmpty()) return "Jaringan gagal, cek internet lu lalu coba lagi.";
        if (m.contains("Unable to resolve") || m.contains("timeout")
                || m.contains("failed to connect") || m.contains("Network")) {
            return "Jaringan gagal, cek internet lu lalu coba lagi.";
        }
        return m;
    }

    private String readAll(InputStream in) throws Exception {
        if (in == null) return "";
        StringBuilder sb = new StringBuilder();
        try (BufferedReader r = new BufferedReader(
                new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = r.readLine()) != null) sb.append(line);
        }
        return sb.toString();
    }

    private JSONArray toArray(List<Track> tracks) {
        JSONArray arr = new JSONArray();
        if (tracks != null) for (Track t : tracks) arr.put(t.toJson());
        return arr;
    }

    private List<Track> parseTracks(JSONArray arr) {
        List<Track> out = new ArrayList<>();
        if (arr == null) return out;
        for (int i = 0; i < arr.length(); i++) {
            try {
                out.add(Track.fromJson(arr.getJSONObject(i)));
            } catch (Exception ignored) {
            }
        }
        return out;
    }

    // ---------- Google OAuth (browser sistem, bukan WebView) ----------

    public String newGoogleState() {
        byte[] b = new byte[16];
        new SecureRandom().nextBytes(b);
        StringBuilder sb = new StringBuilder();
        for (byte x : b) sb.append(String.format("%02x", x));
        sp.edit().putString("google_state", sb.toString()).apply();
        return sb.toString();
    }

    public boolean checkGoogleState(String state) {
        String saved = sp.getString("google_state", "");
        sp.edit().remove("google_state").apply();
        return !saved.isEmpty() && saved.equals(state);
    }

    public String googleAuthUrl() {
        try {
            return "https://accounts.google.com/o/oauth2/v2/auth"
                    + "?client_id=" + URLEncoder.encode(clientId(), "UTF-8")
                    + "&redirect_uri=" + URLEncoder.encode(REDIRECT, "UTF-8")
                    + "&response_type=id_token"
                    + "&scope=" + URLEncoder.encode("openid email profile", "UTF-8")
                    + "&nonce=" + newGoogleState()
                    + "&state=" + sp.getString("google_state", "")
                    + "&prompt=select_account";
        } catch (Exception e) {
            return "";
        }
    }

    // ---------- enkripsi token (Android Keystore AES-GCM) ----------

    private SecretKey key() throws Exception {
        KeyStore ks = KeyStore.getInstance("AndroidKeyStore");
        ks.load(null);
        if (ks.containsAlias("ridomusic_session")) {
            return ((KeyStore.SecretKeyEntry) ks.getEntry("ridomusic_session", null)).getSecretKey();
        }
        KeyGenerator gen = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
        gen.init(new KeyGenParameterSpec.Builder("ridomusic_session",
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build());
        return gen.generateKey();
    }

    private String encrypt(String plain) throws Exception {
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, key());
        byte[] iv = cipher.getIV();
        byte[] data = cipher.doFinal(plain.getBytes(StandardCharsets.UTF_8));
        byte[] all = new byte[iv.length + data.length];
        System.arraycopy(iv, 0, all, 0, iv.length);
        System.arraycopy(data, 0, all, iv.length, data.length);
        return Base64.encodeToString(all, Base64.NO_WRAP);
    }

    private String decrypt(String stored) throws Exception {
        byte[] all = Base64.decode(stored, Base64.NO_WRAP);
        byte[] iv = new byte[12];
        System.arraycopy(all, 0, iv, 0, 12);
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, key(), new GCMParameterSpec(128, iv));
        return new String(cipher.doFinal(all, 12, all.length - 12), StandardCharsets.UTF_8);
    }
}
