package com.rido.music;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.media.MediaMetadata;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.net.Uri;
import android.os.Binder;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

import androidx.media3.common.AudioAttributes;
import androidx.media3.common.C;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.datasource.DefaultDataSource;
import androidx.media3.datasource.DefaultHttpDataSource;
import androidx.media3.datasource.HttpDataSource;
import androidx.media3.exoplayer.DefaultLoadControl;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.common.MediaItem;
import androidx.media3.common.MimeTypes;
import androidx.media3.exoplayer.hls.HlsMediaSource;
import androidx.media3.exoplayer.source.MediaSource;
import androidx.media3.exoplayer.source.ProgressiveMediaSource;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Pemutar latar: foreground service + notifikasi media + MediaSession.
 *
 * v5.0 STREAMING LANGSUNG (perintah user: "gausah unduh gausah download
 * lagu semuanya kan dah disitu", pola plugin musiknya sendiri):
 * ketuk lagu -> langsung memutar URL /api/ytstream, bunyi begitu
 * buffer cukup. Tidak ada unduh utuh, tidak ada file lagu di HP.
 * Error stream dicoba lagi otomatis minimal 8x dengan jeda bertambah
 * dan cache-buster &t=; stream putus di tengah disambung dari posisi
 * terakhir. Kalau server belum punya lagu utuh (422 / durasi stream
 * cuma hitungan detik), cache server dipanaskan otomatis lewat
 * parts/chunk lalu streaming lagi — tidak menyerah dengan error.
 *
 * v6.0: mesinnya ExoPlayer (AndroidX Media3), BUKAN MediaPlayer.
 * Server mengirim AAC mentah (ID3 + ADTS) berlabel audio/mp4; browser
 * memutarnya, tapi MediaPlayer gagal/rewel streaming ADTS mentah
 * lewat HTTP (prepare error, durasi tidak terbaca, seek gagal) —
 * itu sebabnya lagu tidak bisa play di HP padahal server hidup.
 * ExoPlayer mengendus format dari isi file (AdtsExtractor), jadi
 * ADTS/MP4/MP3 semuanya jalan, buffering + seek Range benar.
 * Pemanasan cache sekarang dimulai SEGERA pada 422 pertama.
 *
 * v7.0: jalur utama HLS langsung (/api/ytstream/hls), segmen pertama
 * datang dalam hitungan detik. Menunggu file utuh disusun di server
 * (25-35 detik lagu segar) ditolak user. Jalur file utuh + pemanasan
 * parts/chunk hanya cadangan kalau HLS gagal total sesudah retry
 * playlist segar; status "Menyiapkan lagu di server…" hanya muncul
 * di jalur cadangan itu.
 */
public class PlayerService extends Service {
    public static final String ACTION_TOGGLE = "com.rido.music.TOGGLE";
    public static final String ACTION_NEXT = "com.rido.music.NEXT";
    public static final String ACTION_PREV = "com.rido.music.PREV";
    public static final String ACTION_STOP = "com.rido.music.STOP";

    public static final int REPEAT_OFF = 0;
    public static final int REPEAT_ALL = 1;
    public static final int REPEAT_ONE = 2;

    private static final String CHANNEL = "rido_music_putar";
    private static final int NOTIF_ID = 41;
    /** Retry stream minimal 8x, persis semangat plugin user. */
    private static final int MAX_ATTEMPTS = 8;
    /** Batas keseluruhan menyiapkan satu lagu sebelum error jujur. */
    private static final long PREPARE_BUDGET_MS = 6 * 60 * 1000L;
    /** Satu percobaan prepare yang diam kelamaan dianggap gagal. */
    private static final long PREPARE_TIMEOUT_MS = 25 * 1000L;
    /** Retry HLS dengan playlist segar sebelum jatuh ke cadangan. */
    private static final int MAX_HLS_ATTEMPTS = 8;

    public interface Listener {
        void onStateChanged();

        void onError(String message);
    }

    public class LocalBinder extends Binder {
        public PlayerService service() {
            return PlayerService.this;
        }
    }

    private final IBinder binder = new LocalBinder();
    private final Handler main = new Handler(Looper.getMainLooper());
    private ExoPlayer player;
    private MediaSession session;
    private Store store;

    private List<Track> queue = new ArrayList<>();
    private int index = -1;
    private boolean shuffle = false;
    // v12: ulang default mati, autoplay lagu terkait yang meneruskan
    // antrean habis (kayak YouTube Music). Ulang tetap bisa dinyalakan.
    private int repeat = REPEAT_OFF;
    private boolean autoplayFetching = false;
    private int autoplayAdded = 0;
    private boolean loading = false;
    private boolean prepared = false;
    private int loadPercent = -1;
    private String loadStatus = "";
    private String loadError = "";
    private String lastReason = "stream gagal dimuat";
    private boolean wantPlay = false;
    private int playToken = 0;
    private int streamGen = 0;
    private int attempt = 0;
    /** true = jalur HLS (utama), false = file utuh (cadangan). */
    private boolean hlsMode = true;
    // v13: lagu terunduh diputar dari file lokal, dikenali dari
    // penanda localPath eksplisit di Track. Lagu biasa tetap HLS.
    private boolean localMode = false;
    private String lastWidgetKey = "";
    // Baris lirik aktif buat notifikasi/lockscreen. Android tidak
    // mengizinkan aplikasi mengganti lockscreen penuh seperti iOS,
    // jadi lirik tampil di teks notifikasi media.
    private java.util.List<Lyrics.Line> lyricLines = new ArrayList<>();
    private String lyricTrackId = "";
    private String lyricLine = "";
    private final Runnable lyricTick = new Runnable() {
        @Override
        public void run() {
            updateLyricLine();
            main.postDelayed(this, isPlaying() ? 500 : 1500);
        }
    };
    private int hlsAttempts = 0;
    private int warmCycles = 0;
    private int earlyEnds = 0;
    private boolean warming = false;
    private boolean probedCache = false;
    // Diagnostik v8: log ringkas yang tampil di player dan bisa
    // disalin user. Tujuh rilis gagal tanpa bukti dari HP-nya;
    // sekarang satu screenshot menunjukkan mode, percobaan, dan
    // kode error persisnya.
    private final java.util.ArrayDeque<String> diagLines = new java.util.ArrayDeque<>();
    private long diagStartMs = 0;
    private String diagLastError = "";
    private int resumePosMs = 0;
    private long deadlineMs = 0;
    // v9.0: kecepatan putar dan timer tidur dari menu player.
    // Keduanya cuma menyentuh ExoPlayer yang sudah jalan, jalur
    // streaming HLS relay tidak berubah sama sekali.
    private float playbackSpeed = 1f;
    private long sleepAtMs = 0;
    private final Runnable sleepRunnable = () -> {
        sleepAtMs = 0;
        pause();
        publish();
    };
    private Bitmap currentCover;
    private Listener listener;
    private final Random random = new Random();

    @Override
    public void onCreate() {
        super.onCreate();
        store = new Store(this);
        main.postDelayed(lyricTick, 500);
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null && nm.getNotificationChannel(CHANNEL) == null) {
            NotificationChannel ch = new NotificationChannel(CHANNEL, "Pemutar Rido Music",
                    NotificationManager.IMPORTANCE_LOW);
            ch.setDescription("Kontrol lagu yang sedang diputar");
            ch.setShowBadge(false);
            nm.createNotificationChannel(ch);
        }
        session = new MediaSession(this, "RidoMusic");
        session.setCallback(new MediaSession.Callback() {
            @Override
            public void onPlay() {
                resume();
            }

            @Override
            public void onPause() {
                pause();
            }

            @Override
            public void onSkipToNext() {
                next(true);
            }

            @Override
            public void onSkipToPrevious() {
                prev();
            }

            @Override
            public void onSeekTo(long pos) {
                seekTo((int) pos);
            }

            @Override
            public void onStop() {
                stopAll();
            }
        });
        session.setActive(true);
        // Bersihkan cache lagu unduhan versi lama sekali jalan: v5.0
        // streaming, file itu tidak dipakai lagi dan cuma makan ruang.
        // Favorit/riwayat/akun/lirik tidak disentuh.
        Api.IO.execute(() -> deleteRecursive(new File(getCacheDir(), "lagu")));
    }

    private static void deleteRecursive(File f) {
        try {
            if (f == null || !f.exists()) return;
            File[] kids = f.listFiles();
            if (kids != null) for (File k : kids) deleteRecursive(k);
            f.delete();
        } catch (Exception ignored) {
        }
    }

    @Override
    public IBinder onBind(Intent intent) {
        return binder;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && intent.getAction() != null) {
            switch (intent.getAction()) {
                case ACTION_TOGGLE:
                    toggle();
                    break;
                case ACTION_NEXT:
                    next(true);
                    break;
                case ACTION_PREV:
                    prev();
                    break;
                case ACTION_STOP:
                    stopAll();
                    break;
                default:
                    break;
            }
        }
        return START_STICKY;
    }

    public void setListener(Listener l) {
        listener = l;
    }

    // ---------- keadaan buat UI ----------

    public Track current() {
        return index >= 0 && index < queue.size() ? queue.get(index) : null;
    }

    public List<Track> queue() {
        return queue;
    }

    public int index() {
        return index;
    }

    public boolean isPlaying() {
        try {
            return player != null && player.isPlaying();
        } catch (Exception e) {
            return false;
        }
    }

    public boolean isLoading() {
        return loading;
    }

    /** Persen buffering/pemanasan server, -1 kalau belum diketahui. */
    public int loadPercent() {
        return loadPercent;
    }

    /** Teks status buat UI, mis. "Memuat lagu…" / "Menyiapkan lagu… 45%". */
    public String loadStatus() {
        return loadStatus;
    }

    /** Pesan error terakhir; UI menampilkannya + tombol coba lagi. */
    public String loadError() {
        return loadError;
    }

    private void logDiag(String line) {
        long el = diagStartMs == 0 ? 0 : System.currentTimeMillis() - diagStartMs;
        diagLines.addLast("+" + (el / 1000) + "s " + line);
        while (diagLines.size() > 14) diagLines.removeFirst();
    }

    /** Satu baris diagnostik buat player, mis. v8 HLS 2/8 HTTP 422. */
    public String diagSummary() {
        String mode = localMode ? "LOKAL" : hlsMode ? "HLS" : "FILE";
        int att = hlsMode ? hlsAttempts + 1 : attempt + 1;
        int max = hlsMode ? MAX_HLS_ATTEMPTS : MAX_ATTEMPTS;
        String s = "v13.0 " + mode + " percobaan " + att + "/" + max;
        if (!diagLastError.isEmpty()) s += " | " + diagLastError;
        return s;
    }

    /** Log diagnostik lengkap buat disalin dan dikirim user. */
    public String diagLogText() {
        Track t = current();
        StringBuilder sb = new StringBuilder();
        sb.append("Rido Music v13.0 diagnostik\n");
        if (t != null) sb.append(t.title).append(" - ").append(t.artist)
                .append(" (").append(t.id).append(")\n");
        for (String l : diagLines) sb.append(l).append("\n");
        return sb.toString();
    }

    /** Coba lagi lagu sekarang sesudah gagal total. */
    public void retryCurrent() {
        if (current() != null && !loading) startCurrent();
    }

    public boolean isShuffle() {
        return shuffle;
    }

    /** Posisi buffering buat garis sekunder slider player. */
    public int bufferedMs() {
        try {
            if (player != null && prepared) {
                return (int) Math.max(0, player.getBufferedPosition());
            }
        } catch (Exception ignored) {
        }
        return 0;
    }

    public float playbackSpeed() {
        return playbackSpeed;
    }

    public void setPlaybackSpeed(float speed) {
        playbackSpeed = speed;
        try {
            if (player != null) player.setPlaybackSpeed(speed);
        } catch (Exception ignored) {
        }
        publish();
    }

    /** Timer tidur: 0 mematikan, selain itu menit dari sekarang. */
    public void setSleepTimerMinutes(int minutes) {
        main.removeCallbacks(sleepRunnable);
        if (minutes <= 0) {
            sleepAtMs = 0;
        } else {
            sleepAtMs = System.currentTimeMillis() + minutes * 60_000L;
            main.postDelayed(sleepRunnable, minutes * 60_000L);
        }
        publish();
    }

    /** Sisa timer tidur dalam menit, dibulatkan ke atas. 0 = mati. */
    public int sleepRemainingMinutes() {
        if (sleepAtMs == 0) return 0;
        long left = sleepAtMs - System.currentTimeMillis();
        if (left <= 0) return 0;
        return (int) ((left + 59_999L) / 60_000L);
    }

    public int repeatMode() {
        return repeat;
    }

    public int positionMs() {
        try {
            if (player != null && prepared) {
                return (int) Math.max(0, player.getCurrentPosition());
            }
        } catch (Exception ignored) {
        }
        return resumePosMs;
    }

    public int durationMs() {
        try {
            if (player != null && prepared && player.getDuration() > 0
                    && player.getDuration() != C.TIME_UNSET) {
                return (int) player.getDuration();
            }
        } catch (Exception ignored) {
        }
        Track t = current();
        return t == null ? 0 : t.durationSec() * 1000;
    }

    // ---------- kontrol ----------

    /** Putar daftar mulai dari posisi tertentu (antrean = daftar itu). */
    public void playQueue(List<Track> tracks, int startAt) {
        if (tracks == null || tracks.isEmpty()) return;
        autoplayAdded = 0;
        queue = new ArrayList<>(tracks);
        index = Math.max(0, Math.min(startAt, queue.size() - 1));
        startCurrent();
    }

    /** Sisipkan lagu sesudah lagu sekarang di antrean. */
    public void enqueueNext(Track t) {
        if (t == null) return;
        if (queue.isEmpty() || current() == null) {
            playQueue(java.util.Collections.singletonList(t), 0);
            return;
        }
        queue.add(Math.min(index + 1, queue.size()), t);
        publish();
    }

    /** Tambah lagu ke akhir antrean. Antrean kosong = langsung putar. */
    public void enqueue(Track t) {
        if (t == null) return;
        if (queue.isEmpty() || current() == null) {
            playQueue(java.util.Collections.singletonList(t), 0);
            return;
        }
        queue.add(t);
        publish();
    }

    /** Tambah banyak lagu ke akhir antrean. @return jumlah yang masuk. */
    public int appendToQueue(List<Track> tracks) {
        if (tracks == null || tracks.isEmpty()) return 0;
        if (queue.isEmpty() || current() == null) {
            playQueue(new ArrayList<>(tracks), 0);
            return tracks.size();
        }
        queue.addAll(tracks);
        publish();
        return tracks.size();
    }

    /**
     * Hapus lagu dari antrean. Lagu yang sedang diputar tidak bisa
     * dihapus dari sini (lewati dulu), biar player tidak yatim.
     */
    public boolean removeFromQueue(int idx) {
        if (idx < 0 || idx >= queue.size() || idx == index) return false;
        queue.remove(idx);
        if (idx < index) index--;
        publish();
        return true;
    }

    /** Bersihkan antrean, sisakan lagu yang sedang diputar. */
    public void clearQueueKeepCurrent() {
        Track cur = current();
        if (cur == null) {
            queue.clear();
            index = -1;
        } else {
            queue = new ArrayList<>(java.util.Collections.singletonList(cur));
            index = 0;
        }
        publish();
    }

    /**
     * Geser lagu di antrean naik/turun satu posisi. Lagu yang sedang
     * diputar tidak dipindah dan tidak digeser melewatinya.
     */
    public boolean moveInQueue(int idx, int dir) {
        int target = idx + (dir < 0 ? -1 : 1);
        if (idx < 0 || idx >= queue.size() || target < 0
                || target >= queue.size() || idx == index || target == index) {
            return false;
        }
        Track tmp = queue.get(idx);
        queue.set(idx, queue.get(target));
        queue.set(target, tmp);
        publish();
        return true;
    }

    /** ID sesi audio buat equalizer sistem. 0 kalau player belum ada. */
    public int audioSessionId() {
        try {
            return player == null ? 0 : player.getAudioSessionId();
        } catch (Exception e) {
            return 0;
        }
    }

    public void toggle() {
        if (current() == null) return;
        if (isPlaying()) pause();
        else resume();
    }

    public void resume() {
        if (current() == null) return;
        wantPlay = true;
        if (player != null && prepared) {
            try {
                player.setPlayWhenReady(true);
            } catch (Exception e) {
                startCurrent();
                return;
            }
            publish();
        } else if (!loading) {
            startCurrent();
        } else {
            publish();
        }
    }

    public void pause() {
        wantPlay = false;
        try {
            if (player != null) player.setPlayWhenReady(false);
        } catch (Exception ignored) {
        }
        publish();
    }

    public void next(boolean manual) {
        if (queue.isEmpty() || autoplayFetching) return;
        if (!manual && repeat == REPEAT_ONE) {
            startCurrent();
            return;
        }
        int nextIdx;
        if (shuffle && queue.size() > 1) {
            do {
                nextIdx = random.nextInt(queue.size());
            } while (nextIdx == index);
        } else {
            nextIdx = index + 1;
            if (nextIdx >= queue.size()) {
                if (repeat == REPEAT_ALL) {
                    nextIdx = 0;
                } else if (store != null && store.autoplay()
                        && autoplayAdded < 20 && !autoplayFetching) {
                    // Antrean habis: ambil lagu terkait lagu terakhir.
                    // Gagal/kosong = berhenti jujur, tidak loop.
                    fetchAutoplay(manual);
                    return;
                } else if (!manual) {
                    pause();
                    seekTo(0);
                    return;
                } else {
                    nextIdx = 0;
                }
            }
        }
        index = nextIdx;
        wantPlay = true;
        startCurrent();
    }

    /**
     * Autoplay v12: cari lagu terkait lagu terakhir (artis yang sama),
     * buang yang sudah ada di antrean dan yang di-dislike, tempel ke
     * antrean lalu putar. Satu kali coba per habis antrean; kalau
     * search gagal atau hasilnya habis disaring, musik berhenti
     * (manual next tetap membungkus ke awal). Maksimal 20 lagu
     * autoplay per antrean buatan user, biar tidak jalan selamanya.
     */
    private void fetchAutoplay(final boolean manual) {
        final Track last = current();
        if (last == null) return;
        autoplayFetching = true;
        loading = true;
        loadStatus = "Mencari lagu berikutnya buat lu…";
        publish();
        String query = last.artist == null || last.artist.isEmpty()
                || last.artist.equals("Artis tidak diketahui")
                ? last.title : last.artist;
        Api.search(query, new Api.SearchCallback() {
            @Override
            public void onResult(List<Track> items) {
                main.post(() -> {
                    autoplayFetching = false;
                    loading = false;
                    java.util.Set<String> inQueue = new java.util.HashSet<>();
                    for (Track t : queue) inQueue.add(t.id);
                    java.util.Set<String> disliked = store.dislikedIds();
                    List<Track> fresh = new ArrayList<>();
                    for (Track t : items) {
                        if (!inQueue.contains(t.id) && !disliked.contains(t.id)) {
                            fresh.add(t);
                            inQueue.add(t.id);
                        }
                        if (fresh.size() >= 10) break;
                    }
                    if (fresh.isEmpty()) {
                        loadStatus = "";
                        if (manual) {
                            index = 0;
                            wantPlay = true;
                            startCurrent();
                        } else {
                            pause();
                            seekTo(0);
                            publish();
                        }
                        return;
                    }
                    int startAt = queue.size();
                    queue.addAll(fresh);
                    autoplayAdded += fresh.size();
                    index = startAt;
                    wantPlay = true;
                    startCurrent();
                });
            }

            @Override
            public void onError(String message) {
                main.post(() -> {
                    autoplayFetching = false;
                    loading = false;
                    loadStatus = "";
                    if (manual) {
                        index = 0;
                        wantPlay = true;
                        startCurrent();
                    } else {
                        pause();
                        seekTo(0);
                        publish();
                    }
                });
            }
        });
    }

    public void prev() {
        if (queue.isEmpty()) return;
        if (positionMs() > 3000) {
            seekTo(0);
            return;
        }
        index = index - 1 < 0 ? queue.size() - 1 : index - 1;
        wantPlay = true;
        startCurrent();
    }

    public void seekTo(int ms) {
        int target = Math.max(0, ms);
        resumePosMs = target;
        if (player != null && prepared) {
            try {
                player.seekTo(target);
            } catch (Exception ignored) {
            }
        }
        publish();
    }

    public void setShuffle(boolean on) {
        shuffle = on;
        publish();
    }

    public void cycleRepeat() {
        repeat = (repeat + 1) % 3;
        publish();
    }

    public void stopAll() {
        playToken++;
        streamGen++;
        wantPlay = false;
        loading = false;
        prepared = false;
        releasePlayer();
        session.setActive(false);
        stopForeground(true);
        stopSelf();
        notifyListener();
    }

    // ---------- inti streaming ----------

    private void startCurrent() {
        Track track = current();
        if (track == null) return;
        playToken++;
        attempt = 0;
        localMode = track.isLocal() && new File(track.localPath).isFile()
                && new File(track.localPath).length() > 0;
        hlsMode = !localMode;
        hlsAttempts = 0;
        warmCycles = 0;
        earlyEnds = 0;
        warming = false;
        probedCache = false;
        diagLines.clear();
        diagStartMs = System.currentTimeMillis();
        diagLastError = "";
        logDiag("mulai " + track.title);
        resumePosMs = 0;
        deadlineMs = System.currentTimeMillis() + PREPARE_BUDGET_MS;
        wantPlay = true;
        loading = true;
        prepared = false;
        loadPercent = -1;
        loadStatus = localMode ? "Memutar dari unduhan…" : "Memuat lagu…";
        loadError = "";
        lyricLines = new ArrayList<>();
        lyricTrackId = track.id;
        lyricLine = "";
        Lyrics.fetch(getCacheDir(), track, false, new Lyrics.Callback() {
            @Override
            public void onResult(Lyrics.Result result) {
                main.post(() -> {
                    if (track.id.equals(lyricTrackId) && result != null) {
                        lyricLines = result.lines == null
                                ? new ArrayList<>() : result.lines;
                        updateLyricLine();
                    }
                });
            }

            @Override
            public void onError(String message) {
                // Notifikasi tetap jalan tanpa lirik.
            }
        });
        store.pushHistory(track);
        store.recordPlay(track);
        loadCoverForNotification(track, playToken);
        // Lirik langsung diambil sekarang, jangan nunggu tab Lirik dibuka.
        Lyrics.prefetch(getCacheDir(), track);
        publish();
        tryStream(playToken);
    }

    /** Buat ExoPlayer sekali, pakai terus untuk semua lagu. */
    private ExoPlayer ensurePlayer() {
        if (player != null) return player;
        DefaultLoadControl loadControl = new DefaultLoadControl.Builder()
                .setBufferDurationsMs(15000, 50000, 2500, 5000)
                .build();
        ExoPlayer p = new ExoPlayer.Builder(getApplicationContext())
                .setLoadControl(loadControl)
                .build();
        p.setAudioAttributes(new AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                .build(), true);
        p.setWakeMode(C.WAKE_MODE_NETWORK);
        p.setPlaybackSpeed(playbackSpeed);
        p.addListener(new Player.Listener() {
            @Override
            public void onPlaybackStateChanged(int state) {
                onExoState(state);
            }

            @Override
            public void onPlayerError(PlaybackException error) {
                onExoError(error);
            }

            @Override
            public void onIsPlayingChanged(boolean isPlaying) {
                publish();
            }
        });
        player = p;
        return p;
    }

    private void onExoState(int state) {
        Track track = current();
        if (track == null || player == null) return;
        if (state == Player.STATE_BUFFERING) {
            if (!warming) {
                loading = true;
                if (loadStatus.isEmpty()) loadStatus = "Memuat lagu…";
                loadPercent = player.getBufferedPercentage();
                publish();
            }
        } else if (state == Player.STATE_READY) {
            long dur = player.getDuration();
            int expectedMs = track.durationSec() * 1000;
            // Stream cuma hitungan detik dari lagu menit-an = cache
            // server belum utuh. Jangan diputar, jangan menyerah:
            // panaskan cache server lalu streaming lagi otomatis.
            if (!localMode && expectedMs > 60000 && dur > 0 && dur != C.TIME_UNSET
                    && dur < expectedMs * 0.80) {
                player.setPlayWhenReady(false);
                prepared = false;
                if (hlsMode) {
                    onHlsError(playToken, "playlist lagu belum utuh");
                } else {
                    warmThenRetry(playToken, "Lagu belum utuh di server, menyiapkan…");
                }
                return;
            }
            prepared = true;
            loading = false;
            logDiag("READY " + (localMode ? "LOKAL" : hlsMode ? "HLS" : "FILE") + " dur=" + (dur / 1000) + "s");
            loadPercent = -1;
            loadStatus = "";
            loadError = "";
            attempt = 0;
            hlsAttempts = 0;
            publish();
            warmNext();
        } else if (state == Player.STATE_ENDED) {
            int pos = (int) Math.max(0, player.getCurrentPosition());
            int expectedMs = track.durationSec() * 1000;
            // Selesai jauh sebelum durasi lagu = stream putus di
            // tengah. Sambung lagi dari posisi terakhir, bukan
            // loncat lagu berikutnya.
            if (!localMode && wantPlay && expectedMs > 60000 && pos > 0
                    && pos < expectedMs * 0.85 && earlyEnds < MAX_ATTEMPTS) {
                earlyEnds++;
                resumePosMs = pos;
                deadlineMs = System.currentTimeMillis() + PREPARE_BUDGET_MS;
                attempt = 0;
                loading = true;
                loadStatus = "Memuat lagu… menyambung lagi";
                publish();
                tryStream(playToken);
                return;
            }
            if (!localMode && wantPlay && expectedMs > 60000 && pos > 0
                    && pos < expectedMs * 0.85) {
                resumePosMs = pos;
                if (hlsMode) {
                    onHlsError(playToken, "stream terputus");
                } else {
                    warmThenRetry(playToken, "Lagu belum utuh di server, menyiapkan…");
                }
                return;
            }
            resumePosMs = 0;
            next(false);
        }
    }

    private void onExoError(PlaybackException error) {
        diagLastError = errorDetail(error);
        logDiag("ERROR " + diagLastError + " mode=" + (hlsMode ? "HLS" : "FILE")
                + " att=" + (hlsMode ? hlsAttempts + 1 : attempt + 1));
        if (warming) return;
        // Ingat posisi terakhir biar sambungan lanjut dari situ.
        try {
            if (player != null && prepared) {
                int pos = (int) player.getCurrentPosition();
                if (pos > 0) resumePosMs = pos;
            }
        } catch (Exception ignored) {
        }
        prepared = false;
        int token = playToken;
        if (localMode) {
            loading = false;
            loadStatus = "";
            loadError = "File unduhan lagu ini rusak atau tidak terbaca. "
                    + "Hapus unduhannya di Pustaka, lalu unduh lagi.";
            if (player != null) player.setPlayWhenReady(false);
            publish();
            if (listener != null) listener.onError(loadError);
            return;
        }
        if (hlsMode) {
            onHlsError(token, describeError(error));
            return;
        }
        // Server balas 422 = lagu belum kecache. Panaskan SEKARANG
        // juga, jangan buang waktu retry streaming yang pasti gagal.
        if (isHttp422(error) && warmCycles == 0
                && System.currentTimeMillis() <= deadlineMs) {
            warmThenRetry(token, "Menyiapkan lagu di server…");
            return;
        }
        onStreamError(token, describeError(error));
    }

    private static boolean isHttp422(PlaybackException error) {
        Throwable t = error;
        while (t != null) {
            if (t instanceof HttpDataSource.InvalidResponseCodeException) {
                return ((HttpDataSource.InvalidResponseCodeException) t).responseCode == 422;
            }
            t = t.getCause();
        }
        return error.errorCode == PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS;
    }

    /** Kode error + HTTP status persisnya buat diagnostik. */
    private static String errorDetail(PlaybackException error) {
        StringBuilder sb = new StringBuilder();
        sb.append("kode ").append(error.errorCode);
        Throwable t = error;
        while (t != null) {
            if (t instanceof HttpDataSource.InvalidResponseCodeException) {
                sb.append(" HTTP ")
                        .append(((HttpDataSource.InvalidResponseCodeException) t).responseCode);
                break;
            }
            t = t.getCause();
        }
        String msg = error.getMessage();
        if (msg != null && !msg.isEmpty()) {
            if (msg.length() > 90) msg = msg.substring(0, 90);
            sb.append(" ").append(msg);
        }
        return sb.toString();
    }

    private static String describeError(PlaybackException error) {
        switch (error.errorCode) {
            case PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS:
                return "server menolak lagu ini";
            case PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED:
            case PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT:
                return "jaringan putus";
            case PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED:
            case PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED:
            case PlaybackException.ERROR_CODE_PARSING_MANIFEST_MALFORMED:
            case PlaybackException.ERROR_CODE_PARSING_MANIFEST_UNSUPPORTED:
            case PlaybackException.ERROR_CODE_DECODER_INIT_FAILED:
            case PlaybackException.ERROR_CODE_DECODING_FAILED:
            case PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED:
                return "format lagu tidak didukung";
            default:
                return "stream gagal dimuat";
        }
    }

    /** Satu percobaan streaming langsung ke URL ytstream. */
    private void tryStream(final int token) {
        Track track = current();
        if (track == null || token != playToken) return;
        prepared = false;
        loading = true;
        if (loadStatus.isEmpty()) loadStatus = "Memuat lagu…";
        final int gen = ++streamGen;
        try {
            ExoPlayer p = ensurePlayer();
            DefaultHttpDataSource.Factory http = new DefaultHttpDataSource.Factory()
                    .setUserAgent(Api.USER_AGENT)
                    .setConnectTimeoutMs(15000)
                    .setReadTimeoutMs(30000)
                    .setAllowCrossProtocolRedirects(true);
            MediaSource source;
            if (localMode) {
                source = new ProgressiveMediaSource.Factory(
                        new DefaultDataSource.Factory(getApplicationContext()))
                        .createMediaSource(MediaItem.fromUri(
                                Uri.fromFile(new File(track.localPath))));
            } else if (hlsMode) {
                MediaItem item = new MediaItem.Builder()
                        .setUri(Uri.parse(Api.hlsUrlAttempt(track, hlsAttempts)))
                        .setMimeType(MimeTypes.APPLICATION_M3U8)
                        .build();
                source = new HlsMediaSource.Factory(http)
                        .setAllowChunklessPreparation(true)
                        .createMediaSource(item);
            } else {
                source = new ProgressiveMediaSource.Factory(http)
                        .createMediaSource(MediaItem.fromUri(
                                Uri.parse(Api.streamUrl(track, attempt))));
            }
            logDiag("coba " + (localMode ? "LOKAL" : hlsMode ? "HLS" : "FILE")
                    + " att=" + (hlsMode ? hlsAttempts + 1 : attempt + 1));
            p.setMediaSource(source);
            if (resumePosMs > 0) p.seekTo(resumePosMs);
            p.setPlayWhenReady(wantPlay);
            p.prepare();
            // Watchdog: buffering yang diam kelamaan = percobaan gagal.
            main.postDelayed(() -> {
                if (token == playToken && gen == streamGen && loading && !prepared
                        && !warming) {
                    if (localMode) {
                        loading = false;
                        loadStatus = "";
                        loadError = "File unduhan lagu ini tidak terbaca. "
                                + "Hapus unduhannya di Pustaka, lalu unduh lagi.";
                        publish();
                    } else if (hlsMode) onHlsError(token, "server tidak menjawab");
                    else onStreamError(token, "server tidak menjawab");
                }
            }, PREPARE_TIMEOUT_MS);
            publish();
        } catch (Exception e) {
            if (localMode) {
                loading = false;
                loadStatus = "";
                loadError = "File unduhan lagu ini tidak terbaca.";
                publish();
            } else if (hlsMode) onHlsError(token, "stream gagal dimuat");
            else onStreamError(token, "stream gagal dimuat");
        }
    }

    /**
     * HLS gagal: coba lagi dengan playlist segar (URL segmen lama bisa
     * kedaluwarsa) sampai MAX_HLS_ATTEMPTS, sesudah itu jatuh ke jalur
     * cadangan file utuh. Posisi terakhir dipertahankan.
     */
    private void onHlsError(final int token, String reason) {
        if (token != playToken || warming) return;
        lastReason = reason;
        prepared = false;
        hlsAttempts++;
        // HLS gagal pertama: cek file kecache. Kalau ada, jalur
        // file satu permintaan jauh lebih pasti daripada retry
        // playlist. Kalau tidak ada, lanjut retry HLS seperti biasa.
        if (!probedCache && hlsAttempts == 1) {
            probedCache = true;
            Track track = current();
            if (track != null) {
                loading = true;
                loadStatus = "Memuat lagu…";
                publish();
                Api.probeCached(track, cached -> main.post(() -> {
                    if (token != playToken) return;
                    logDiag("probe cache=" + cached);
                    if (cached) {
                        hlsMode = false;
                        attempt = 0;
                        warmCycles = 0;
                        loadStatus = "Memuat lagu…";
                        publish();
                        tryStream(token);
                    } else {
                        retryHls(token);
                    }
                }));
                return;
            }
        }
        retryHls(token);
    }

    private void retryHls(final int token) {
        if (token != playToken || warming) return;
        if (hlsAttempts <= MAX_HLS_ATTEMPTS
                && System.currentTimeMillis() <= deadlineMs) {
            loading = true;
            loadError = "";
            loadStatus = "Memuat lagu… percobaan " + (hlsAttempts + 1)
                    + "/" + MAX_HLS_ATTEMPTS;
            publish();
            main.postDelayed(() -> {
                if (token == playToken) tryStream(token);
            }, Math.min(300L * hlsAttempts, 1500L));
            return;
        }
        // HLS gagal total: cadangan file utuh + pemanasan server.
        hlsMode = false;
        attempt = 0;
        warmCycles = 0;
        deadlineMs = System.currentTimeMillis() + PREPARE_BUDGET_MS;
        loading = true;
        loadStatus = "Memuat lagu…";
        publish();
        tryStream(token);
    }

    /**
     * Stream error: coba lagi otomatis sampai 8x dengan jeda bertambah
     * (600ms x percobaan, pola plugin user). Gagal pertama langsung
     * memanaskan cache server, sekali lagi di tengah kalau masih gagal.
     */
    private void onStreamError(final int token, String reason) {
        if (token != playToken || warming) return;
        lastReason = reason;
        prepared = false;
        attempt++;
        if (System.currentTimeMillis() > deadlineMs || attempt > MAX_ATTEMPTS) {
            failHonestly(token);
            return;
        }
        loading = true;
        loadError = "";
        if ((attempt == 1 && warmCycles == 0) || (attempt == 5 && warmCycles == 1)) {
            warmThenRetry(token, "Menyiapkan lagu di server…");
            return;
        }
        loadStatus = "Memuat lagu… mencoba lagi (" + attempt + "/" + MAX_ATTEMPTS + ")";
        publish();
        main.postDelayed(() -> {
            if (token == playToken) tryStream(token);
        }, 600L * attempt);
    }

    /** Panaskan cache server di latar, lalu streaming lagi. */
    private void warmThenRetry(final int token, String status) {
        Track track = current();
        if (track == null || token != playToken) return;
        if (warmCycles >= 2 || System.currentTimeMillis() > deadlineMs) {
            // Sudah dipanaskan berkali-kali tapi tetap belum utuh:
            // lanjutkan retry streaming biasa sampai batas percobaan.
            if (attempt >= MAX_ATTEMPTS) {
                failHonestly(token);
            } else {
                attempt++;
                loadStatus = "Memuat lagu… mencoba lagi (" + attempt + "/" + MAX_ATTEMPTS + ")";
                publish();
                main.postDelayed(() -> {
                    if (token == playToken) tryStream(token);
                }, 600L * attempt);
            }
            return;
        }
        warmCycles++;
        warming = true;
        loading = true;
        loadStatus = status;
        loadError = "";
        publish();
        Api.IO.execute(() -> {
            boolean ok = Api.warmCache(track, new Api.WarmCallback() {
                @Override
                public void onStatus(String s) {
                    main.post(() -> {
                        if (token != playToken) return;
                        loadStatus = s;
                        publish();
                    });
                }

                @Override
                public void onProgress(int percent) {
                    main.post(() -> {
                        if (token != playToken) return;
                        loadPercent = percent;
                        publish();
                    });
                }

                @Override
                public boolean isCancelled() {
                    return token != playToken;
                }
            }, deadlineMs);
            main.post(() -> {
                warming = false;
                if (token != playToken) return;
                loadStatus = "Memuat lagu…";
                loadPercent = -1;
                if (!ok && attempt >= MAX_ATTEMPTS) {
                    failHonestly(token);
                    return;
                }
                tryStream(token);
            });
        });
    }

    private void failHonestly(int token) {
        if (token != playToken) return;
        loading = false;
        prepared = false;
        loadStatus = "";
        loadPercent = -1;
        loadError = "Lagu belum bisa dimuat (" + lastReason
                + ") sesudah dicoba berkali-kali. Ketuk buat coba lagi.";
        if (player != null) player.setPlayWhenReady(false);
        publish();
        if (listener != null) listener.onError(loadError);
    }

    /** Hangatkan playlist HLS lagu berikutnya, tanpa unduh file ke HP. */
    private void warmNext() {
        if (queue.size() < 2 || shuffle) return;
        int nextIdx = index + 1;
        if (nextIdx >= queue.size()) {
            if (repeat == REPEAT_OFF) return;
            nextIdx = 0;
        }
        if (!queue.get(nextIdx).isLocal()) Api.warmNextQuietly(queue.get(nextIdx));
    }

    private void loadCoverForNotification(Track track, int token) {
        currentCover = null;
        Api.loadCoverPriority(track.coverSized(256), bmp -> {
            if (token == playToken && bmp != null) {
                currentCover = bmp;
                publish();
            }
        });
    }

    private void releasePlayer() {
        if (player != null) {
            try {
                player.stop();
            } catch (Exception ignored) {
            }
            player.release();
            player = null;
        }
    }

    // ---------- notifikasi + sesi ----------

    private void publish() {
        Track track = current();
        if (track == null) {
            notifyListener();
            return;
        }
        boolean playing = isPlaying();
        long pos = positionMs();
        long dur = durationMs();

        MediaMetadata.Builder meta = new MediaMetadata.Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE, track.title)
                .putString(MediaMetadata.METADATA_KEY_ARTIST, track.artist)
                .putString(MediaMetadata.METADATA_KEY_ALBUM, "Rido Music")
                .putLong(MediaMetadata.METADATA_KEY_DURATION, dur);
        if (currentCover != null) meta.putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, currentCover);
        session.setMetadata(meta.build());
        session.setPlaybackState(new PlaybackState.Builder()
                .setActions(PlaybackState.ACTION_PLAY | PlaybackState.ACTION_PAUSE
                        | PlaybackState.ACTION_SKIP_TO_NEXT | PlaybackState.ACTION_SKIP_TO_PREVIOUS
                        | PlaybackState.ACTION_SEEK_TO | PlaybackState.ACTION_STOP
                        | PlaybackState.ACTION_PLAY_PAUSE)
                .setState(loading ? PlaybackState.STATE_BUFFERING
                                : playing ? PlaybackState.STATE_PLAYING : PlaybackState.STATE_PAUSED,
                        pos, playing ? 1f : 0f)
                .build());

        Intent open = new Intent(this, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent openPi = PendingIntent.getActivity(this, 0, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        String status = loading
                ? (!loadStatus.isEmpty() ? loadStatus : "Memuat lagu…")
                : !loadError.isEmpty() ? loadError
                : !lyricLine.isEmpty() ? lyricLine : track.artist;

        Notification.Builder b = new Notification.Builder(this, CHANNEL)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(track.title)
                .setContentText(status)
                .setSubText(track.artist)
                .setContentIntent(openPi)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setOnlyAlertOnce(true)
                .addAction(action(android.R.drawable.ic_media_previous, "Sebelumnya", ACTION_PREV, 1))
                .addAction(action(playing ? android.R.drawable.ic_media_pause
                        : android.R.drawable.ic_media_play, playing ? "Jeda" : "Putar", ACTION_TOGGLE, 2))
                .addAction(action(android.R.drawable.ic_media_next, "Berikutnya", ACTION_NEXT, 3))
                .setStyle(new Notification.MediaStyle()
                        .setMediaSession(session.getSessionToken())
                        .setShowActionsInCompactView(0, 1, 2));
        if (currentCover != null) b.setLargeIcon(currentCover);
        if (Build.VERSION.SDK_INT >= 31) b.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE);

        try {
            startForeground(NOTIF_ID, b.build());
        } catch (Exception e) {
            NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) nm.notify(NOTIF_ID, b.build());
        }
        updateWidget(track, playing);
        notifyListener();
    }

    /** Perbarui baris lirik notifikasi hanya saat barisnya ganti. */
    private void updateLyricLine() {
        Track track = current();
        if (track == null || lyricLines.isEmpty()
                || !track.id.equals(lyricTrackId)) return;
        int pos = positionMs();
        String line = "";
        for (Lyrics.Line l : lyricLines) {
            if (l.timeMs <= pos) line = l.text;
            else break;
        }
        if (line != null && !line.equals(lyricLine)) {
            lyricLine = line;
            publish();
        }
    }

    /** Keadaan buat widget layar utama, hanya saat berubah. */
    private void updateWidget(Track track, boolean playing) {
        String key = (track == null ? "" : track.id + "|" + track.title)
                + "|" + playing + "|" + loading;
        if (key.equals(lastWidgetKey)) return;
        lastWidgetKey = key;
        try {
            getSharedPreferences("rido_music", MODE_PRIVATE).edit()
                    .putString("widget_title",
                            track == null ? "Rido Music" : track.title)
                    .putString("widget_artist",
                            track == null ? "Ketuk buat buka" : track.artist)
                    .putBoolean("widget_playing", playing)
                    .apply();
            Intent update = new Intent(this, RidoWidgetProvider.class);
            update.setAction(android.appwidget.AppWidgetManager
                    .ACTION_APPWIDGET_UPDATE);
            sendBroadcast(update);
        } catch (Exception ignored) {
        }
    }

    private Notification.Action action(int icon, String label, String act, int req) {
        Intent i = new Intent(this, PlayerService.class).setAction(act);
        PendingIntent pi = PendingIntent.getService(this, req, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Action.Builder(icon, label, pi).build();
    }

    private void notifyListener() {
        if (listener != null) listener.onStateChanged();
    }

    @Override
    public void onDestroy() {
        main.removeCallbacks(lyricTick);
        playToken++;
        streamGen++;
        releasePlayer();
        if (session != null) session.release();
        super.onDestroy();
    }
}
