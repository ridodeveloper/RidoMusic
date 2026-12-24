package com.rido.music;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.text.Editable;
import android.text.TextUtils;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextWatcher;
import android.text.style.ForegroundColorSpan;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.WindowInsets;
import android.view.animation.DecelerateInterpolator;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Rido Music v13.0: disamakan YouTube Music. Hitam pekat tenang,
 * cover dan artwork original jadi warna, satu aksen amber, logo R.
 * Navigasi Beranda/Sampel/Jelajahi/Pustaka, Cari layar penuh dari
 * ikon kaca pembesar, Lagi trend dipin di Beranda, Charts, Mix,
 * Podcast, unduh offline opsional, widget dan shortcut ikon.
 * Kode orisinal, native, tanpa WebView. Streaming HLS lagu biasa
 * tidak diubah; lagu terunduh diputar dari file lokal.
 */
public class MainActivity extends Activity implements PlayerService.Listener {
    private static final int BG = 0xFF0F0F0F;
    private static final int SURFACE = 0xFF1A1A1A;
    private static final int SURFACE2 = 0xFF212121;
    private static final int PILL = 0xFF2E2E2E;
    private static final int HAIRLINE = 0xFF2A2A2A;
    private static final int TEXT = 0xFFFFFFFF;
    private static final int MUTED = 0xFFB3B3B3;
    private static final int FAINT = 0xFF8A8A8A;
    private static final int ACCENT = 0xFFE8B44A;
    private static final int DANGER = 0xFFFF8A7A;
    private static final int LYRIC_ACTIVE_SP = 26;
    private static final int LYRIC_SP = 19;
    private static final DecelerateInterpolator EASE = new DecelerateInterpolator(1.6f);

    private static final String[][] MOODS = {
            {"Semua", "lagu indonesia terpopuler"},
            {"Santai", "lagu santai indonesia akustik"},
            {"Semangat", "lagu semangat indonesia"},
            {"Galau", "lagu galau indonesia"},
            {"Fokus", "musik instrumental fokus belajar"},
            {"Dangdut", "dangdut koplo terbaru"},
            {"Pop Indonesia", "pop indonesia hits"},
            {"Rock", "rock terbaik indonesia"},
    };
    // Varian query tiap suasana (urutan sama dengan MOODS). Tiap
    // refresh dipilih acak dua varian, digabung, lalu diacak urutannya,
    // jadi Galau tetap galau dan Semangat tetap semangat, tapi lagunya
    // ganti-ganti dan tidak membosankan.
    private static final String[][] MOOD_VARIANTS = {
            {"lagu indonesia terpopuler", "lagu indonesia hits terbaru",
             "top lagu indonesia", "lagu indonesia viral terbaru",
             "playlist lagu indonesia populer", "lagu hits indonesia 2026"},
            {"lagu santai indonesia akustik", "lagu akustik indonesia santai",
             "lagu santai buat sore hari", "lagu chill indonesia akustik",
             "lagu santai cafe indonesia", "lagu mellow santai indonesia"},
            {"lagu semangat indonesia", "lagu semangat pagi indonesia",
             "lagu motivasi indonesia semangat", "lagu ceria indonesia upbeat",
             "lagu penyemangat kerja indonesia", "lagu semangat olahraga indonesia"},
            {"lagu galau indonesia", "lagu sedih indonesia patah hati",
             "lagu galau akustik malam", "lagu mellow pop indonesia",
             "lagu galau indonesia terbaru", "lagu sedih pop indonesia patah hati"},
            {"musik instrumental fokus belajar", "musik fokus kerja instrumental",
             "lofi instrumental fokus", "musik piano instrumental santai fokus",
             "deep work music instrumental", "musik instrumental belajar tenang"},
            {"dangdut koplo terbaru", "dangdut koplo hits terbaru",
             "lagu dangdut terbaru viral", "dangdut koplo santai terbaru",
             "lagu dangdut indonesia populer", "koplo terbaru paling enak"},
            {"pop indonesia hits", "lagu pop indonesia terbaru",
             "pop indonesia terpopuler", "lagu pop hits indonesia viral",
             "playlist pop indonesia", "lagu pop indonesia enak didengar"},
            {"rock terbaik indonesia", "rock legendaris indonesia",
             "lagu rock indonesia hits", "rock indonesia terpopuler",
             "lagu rock barat legendaris", "playlist rock terbaik"},
    };
    // Rak Beranda beragam, tiap rak query sendiri. Semua query ini
    // terverifikasi terisi 12 lagu di /api/music pada 2026-12-24.
    // Bukan cuma trending yang itu-itu saja.
    private static final String[][] SHELVES = {
            {"Trending Indonesia", "lagu indonesia terpopuler"},
            {"Rilis baru", "lagu indonesia terbaru"},
            {"Indonesia hits", "pop indonesia hits"},
            {"Galau buat malam ini", "lagu galau indonesia terbaru"},
            {"Semangat pagi", "lagu semangat indonesia"},
            {"Akustik santai", "lagu akustik indonesia santai"},
            {"Dangdut koplo", "dangdut koplo terbaru"},
            {"Barat hits", "lagu barat hits terbaru"},
            {"K-Pop", "kpop hits terbaru"},
            {"Religi", "sholawat merdu"},
            {"Nostalgia 2000an", "lagu nostalgia 2000an indonesia"},
            {"Rock legendaris", "rock legendaris indonesia"},
    };
    private static final String[] POPULAR = {
            "lagu indonesia terpopuler", "dangdut koplo terbaru", "Avenged Sevenfold",
            "lagu galau indonesia", "sholawat merdu", "pop indonesia hits",
            "rock legendaris", "lagu santai akustik",
    };

    private static final String[] POPULAR_ARTISTS = {
            "Tulus", "Mahalini", "Bernadya", "Hindia", "Sal Priadi",
            "Nadhif Basalamah", "Lyodra", "Tiara Andini", "Raisa",
            "Dewa 19", "Noah", "Sheila On 7",
    };

    private Store store;
    private Auth auth;
    private TextView avatarView;
    private FrameLayout authOverlay;
    private LinearLayout authBody;
    private boolean authRegisterMode = false;
    private long lastSyncAt = 0;
    private PlayerService service;
    private boolean bound = false;

    private String tab = "beranda"; // beranda | sampel | jelajahi | pustaka
    private String libFilter = "semua"; // semua|playlist|artis|album|favorit|riwayat
    private String libSort = "terbaru"; // terbaru | az
    private String searchFilter = "semua"; // semua | lagu | artis | album
    private boolean exploreLoaded = false;
    private final Map<String, List<Track>> shelfCache = new HashMap<>();
    private final Set<String> shelfSeen = new java.util.HashSet<>();
    private final Map<String, TextView> rowTitles = new HashMap<>();
    private int searchToken = 0;
    private int moodToken = 0;
    private final java.util.Random moodRandom = new java.util.Random();
    private final Map<String, Set<String>> lastMoodIds = new HashMap<>();
    private String lastSearchQuery = "";

    private FrameLayout rootView;
    private TextView snackView;
    private final Runnable snackDismiss = () -> {
        if (snackView != null) {
            snackView.animate().alpha(0f).translationY(-dp(12)).setDuration(200)
                    .setInterpolator(EASE)
                    .withEndAction(() -> snackView.setVisibility(View.GONE)).start();
        }
    };
    private FrameLayout contentFrame;
    private View homeView;
    private View samplesView;
    private View exploreView;
    private View searchView;
    private View libraryView;
    private FrameLayout searchOverlay;
    private boolean keyboardVisible = false;
    private boolean suppressSuggestions = false;
    private final Set<String> downloadingIds = new java.util.HashSet<>();
    private LinearLayout trendingBox;
    private LinearLayout extraHomeBox;
    // Sampel
    private final List<Track> samples = new ArrayList<>();
    private int sampleIndex = 0;
    private boolean samplesLoaded = false;
    private ImageView sampleCover;
    private TextView sampleTitle;
    private TextView sampleArtist;
    private TextView sampleStatus;
    private IconView samplePlay;
    private IconView sampleFav;
    private LinearLayout exploreBody;
    // Overlay detail (artis/album/playlist/pengaturan/statistik)
    // dengan tumpukan halaman, tombol kembali mundur selangkah.
    private FrameLayout detailOverlay;
    private LinearLayout detailBody;
    private final java.util.ArrayDeque<Runnable> detailStack =
            new java.util.ArrayDeque<>();
    private LinearLayout homeCol;
    private LinearLayout personalBox;
    private LinearLayout quickBox;
    private LinearLayout shelvesBox;
    private LinearLayout historyShelfBox;
    private final List<TextView> moodChips = new ArrayList<>();
    private String activeMood = MOODS[0][1];

    private EditText searchInput;
    private IconView searchClear;
    private LinearLayout searchBody;
    private final List<TextView> searchChips = new ArrayList<>();
    private String searchBaseQuery = "";

    private LinearLayout libraryBody;
    private final List<TextView> libChips = new ArrayList<>();

    private FrameLayout bottomNav;
    private View navPill;
    private final List<View[]> navItems = new ArrayList<>(); // icon, label
    private ScrollView homeScroll;
    private float pullStartY = -1;
    private boolean pullTriggered = false;

    private FrameLayout miniWrap;
    private FxView miniEq;
    private String miniShownFor = "";
    private ImageView miniCover;
    private TextView miniTitle;
    private TextView miniArtist;
    private IconView miniPlay;
    private ProgressBar miniProgress;

    private FrameLayout playerOverlay;
    private ImageView playerBg;
    private FrameLayout coverWrap;
    private FxView bufferRing;
    private ImageView bigCover;
    private ImageView coverBack;
    private int coverDir = 1;
    private int lastQueueIndex = -1;
    private int bgTopColor = BG;
    private boolean lastPlayingShown = false;
    private View shuffleDot;
    private View repeatDot;
    private View sheetIndicator;
    private LinearLayout sheetTabsRow;
    private TextView playerTitle;
    private TextView playerArtist;
    private TextView playerStatus;
    private TextView playerDiag;
    private SeekBar seekBar;
    private TextView timeNow;
    private TextView timeTotal;
    private IconView btnPlay;
    private IconView btnShuffle;
    private IconView btnRepeat;
    private IconView btnFav;
    private IconView btnEnqueue;
    private TextView repeatBadge;
    private TextView tabQueue;
    private TextView tabLyrics;
    private FrameLayout sheetFrame;
    private ScrollView sheetScroll;
    private LinearLayout queueBox;
    private LinearLayout lyricsBox;
    private LinearLayout lyricsLinesBox;
    private TextView lyricsStatus;
    private TextView lyricsRetry;
    private String sheetTab = "berikutnya";
    private String lyricsForId = "";
    private Lyrics.Result lyricsResult;
    private boolean lyricsLoading = false;
    private boolean lyricsFailed = false;
    private final List<TextView> lyricLineViews = new ArrayList<>();
    private int activeLyricIdx = -1;
    private long lastLyricsManualScroll = 0;
    private boolean seeking = false;
    private String coverShownFor = "";
    private String queueShownFor = "";
    private Bitmap placeholderBmp;
    private ImageView lyricsArt;
    // Lirik layar penuh karaoke ala video contoh user.
    private FrameLayout lyricsFullOverlay;
    private ImageView lyricsFullBg;
    private View lyricsFullTint;
    private ScrollView lyricsFullScroll;
    private LinearLayout lyricsFullLines;
    private TextView lyricsFullStatus;
    private final List<TextView> fullLyricLineViews = new ArrayList<>();
    private ImageView lyricsCardCover;
    private TextView lyricsCardTitle;
    private TextView lyricsCardArtist;
    private SeekBar lyricsCardSeek;
    private TextView lyricsCardNow;
    private TextView lyricsCardLeft;
    private IconView lyricsCardPlay;
    private int lyricsBgColor = 0xFF141414;
    private long lastFullLyricsManualScroll = 0;
    private boolean lyricsSeeking = false;
    private final Handler karaokeHandler = new Handler(Looper.getMainLooper());
    private final Runnable karaokeTick = new Runnable() {
        @Override
        public void run() {
            boolean fullOpen = lyricsFullOverlay != null
                    && lyricsFullOverlay.getVisibility() == View.VISIBLE;
            boolean sheetOpen = sheetFrame != null
                    && sheetFrame.getVisibility() == View.VISIBLE
                    && sheetTab.equals("lirik");
            if (!fullOpen && !sheetOpen) return;
            updateLyricsHighlight(false);
            updateKaraokeSpans();
            updateLyricsCardProgress();
            if (service != null && service.isPlaying()) {
                karaokeHandler.postDelayed(this, 60);
            }
        }
    };

    private final Handler ticker = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            refreshProgress();
            ticker.postDelayed(this, 250);
        }
    };

    private final ServiceConnection connection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder binder) {
            service = ((PlayerService.LocalBinder) binder).service();
            service.setListener(MainActivity.this);
            bound = true;
            refreshAll();
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            bound = false;
            service = null;
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        store = new Store(this);
        auth = new Auth(this);
        setContentView(buildRoot());
        showSplash();
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 7);
        }
        Intent svc = new Intent(this, PlayerService.class);
        startService(svc);
        bindService(svc, connection, Context.BIND_AUTO_CREATE);
        loadHome();
        handleAuthIntent(getIntent());
        handleOpenIntent(getIntent());
        if (auth.loggedIn()) {
            auth.me(new Auth.Callback() {
                @Override
                public void onOk(String n, String e, String pr,
                                 List<Track> fav, List<Track> hist) {
                    runOnUiThread(() -> syncSoon());
                }
                @Override
                public void onError(String message) {
                    // Sesi kedaluwarsa/ditolak: bersihkan lokal, tetap tamu.
                    runOnUiThread(() -> {
                        auth.clearLocal();
                        refreshAccountCard();
                    });
                }
            });
        }
        refreshAccountCard();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleAuthIntent(intent);
        handleOpenIntent(intent);
    }

    /** Shortcut ikon: Cari, Lagi trend, Radio. */
    private void handleOpenIntent(Intent intent) {
        if (intent == null) return;
        String open = intent.getStringExtra("buka");
        if (open == null || open.isEmpty()) return;
        intent.removeExtra("buka");
        // Tunggu root dan splash siap, lalu buka layar tujuannya.
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            if (open.equals("cari")) {
                openSearch();
            } else if (open.equals("trend")) {
                switchTab("jelajahi");
                openCharts();
            } else if (open.equals("radio")) {
                toast("Membuat radio dari lagu yang lagi trend…");
                cachedSearch("lagu indonesia viral trending terbaru",
                        new Api.SearchCallback() {
                            @Override
                            public void onResult(List<Track> items) {
                                if (!items.isEmpty()) startRadio(items.get(0));
                                else toast("Radio belum ketemu lagunya.");
                            }

                            @Override
                            public void onError(String message) {
                                toast("Radio gagal dibuat: " + message);
                            }
                        });
            }
        }, 450);
    }

    @Override
    protected void onResume() {
        super.onResume();
        FxView.setGlobalPaused(false);
        ticker.post(tick);
        startKaraokeTicker();
        if (service != null) refreshAll();
    }

    @Override
    protected void onPause() {
        FxView.setGlobalPaused(true);
        ticker.removeCallbacks(tick);
        karaokeHandler.removeCallbacks(karaokeTick);
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (service != null) service.setListener(null);
        if (bound) unbindService(connection);
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        if (lyricsFullOverlay != null
                && lyricsFullOverlay.getVisibility() == View.VISIBLE) {
            closeLyricsFull();
        } else if (authOverlay != null && authOverlay.getVisibility() == View.VISIBLE) {
            closeAuth();
        } else if (playerOverlay.getVisibility() == View.VISIBLE) {
            hidePlayer();
        } else if (searchOverlay != null
                && searchOverlay.getVisibility() == View.VISIBLE
                && (detailOverlay == null
                        || detailOverlay.getVisibility() != View.VISIBLE)) {
            closeSearch();
        } else if (detailOverlay != null
                && detailOverlay.getVisibility() == View.VISIBLE) {
            popDetail();
        } else if (!tab.equals("beranda")) {
            switchTab("beranda");
        } else {
            super.onBackPressed();
        }
    }

    // ================= kerangka =================

    private View buildRoot() {
        FrameLayout root = new FrameLayout(this);
        rootView = root;
        root.setBackgroundColor(BG);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        root.addView(col, new FrameLayout.LayoutParams(-1, -1));

        contentFrame = new FrameLayout(this);
        col.addView(contentFrame, new LinearLayout.LayoutParams(-1, 0, 1f));

        homeView = buildHome();
        samplesView = buildSamples();
        exploreView = buildExplore();
        searchView = buildSearch();
        libraryView = buildLibrary();
        contentFrame.addView(homeView, new FrameLayout.LayoutParams(-1, -1));
        contentFrame.addView(samplesView, new FrameLayout.LayoutParams(-1, -1));
        contentFrame.addView(exploreView, new FrameLayout.LayoutParams(-1, -1));
        contentFrame.addView(libraryView, new FrameLayout.LayoutParams(-1, -1));
        samplesView.setVisibility(View.GONE);
        exploreView.setVisibility(View.GONE);
        libraryView.setVisibility(View.GONE);

        miniWrap = buildMiniPlayer();
        miniWrap.setVisibility(View.GONE);
        col.addView(miniWrap);

        bottomNav = buildBottomNav();
        col.addView(bottomNav);

        // Cari layar penuh di atas tab, di bawah halaman detail dan
        // player, dibuka dari ikon kaca pembesar di bar atas.
        searchOverlay = new FrameLayout(this);
        searchOverlay.setBackgroundColor(BG);
        searchOverlay.addView(searchView, new FrameLayout.LayoutParams(-1, -1));
        searchOverlay.setVisibility(View.GONE);
        root.addView(searchOverlay, new FrameLayout.LayoutParams(-1, -1));

        detailOverlay = buildDetailOverlay();
        detailOverlay.setVisibility(View.GONE);
        root.addView(detailOverlay, new FrameLayout.LayoutParams(-1, -1));

        playerOverlay = buildPlayerOverlay();
        playerOverlay.setVisibility(View.GONE);
        root.addView(playerOverlay, new FrameLayout.LayoutParams(-1, -1));

        lyricsFullOverlay = buildLyricsFullOverlay();
        lyricsFullOverlay.setVisibility(View.GONE);
        root.addView(lyricsFullOverlay, new FrameLayout.LayoutParams(-1, -1));

        // Snackbar sendiri di atas, tidak pernah menutupi kontrol
        // player atau tombol mana pun di bagian bawah layar.
        snackView = text("", 14, TEXT, false);
        snackView.setGravity(Gravity.CENTER);
        snackView.setPadding(dp(20), dp(12), dp(20), dp(12));
        snackView.setBackground(roundedStroke(0xFF262626, 12));
        snackView.setElevation(dp(8));
        snackView.setVisibility(View.GONE);
        FrameLayout.LayoutParams snackLp = new FrameLayout.LayoutParams(-2, -2);
        snackLp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        snackLp.topMargin = dp(56);
        snackLp.leftMargin = dp(24);
        snackLp.rightMargin = dp(24);
        root.addView(snackView, snackLp);
        installKeyboardWatcher(root);
        return root;
    }

    private void switchTab(String next) {
        if (tab.equals(next)) return;
        String[] order = {"beranda", "sampel", "jelajahi", "pustaka"};
        int dir = java.util.Arrays.asList(order).indexOf(next)
                > java.util.Arrays.asList(order).indexOf(tab) ? 1 : -1;
        tab = next;
        homeView.setVisibility(tab.equals("beranda") ? View.VISIBLE : View.GONE);
        samplesView.setVisibility(tab.equals("sampel") ? View.VISIBLE : View.GONE);
        exploreView.setVisibility(tab.equals("jelajahi") ? View.VISIBLE : View.GONE);
        libraryView.setVisibility(tab.equals("pustaka") ? View.VISIBLE : View.GONE);
        View shown = tab.equals("beranda") ? homeView
                : tab.equals("sampel") ? samplesView
                : tab.equals("jelajahi") ? exploreView : libraryView;
        shown.setAlpha(0f);
        shown.setTranslationX(dir * dp(16));
        shown.animate().alpha(1f).translationX(0f)
                .setDuration(220).setInterpolator(EASE).start();
        paintNav();
        if (tab.equals("pustaka")) renderLibrary();
        if (tab.equals("sampel") && !samplesLoaded) loadSamples();
        if (tab.equals("sampel")) updateSamplesUi();
        if (tab.equals("jelajahi") && !exploreLoaded) loadExplore();
        if (tab.equals("beranda")) {
            renderHistoryShelf();
            renderPersonalShelves();
        }
    }

    private FrameLayout buildBottomNav() {
        FrameLayout wrap = new FrameLayout(this);
        wrap.setBackgroundColor(0xFF141414);
        View hairline = new View(this);
        hairline.setBackgroundColor(HAIRLINE);
        wrap.addView(hairline, new FrameLayout.LayoutParams(-1, Math.max(1, dp(1) / 2)));
        // Indikator pil tunggal yang bergeser mulus antar tab.
        navPill = new View(this);
        navPill.setBackground(rounded(PILL, 16));
        FrameLayout.LayoutParams pillLp = new FrameLayout.LayoutParams(dp(56), dp(32));
        pillLp.topMargin = dp(8);
        wrap.addView(navPill, pillLp);

        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setPadding(dp(8), dp(8), dp(8), dp(12));
        String[][] defs = {
                {"beranda", "Beranda"}, {"sampel", "Sampel"},
                {"jelajahi", "Jelajahi"}, {"pustaka", "Pustaka"},
        };
        int[] icons = {IconView.HOME, IconView.SAMPLE,
                IconView.COMPASS, IconView.LIBRARY};
        for (int i = 0; i < defs.length; i++) {
            final String key = defs[i][0];
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER_HORIZONTAL);
            FrameLayout iconWrap = new FrameLayout(this);
            IconView icon = new IconView(this, icons[i]);
            FrameLayout.LayoutParams iconLp = new FrameLayout.LayoutParams(dp(24), dp(24));
            iconLp.gravity = Gravity.CENTER;
            iconWrap.addView(icon, iconLp);
            item.addView(iconWrap, new LinearLayout.LayoutParams(-1, dp(32)));
            TextView label = text(defs[i][1], 12, MUTED, false);
            label.setGravity(Gravity.CENTER);
            item.addView(label);
            item.setOnClickListener(v -> switchTab(key));
            pressable(item);
            nav.addView(item, new LinearLayout.LayoutParams(0, -2, 1f));
            navItems.add(new View[]{icon, label});
            item.setTag(key);
        }
        wrap.addView(nav, new FrameLayout.LayoutParams(-1, -2));
        wrap.post(() -> moveNavPill(false));
        paintNav();
        return wrap;
    }

    private void moveNavPill(boolean animate) {
        if (bottomNav == null || navPill == null) return;
        int w = bottomNav.getWidth();
        if (w <= 0) {
            bottomNav.post(() -> moveNavPill(animate));
            return;
        }
        String[] keys = {"beranda", "sampel", "jelajahi", "pustaka"};
        int idx = java.util.Arrays.asList(keys).indexOf(tab);
        float itemW = (w - dp(16)) / 4f;
        float targetX = dp(8) + idx * itemW + (itemW - dp(56)) / 2f;
        if (animate) {
            navPill.animate().translationX(targetX).setDuration(260)
                    .setInterpolator(EASE).start();
        } else {
            navPill.setTranslationX(targetX);
        }
    }

    private void paintNav() {
        String[] keys = {"beranda", "sampel", "jelajahi", "pustaka"};
        for (int i = 0; i < navItems.size(); i++) {
            boolean active = tab.equals(keys[i]);
            View[] parts = navItems.get(i);
            ((IconView) parts[0]).setColor(active ? TEXT : MUTED);
            ((TextView) parts[1]).setTextColor(active ? TEXT : MUTED);
            ((TextView) parts[1]).setTypeface(active ? Assets.bold(this) : Assets.regular(this));
        }
        moveNavPill(true);
    }

    // ================= beranda =================

    private View buildHome() {
        ScrollView scroll = new ScrollView(this);
        homeScroll = scroll;
        scroll.setOnTouchListener((v, e) -> {
            if (scroll.getScrollY() == 0 && e.getAction() == MotionEvent.ACTION_DOWN) {
                pullStartY = e.getY();
                pullTriggered = false;
            } else if (pullStartY >= 0 && e.getAction() == MotionEvent.ACTION_MOVE
                    && scroll.getScrollY() == 0 && !pullTriggered
                    && e.getY() - pullStartY > dp(152)) {
                pullTriggered = true;
                toast("Memuat ulang Beranda…");
                shelfCache.clear();
                loadHome();
            } else if (e.getAction() == MotionEvent.ACTION_UP
                    || e.getAction() == MotionEvent.ACTION_CANCEL) {
                pullStartY = -1;
            }
            return false;
        });
        scroll.setVerticalScrollBarEnabled(false);
        homeCol = new LinearLayout(this);
        homeCol.setOrientation(LinearLayout.VERTICAL);
        homeCol.setPadding(0, 0, 0, dp(24));
        scroll.addView(homeCol);

        // Bar atas: logo + nama kiri, cari + avatar kanan
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(dp(16), dp(16), dp(12), dp(8));
        IconView logo = new IconView(this, IconView.LOGO);
        logo.setColor(TEXT);
        logo.setBackground(rounded(BG, 10));
        logo.setClickable(false);
        logo.setContentDescription("Logo Rido Music");
        top.addView(logo, new LinearLayout.LayoutParams(dp(40), dp(40)));
        LinearLayout nameCol = new LinearLayout(this);
        nameCol.setOrientation(LinearLayout.VERTICAL);
        TextView name = text("Rido Music", 22, TEXT, true);
        name.setTypeface(Assets.extrabold(this));
        nameCol.addView(name);
        nameCol.addView(text("Protect by Rido", 12, MUTED, false));
        LinearLayout.LayoutParams nameLp = new LinearLayout.LayoutParams(0, -2, 1f);
        nameLp.leftMargin = dp(12);
        top.addView(nameCol, nameLp);
        IconView searchIcon = new IconView(this, IconView.SEARCH);
        searchIcon.setColor(TEXT);
        searchIcon.setContentDescription("Cari");
        searchIcon.setOnClickListener(v -> openSearch());
        top.addView(searchIcon, new LinearLayout.LayoutParams(dp(44), dp(44)));
        IconView gearIcon = new IconView(this, IconView.GEAR);
        gearIcon.setColor(TEXT);
        gearIcon.setContentDescription("Pengaturan");
        gearIcon.setOnClickListener(v -> openSettings());
        pressable(gearIcon);
        top.addView(gearIcon, new LinearLayout.LayoutParams(dp(44), dp(44)));
        TextView avatar = text("R", 16, TEXT, true);
        avatarView = avatar;
        avatar.setGravity(Gravity.CENTER);
        avatar.setBackground(circle(SURFACE2));
        avatar.setContentDescription("Akun");
        avatar.setOnClickListener(v -> openAuth());
        pressable(avatar);
        LinearLayout.LayoutParams avLp = new LinearLayout.LayoutParams(dp(36), dp(36));
        avLp.leftMargin = dp(4);
        top.addView(avatar, avLp);
        homeCol.addView(top);

        // Chip suasana
        HorizontalScrollView chipScroll = new HorizontalScrollView(this);
        chipScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout chips = new LinearLayout(this);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        chips.setPadding(dp(16), dp(8), dp(16), dp(4));
        for (String[] mood : MOODS) {
            TextView c = text(mood[0], 14, TEXT, false);
            c.setPadding(dp(16), dp(8), dp(16), dp(8));
            c.setTag(mood[1]);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.rightMargin = dp(8);
            c.setOnClickListener(v -> {
                activeMood = mood[1];
                paintMoods();
                loadQuickPicks();
            });
            pressable(c);
            chips.addView(c, lp);
            moodChips.add(c);
        }
        chipScroll.addView(chips);
        homeCol.addView(chipScroll);
        paintMoods();

        // Kartu suasana berartwork original, ketuk langsung memuat
        // pilihan cepat suasana itu.
        homeCol.addView(moodArtworkRow());

        // Pilihan cepat
        homeCol.addView(sectionTitle("Pilihan cepat", ""));
        quickBox = new LinearLayout(this);
        quickBox.setOrientation(LinearLayout.VERTICAL);
        homeCol.addView(quickBox);

        // Lagi trend dipin di sini, tidak ikut keacak ke bawah.
        trendingBox = new LinearLayout(this);
        trendingBox.setOrientation(LinearLayout.VERTICAL);
        homeCol.addView(trendingBox);

        // Dengarkan lagi (riwayat)
        historyShelfBox = new LinearLayout(this);
        historyShelfBox.setOrientation(LinearLayout.VERTICAL);
        homeCol.addView(historyShelfBox);

        // Rak personal: Campuran buat lu, Sering diputar,
        // Favorit terlupakan. Rak kosong disembunyikan.
        personalBox = new LinearLayout(this);
        personalBox.setOrientation(LinearLayout.VERTICAL);
        homeCol.addView(personalBox);

        // Mix, rilis baru, album rekomendasi, artis buat lu, podcast.
        extraHomeBox = new LinearLayout(this);
        extraHomeBox.setOrientation(LinearLayout.VERTICAL);
        homeCol.addView(extraHomeBox);

        // Rak kategori suasana, urutannya keacak tiap refresh.
        shelvesBox = new LinearLayout(this);
        shelvesBox.setOrientation(LinearLayout.VERTICAL);
        homeCol.addView(shelvesBox);
        return scroll;
    }

    private static final String[] MOOD_ART = {
            "mood_semua.jpg", "mood_santai.jpg", "mood_semangat.jpg",
            "mood_galau.jpg", "mood_fokus.jpg", "mood_dangdut.jpg",
            "mood_pop.jpg", "mood_rock.jpg",
    };

    private ImageView artworkView(String file, int radiusDp) {
        ImageView iv = new ImageView(this);
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        iv.setBackground(rounded(SURFACE, radiusDp));
        iv.setClipToOutline(true);
        iv.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
        Bitmap bmp = Assets.bitmap(this, file);
        if (bmp != null) iv.setImageBitmap(bmp);
        return iv;
    }

    private View moodArtworkRow() {
        HorizontalScrollView scroll = new HorizontalScrollView(this);
        scroll.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(dp(16), dp(12), dp(8), dp(4));
        for (int i = 0; i < MOODS.length; i++) {
            final int idx = i;
            FrameLayout card = new FrameLayout(this);
            card.addView(artworkView(MOOD_ART[i], 16),
                    new FrameLayout.LayoutParams(-1, -1));
            LinearLayout labelCol = new LinearLayout(this);
            labelCol.setOrientation(LinearLayout.VERTICAL);
            labelCol.setGravity(Gravity.BOTTOM);
            labelCol.setPadding(dp(16), dp(16), dp(16), dp(14));
            TextView label = text(MOODS[i][0], 19, TEXT, true);
            label.setTypeface(Assets.extrabold(this));
            labelCol.addView(label);
            labelCol.addView(text("Putar suasana ini", 12, 0xFFD8D8D8, false));
            card.addView(labelCol, new FrameLayout.LayoutParams(-1, -1));
            card.setContentDescription("Suasana " + MOODS[i][0]);
            card.setOnClickListener(v -> {
                activeMood = MOODS[idx][1];
                paintMoods();
                loadQuickPicks();
                if (homeScroll != null) homeScroll.smoothScrollTo(0, dp(220));
            });
            pressable(card);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(248), dp(148));
            lp.rightMargin = dp(12);
            row.addView(card, lp);
            animateIn(card, i);
        }
        scroll.addView(row);
        return scroll;
    }

    /** Masuk sekali dengan stagger sangat halus, bukan looping. */
    private void animateIn(View v, int index) {
        v.setAlpha(0f);
        v.setTranslationY(dp(12));
        v.animate().alpha(1f).translationY(0f)
                .setStartDelay(Math.min(index, 8) * 35L)
                .setDuration(300).setInterpolator(EASE).start();
    }

    private void paintMoods() {
        for (TextView c : moodChips) {
            boolean active = activeMood.equals(c.getTag());
            c.setBackground(rounded(active ? TEXT : SURFACE2, 8));
            c.setTextColor(active ? Color.BLACK : TEXT);
        }
    }

    private View sectionTitle(String title, String subtitle) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), dp(28), dp(16), dp(12));
        if (subtitle != null && !subtitle.isEmpty()) box.addView(text(subtitle, 13, MUTED, false));
        TextView t = text(title, 22, TEXT, true);
        t.setTypeface(Assets.extrabold(this));
        box.addView(t);
        return box;
    }

    private void loadHome() {
        shelfSeen.clear();
        // Riwayat dan favorit user tetap di atas, lagunya tidak
        // diulang lagi di rak-rak bawah.
        for (Track t : store.history()) shelfSeen.add(t.id);
        for (Track t : store.favorites()) shelfSeen.add(t.id);
        loadQuickPicks();
        loadTrending();
        renderHistoryShelf();
        renderPersonalShelves();
        renderExtraHomeShelves();
        shelvesBox.removeAllViews();
        // Urutan rak diacak tiap Beranda dimuat ulang, jadi refresh
        // benar-benar terasa beda dan tidak membosankan.
        List<Integer> shelfOrder = new ArrayList<>();
        for (int i = 0; i < SHELVES.length; i++) shelfOrder.add(i);
        java.util.Collections.shuffle(shelfOrder, moodRandom);
        for (int si = 0; si < SHELVES.length; si++) {
            String[] shelf = SHELVES[shelfOrder.get(si)];
            // Trending sudah dipin di atas sebagai Lagi trend.
            if (shelf[0].equals("Trending Indonesia")) continue;
            LinearLayout box = new LinearLayout(this);
            box.setOrientation(LinearLayout.VERTICAL);
            box.addView(sectionTitle(shelf[0], ""));
            LinearLayout body = new LinearLayout(this);
            body.setOrientation(LinearLayout.VERTICAL);
            body.addView(shelfPlaceholder());
            box.addView(body);
            shelvesBox.addView(box);
            loadShelf(shelf[1], box, body);
        }
    }

    private void loadQuickPicks() {
        quickBox.removeAllViews();
        quickBox.addView(quickPlaceholder());
        final String query = activeMood;
        final int token = ++moodToken;
        // Suasana tidak pakai cache: tiap dipilih atau di-refresh,
        // lagunya diacak ulang dari varian query suasana yang sama.
        searchMoodFresh(query, new Api.SearchCallback() {
            @Override
            public void onResult(List<Track> items) {
                if (token == moodToken && query.equals(activeMood)) {
                    renderQuickPicks(items);
                }
            }

            @Override
            public void onError(String message) {
                if (token != moodToken || !query.equals(activeMood)) return;
                quickBox.removeAllViews();
                quickBox.addView(errorRow(message, v -> loadQuickPicks()));
            }
        });
    }

    private void renderQuickPicks(List<Track> rawItems) {
        quickBox.removeAllViews();
        // Lagu yang di-dislike tidak nongol lagi di Pilihan cepat.
        List<Track> items = cleanTracks(rawItems, "");
        // Suasana Semua: favorit dan riwayat user naik ke depan
        // Pilihan cepat, bukan trending semua.
        if (activeMood.equals(MOODS[0][1])) {
            List<Track> mine = new ArrayList<>();
            Set<String> seen = new java.util.HashSet<>();
            for (Track t : store.favorites()) if (seen.add(t.id)) mine.add(t);
            for (Track t : store.history()) if (seen.add(t.id)) mine.add(t);
            if (!mine.isEmpty()) {
                List<Track> merged = new ArrayList<>(
                        mine.subList(0, Math.min(4, mine.size())));
                for (Track t : items) if (seen.add(t.id)) merged.add(t);
                items = merged;
            }
        }
        if (items.isEmpty()) {
            quickBox.addView(emptyText("Belum ada lagu buat suasana ini."));
            return;
        }
        HorizontalScrollView scroll = new HorizontalScrollView(this);
        scroll.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(dp(16), 0, dp(8), 0);
        int rows = 4;
        int cols = (items.size() + rows - 1) / rows;
        for (int c = 0; c < cols; c++) {
            LinearLayout column = new LinearLayout(this);
            column.setOrientation(LinearLayout.VERTICAL);
            for (int r = 0; r < rows; r++) {
                int idx = c * rows + r;
                if (idx >= items.size()) break;
                column.addView(quickCell(items, idx));
            }
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(300), -2);
            lp.rightMargin = dp(8);
            row.addView(column, lp);
        }
        scroll.addView(row);
        quickBox.addView(scroll);
    }

    private View quickCell(List<Track> items, int idx) {
        Track track = items.get(idx);
        LinearLayout cell = new LinearLayout(this);
        cell.setOrientation(LinearLayout.HORIZONTAL);
        cell.setGravity(Gravity.CENTER_VERTICAL);
        cell.setPadding(dp(8), dp(8), dp(8), dp(8));
        cell.setBackground(rounded(SURFACE, 12));
        LinearLayout.LayoutParams cellLp = new LinearLayout.LayoutParams(-1, -2);
        cellLp.bottomMargin = dp(8);
        cell.setLayoutParams(cellLp);
        ImageView cover = coverView(dp(56), 8);
        cell.addView(cover, new LinearLayout.LayoutParams(dp(56), dp(56)));
        loadCoverInto(cover, track.coverSized(160));
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setPadding(dp(12), 0, dp(4), 0);
        TextView title = text(track.title, 15, TEXT, true);
        title.setSingleLine(true);
        title.setEllipsize(TextUtils.TruncateAt.END);
        TextView sub = text(track.artist + (track.duration.isEmpty() ? "" : " • " + track.duration), 13, MUTED, false);
        sub.setSingleLine(true);
        sub.setEllipsize(TextUtils.TruncateAt.END);
        texts.addView(title);
        texts.addView(sub);
        cell.addView(texts, new LinearLayout.LayoutParams(0, -2, 1f));
        rowTitles.put(track.id, title);
        cell.setOnClickListener(v -> playFrom(items, idx));
        cell.setOnLongClickListener(v -> {
            showTrackMenu(track, items, idx);
            return true;
        });
        pressable(cell);
        return cell;
    }

    private void renderHistoryShelf() {
        if (historyShelfBox == null) return;
        historyShelfBox.removeAllViews();
        List<Track> hist = store.history();
        if (hist.isEmpty()) return;
        historyShelfBox.addView(sectionTitle("Dengarkan lagi", ""));
        historyShelfBox.addView(shelfRow(hist));
    }

    /** Saring lagu yang sudah tampil di rak lain, rak kosong disembunyikan. */
    private void renderShelf(LinearLayout box, LinearLayout body, List<Track> items) {
        List<Track> fresh = new ArrayList<>();
        synchronized (shelfSeen) {
            for (Track t : items) {
                if (shelfSeen.add(t.id)) fresh.add(t);
            }
        }
        body.removeAllViews();
        if (fresh.size() < 3) {
            box.setVisibility(View.GONE);
            return;
        }
        box.setVisibility(View.VISIBLE);
        body.addView(shelfRow(fresh));
    }

    private void loadShelf(String query, LinearLayout box, LinearLayout body) {
        String moodQuery = moodQueryForShelf(query);
        if (moodQuery != null) {
            // Rak suasana (Galau, Semangat, Dangdut, dan kawan-kawan):
            // segar teracak tiap refresh, tetap sesuai suasananya.
            searchMoodFresh(moodQuery, new Api.SearchCallback() {
                @Override
                public void onResult(List<Track> items) {
                    renderShelf(box, body, items);
                }

                @Override
                public void onError(String message) {
                    body.removeAllViews();
                    body.addView(errorRow(message, v -> {
                        body.removeAllViews();
                        body.addView(shelfPlaceholder());
                        loadShelf(query, box, body);
                    }));
                }
            });
            return;
        }
        List<Track> cached = shelfCache.get(query);
        if (cached != null) {
            List<Track> shuffled = new ArrayList<>(cached);
            java.util.Collections.shuffle(shuffled, moodRandom);
            renderShelf(box, body, shuffled);
            return;
        }
        Api.search(query, new Api.SearchCallback() {
            @Override
            public void onResult(List<Track> items) {
                runOnUiThread(() -> {
                    shelfCache.put(query, items);
                    List<Track> shuffled = new ArrayList<>(items);
                    java.util.Collections.shuffle(shuffled, moodRandom);
                    renderShelf(box, body, shuffled);
                });
            }

            @Override
            public void onError(String message) {
                runOnUiThread(() -> {
                    body.removeAllViews();
                    body.addView(errorRow(message, v -> {
                        body.removeAllViews();
                        body.addView(shelfPlaceholder());
                        loadShelf(query, box, body);
                    }));
                });
            }
        });
    }

    private View shelfRow(List<Track> items) {
        HorizontalScrollView scroll = new HorizontalScrollView(this);
        scroll.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(dp(16), 0, dp(8), 0);
        for (int i = 0; i < items.size(); i++) {
            final int idx = i;
            Track track = items.get(i);
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            ImageView cover = coverView(dp(164), 12);
            card.addView(cover, new LinearLayout.LayoutParams(dp(164), dp(164)));
            loadCoverInto(cover, track.coverSized(360));
            TextView title = text(track.title, 15, TEXT, true);
            title.setMaxLines(2);
            title.setEllipsize(TextUtils.TruncateAt.END);
            title.setPadding(0, dp(8), 0, 0);
            card.addView(title);
            TextView sub = text(track.artist, 12, MUTED, false);
            sub.setSingleLine(true);
            sub.setEllipsize(TextUtils.TruncateAt.END);
            card.addView(sub);
            rowTitles.put(track.id, title);
            card.setOnClickListener(v -> playFrom(items, idx));
            card.setOnLongClickListener(v -> {
                showTrackMenu(track, items, idx);
                return true;
            });
            pressable(card);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(164), -2);
            lp.rightMargin = dp(12);
            row.addView(card, lp);
            animateIn(card, i);
        }
        scroll.addView(row);
        return scroll;
    }

    private View shelfPlaceholder() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(dp(16), 0, dp(16), 0);
        for (int i = 0; i < 3; i++) {
            View box = new FxView(this, FxView.SHIMMER);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(164), dp(164));
            lp.rightMargin = dp(12);
            row.addView(box, lp);
        }
        return row;
    }

    private View quickPlaceholder() {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(16), 0, dp(16), 0);
        for (int i = 0; i < 4; i++) {
            LinearLayout cell = new LinearLayout(this);
            cell.setOrientation(LinearLayout.HORIZONTAL);
            cell.setGravity(Gravity.CENTER_VERTICAL);
            cell.setPadding(0, dp(8), 0, dp(8));
            View box = new FxView(this, FxView.SHIMMER);
            cell.addView(box, new LinearLayout.LayoutParams(dp(56), dp(56)));
            LinearLayout lines = new LinearLayout(this);
            lines.setOrientation(LinearLayout.VERTICAL);
            lines.setPadding(dp(12), 0, 0, 0);
            View l1 = new FxView(this, FxView.SHIMMER);
            lines.addView(l1, new LinearLayout.LayoutParams(dp(180), dp(12)));
            View l2 = new FxView(this, FxView.SHIMMER);
            LinearLayout.LayoutParams l2lp = new LinearLayout.LayoutParams(dp(112), dp(12));
            l2lp.topMargin = dp(8);
            lines.addView(l2, l2lp);
            cell.addView(lines);
            col.addView(cell);
        }
        return col;
    }

    /** Kepala layar: judul besar di atas hitam bersih. */
    private View plainHeader(String title) {
        TextView t = text(title, 28, TEXT, true);
        t.setTypeface(Assets.extrabold(this));
        t.setPadding(dp(16), dp(20), dp(16), dp(4));
        return t;
    }

    // ================= cari =================

    private View buildSearch() {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        LinearLayout searchHead = new LinearLayout(this);
        searchHead.setOrientation(LinearLayout.HORIZONTAL);
        searchHead.setGravity(Gravity.CENTER_VERTICAL);
        searchHead.setPadding(dp(8), dp(8), dp(16), dp(0));
        IconView back = new IconView(this, IconView.CHEVRON_LEFT);
        back.setColor(TEXT);
        back.setContentDescription("Kembali");
        back.setOnClickListener(v -> closeSearch());
        pressable(back);
        searchHead.addView(back, new LinearLayout.LayoutParams(dp(44), dp(44)));
        TextView searchTitle = text("Cari", 24, TEXT, true);
        searchTitle.setTypeface(Assets.extrabold(this));
        searchHead.addView(searchTitle, new LinearLayout.LayoutParams(0, -2, 1f));
        col.addView(searchHead);

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackground(roundedStroke(SURFACE, 16));
        bar.setPadding(dp(16), dp(2), dp(8), dp(2));
        IconView icon = new IconView(this, IconView.SEARCH);
        icon.setColor(MUTED);
        icon.setClickable(false);
        bar.addView(icon, new LinearLayout.LayoutParams(dp(24), dp(24)));
        searchInput = new EditText(this);
        searchInput.setHint("Cari lagu, album, artis");
        searchInput.setHintTextColor(MUTED);
        searchInput.setTextColor(TEXT);
        searchInput.setTypeface(Assets.regular(this));
        searchInput.setTextSize(16);
        searchInput.setSingleLine(true);
        searchInput.setBackground(null);
        searchInput.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        searchInput.setPadding(dp(12), dp(12), dp(8), dp(12));
        bar.addView(searchInput, new LinearLayout.LayoutParams(0, -2, 1f));
        searchClear = new IconView(this, IconView.CLOSE);
        searchClear.setColor(MUTED);
        searchClear.setContentDescription("Hapus pencarian");
        searchClear.setVisibility(View.GONE);
        searchClear.setOnClickListener(v -> {
            searchInput.setText("");
            renderPopular();
        });
        bar.addView(searchClear, new LinearLayout.LayoutParams(dp(40), dp(40)));
        IconView mic = new IconView(this, IconView.MIC);
        mic.setColor(TEXT);
        mic.setContentDescription("Pencarian suara");
        mic.setOnClickListener(v -> startVoiceSearch());
        pressable(mic);
        bar.addView(mic, new LinearLayout.LayoutParams(dp(44), dp(44)));
        LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(-1, -2);
        barLp.setMargins(dp(16), dp(8), dp(16), dp(4));
        col.addView(bar, barLp);

        // Filter hasil: Semua / Lagu / Artis / Album.
        HorizontalScrollView filterScroll = new HorizontalScrollView(this);
        filterScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout filterChips = new LinearLayout(this);
        filterChips.setOrientation(LinearLayout.HORIZONTAL);
        filterChips.setPadding(dp(16), dp(4), dp(16), dp(8));
        String[][] filterDefs = {
                {"Semua", "semua"}, {"Lagu", "lagu"},
                {"Artis", "artis"}, {"Album", "album"},
        };
        for (String[] def : filterDefs) {
            TextView c = text(def[0], 14, TEXT, false);
            c.setPadding(dp(16), dp(8), dp(16), dp(8));
            c.setTag(def[1]);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.rightMargin = dp(8);
            c.setOnClickListener(v -> {
                searchFilter = def[1];
                paintSearchChips();
                if (!searchBaseQuery.isEmpty()) runSearch(searchBaseQuery);
            });
            pressable(c);
            filterChips.addView(c, lp);
            searchChips.add(c);
        }
        filterScroll.addView(filterChips);
        col.addView(filterScroll);
        paintSearchChips();

        searchInput.setOnEditorActionListener((v, actionId, event) -> {
            boolean enterKey = event != null
                    && event.getKeyCode() == android.view.KeyEvent.KEYCODE_ENTER
                    && event.getAction() == android.view.KeyEvent.ACTION_DOWN;
            if (actionId == EditorInfo.IME_ACTION_SEARCH
                    || actionId == EditorInfo.IME_ACTION_DONE
                    || actionId == EditorInfo.IME_ACTION_GO
                    || enterKey) {
                String q = searchInput.getText().toString().trim();
                if (!q.isEmpty()) {
                    hideKeyboard(searchInput);
                    runSearch(q);
                }
                return true;
            }
            return false;
        });
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
                searchClear.setVisibility(s.length() > 0 ? View.VISIBLE : View.GONE);
            }

            @Override
            public void afterTextChanged(Editable s) {
                if (suppressSuggestions) return;
                String q = s.toString().trim();
                if (q.isEmpty()) {
                    renderPopular();
                } else if (!q.equals(lastSearchQuery)) {
                    renderSuggestions(q);
                }
            }
        });

        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        // Gulir hasil = keyboard tutup, seperti YouTube Music.
        scroll.setOnTouchListener((v, e) -> {
            if (e.getAction() == MotionEvent.ACTION_MOVE
                    && keyboardVisible && searchInput != null) {
                hideKeyboard(searchInput);
            }
            return false;
        });
        searchBody = new LinearLayout(this);
        searchBody.setOrientation(LinearLayout.VERTICAL);
        // Padding bawah besar: lagu terakhir tetap bisa digulir naik
        // ke atas keyboard/navigasi, tidak nyangkut di bawah.
        searchBody.setPadding(0, dp(8), 0, dp(120));
        scroll.addView(searchBody);
        col.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));
        renderPopular();
        return col;
    }

    private List<String> searchHistory() {
        String raw = getSharedPreferences("rido_music", MODE_PRIVATE)
                .getString("riwayat_cari", "");
        List<String> out = new ArrayList<>();
        if (raw != null && !raw.isEmpty()) {
            for (String q : raw.split("\n")) if (!q.trim().isEmpty()) out.add(q.trim());
        }
        return out;
    }

    private void pushSearchHistory(String query) {
        List<String> hist = searchHistory();
        hist.remove(query);
        hist.add(0, query);
        while (hist.size() > 8) hist.remove(hist.size() - 1);
        getSharedPreferences("rido_music", MODE_PRIVATE).edit()
                .putString("riwayat_cari", TextUtils.join("\n", hist)).apply();
    }

    private void renderPopular() {
        searchBody.removeAllViews();
        List<String> hist = searchHistory();
        if (!hist.isEmpty()) {
            LinearLayout headRow = new LinearLayout(this);
            headRow.setOrientation(LinearLayout.HORIZONTAL);
            headRow.setGravity(Gravity.CENTER_VERTICAL);
            headRow.setPadding(dp(16), dp(12), dp(16), dp(4));
            TextView h = text("Terakhir dicari", 18, TEXT, true);
            h.setTypeface(Assets.extrabold(this));
            headRow.addView(h, new LinearLayout.LayoutParams(0, -2, 1f));
            TextView clear = text("Hapus", 13, MUTED, true);
            clear.setPadding(dp(12), dp(8), dp(4), dp(8));
            clear.setOnClickListener(v -> {
                getSharedPreferences("rido_music", MODE_PRIVATE).edit()
                        .remove("riwayat_cari").apply();
                renderPopular();
            });
            pressable(clear);
            headRow.addView(clear);
            searchBody.addView(headRow);
            for (String q : hist) {
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(dp(16), dp(12), dp(16), dp(12));
                IconView icon = new IconView(this, IconView.CLOCK);
                icon.setColor(MUTED);
                icon.setClickable(false);
                row.addView(icon, new LinearLayout.LayoutParams(dp(24), dp(24)));
                TextView label = text(q, 15, TEXT, false);
                label.setSingleLine(true);
                label.setEllipsize(TextUtils.TruncateAt.END);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
                lp.leftMargin = dp(16);
                row.addView(label, lp);
                IconView deleteOne = new IconView(this, IconView.CLOSE);
                deleteOne.setColor(MUTED);
                deleteOne.setContentDescription("Hapus dari riwayat pencarian");
                deleteOne.setOnClickListener(v -> {
                    List<String> updated = searchHistory();
                    updated.remove(q);
                    getSharedPreferences("rido_music", MODE_PRIVATE).edit()
                            .putString("riwayat_cari",
                                    TextUtils.join("\n", updated)).apply();
                    renderPopular();
                });
                row.addView(deleteOne, new LinearLayout.LayoutParams(dp(40), dp(40)));
                pressable(row);
                row.setOnClickListener(v -> {
                    suppressSuggestions = true;
                    searchInput.setText(q);
                    searchInput.setSelection(q.length());
                    suppressSuggestions = false;
                    hideKeyboard(searchInput);
                    runSearch(q);
                });
                searchBody.addView(row);
            }
        }
        TextView genreHead = text("Jelajahi suasana", 18, TEXT, true);
        genreHead.setTypeface(Assets.extrabold(this));
        genreHead.setPadding(dp(16), dp(20), dp(16), dp(12));
        searchBody.addView(genreHead);
        for (int r = 0; r < MOODS.length; r += 2) {
            LinearLayout gridRow = new LinearLayout(this);
            gridRow.setOrientation(LinearLayout.HORIZONTAL);
            gridRow.setPadding(dp(16), 0, dp(16), dp(12));
            for (int c = 0; c < 2 && r + c < MOODS.length; c++) {
                final int idx = r + c;
                FrameLayout card = new FrameLayout(this);
                card.addView(artworkView(MOOD_ART[idx], 14),
                        new FrameLayout.LayoutParams(-1, -1));
                TextView label = text(MOODS[idx][0], 17, TEXT, true);
                label.setTypeface(Assets.extrabold(this));
                label.setPadding(dp(14), dp(12), dp(14), dp(12));
                FrameLayout.LayoutParams labelLp = new FrameLayout.LayoutParams(-2, -2);
                labelLp.gravity = Gravity.BOTTOM | Gravity.START;
                card.addView(label, labelLp);
                card.setContentDescription("Jelajahi " + MOODS[idx][0]);
                card.setOnClickListener(v -> {
                    searchInput.setText(MOODS[idx][0]);
                    hideKeyboard(searchInput);
                    runSearch(MOODS[idx][1]);
                });
                pressable(card);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(104), 1f);
                if (c == 0) lp.rightMargin = dp(12);
                gridRow.addView(card, lp);
                animateIn(card, idx);
            }
            searchBody.addView(gridRow);
        }
        TextView head = text("Pencarian populer", 18, TEXT, true);
        head.setTypeface(Assets.extrabold(this));
        head.setPadding(dp(16), dp(8), dp(16), dp(8));
        searchBody.addView(head);
        for (String q : POPULAR) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(16), dp(12), dp(16), dp(12));
            IconView icon = new IconView(this, IconView.TRENDING);
            icon.setColor(MUTED);
            icon.setClickable(false);
            row.addView(icon, new LinearLayout.LayoutParams(dp(24), dp(24)));
            TextView label = text(q, 15, TEXT, false);
            label.setSingleLine(true);
            label.setEllipsize(TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
            lp.leftMargin = dp(16);
            row.addView(label, lp);
            pressable(row);
            row.setOnClickListener(v -> {
                suppressSuggestions = true;
                searchInput.setText(q);
                searchInput.setSelection(q.length());
                suppressSuggestions = false;
                hideKeyboard(searchInput);
                runSearch(q);
            });
            searchBody.addView(row);
        }
    }

    /** Saran saat mengetik: riwayat, populer, artis populer, suasana. */
    private void renderSuggestions(String query) {
        String needle = query.toLowerCase(Locale.US);
        List<String> suggestions = new ArrayList<>();
        Set<String> seen = new java.util.HashSet<>();
        List<String> pool = new ArrayList<>();
        pool.addAll(searchHistory());
        for (String q : POPULAR) pool.add(q);
        for (String a : POPULAR_ARTISTS) pool.add(a);
        for (String[] mood : MOODS) pool.add(mood[0]);
        for (String candidate : pool) {
            if (candidate.toLowerCase(Locale.US).contains(needle)
                    && seen.add(candidate.toLowerCase(Locale.US))) {
                suggestions.add(candidate);
            }
            if (suggestions.size() >= 8) break;
        }
        // Saran langsung dari teks yang diketik selalu ada di atas.
        searchBody.removeAllViews();
        List<String> rows = new ArrayList<>();
        rows.add(query);
        for (String suggestion : suggestions) {
            if (!suggestion.equalsIgnoreCase(query)) rows.add(suggestion);
        }
        for (String suggestion : rows) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(16), dp(13), dp(16), dp(13));
            IconView icon = new IconView(this, IconView.SEARCH);
            icon.setColor(MUTED);
            icon.setClickable(false);
            row.addView(icon, new LinearLayout.LayoutParams(dp(24), dp(24)));
            TextView label = text(suggestion, 15, TEXT,
                    suggestion.equals(query));
            label.setSingleLine(true);
            label.setEllipsize(TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams lp =
                    new LinearLayout.LayoutParams(0, -2, 1f);
            lp.leftMargin = dp(16);
            row.addView(label, lp);
            row.setOnClickListener(v -> {
                suppressSuggestions = true;
                searchInput.setText(suggestion);
                searchInput.setSelection(suggestion.length());
                suppressSuggestions = false;
                hideKeyboard(searchInput);
                runSearch(suggestion);
            });
            pressable(row);
            searchBody.addView(row);
        }
    }

    /** Pencarian suara bawaan Android; jujur kalau tidak tersedia. */
    private void startVoiceSearch() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            toast("Pencarian suara tidak tersedia di HP ini.");
            return;
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(
                    new String[]{Manifest.permission.RECORD_AUDIO}, 21);
            return;
        }
        SpeechRecognizer recognizer = SpeechRecognizer.createSpeechRecognizer(this);
        recognizer.setRecognitionListener(new RecognitionListener() {
            @Override public void onReadyForSpeech(android.os.Bundle params) {
                toast("Bicara sekarang…");
            }
            @Override public void onBeginningOfSpeech() { }
            @Override public void onRmsChanged(float rmsdB) { }
            @Override public void onBufferReceived(byte[] buffer) { }
            @Override public void onEndOfSpeech() { }
            @Override public void onError(int error) {
                recognizer.destroy();
                toast("Suara tidak ketangkap, coba lagi atau ketik saja.");
            }
            @Override public void onResults(android.os.Bundle results) {
                java.util.ArrayList<String> heard = results
                        .getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                recognizer.destroy();
                if (heard == null || heard.isEmpty()) {
                    toast("Suara tidak ketangkap, coba lagi atau ketik saja.");
                    return;
                }
                String q = heard.get(0).trim();
                if (q.isEmpty()) return;
                suppressSuggestions = true;
                searchInput.setText(q);
                searchInput.setSelection(q.length());
                suppressSuggestions = false;
                hideKeyboard(searchInput);
                runSearch(q);
            }
            @Override public void onPartialResults(android.os.Bundle partial) { }
            @Override public void onEvent(int eventType, android.os.Bundle params) { }
        });
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "id-ID");
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "Cari lagu, album, artis");
        try {
            recognizer.startListening(intent);
        } catch (Exception e) {
            recognizer.destroy();
            toast("Pencarian suara tidak bisa dimulai di HP ini.");
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           String[] permissions,
                                           int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 21) {
            if (grantResults.length > 0
                    && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startVoiceSearch();
            } else {
                toast("Izin mikrofon ditolak, pencarian suara tidak jalan.");
            }
        }
    }

    private void paintSearchChips() {
        for (TextView c : searchChips) {
            boolean active = searchFilter.equals(c.getTag());
            c.setBackground(rounded(active ? TEXT : SURFACE2, 8));
            c.setTextColor(active ? Color.BLACK : TEXT);
        }
    }

    private View artistListRow(String name, String cover, String sub) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(8), dp(16), dp(8));
        ImageView photo = coverView(dp(56), 28);
        row.addView(photo, new LinearLayout.LayoutParams(dp(56), dp(56)));
        if (cover != null && !cover.isEmpty()) {
            loadCoverInto(photo, cover.replaceAll("=w\\d+-h\\d+", "=w200-h200"));
        }
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setPadding(dp(12), 0, dp(8), 0);
        TextView title = text(name, 16, TEXT, true);
        title.setSingleLine(true);
        title.setEllipsize(TextUtils.TruncateAt.END);
        texts.addView(title);
        texts.addView(text(sub, 13, MUTED, false));
        row.addView(texts, new LinearLayout.LayoutParams(0, -2, 1f));
        if (store.isFollowing(name)) {
            row.addView(text("Mengikuti", 12, ACCENT, true));
        }
        row.setOnClickListener(v -> openArtist(name, cover));
        pressable(row);
        return row;
    }

    private View albumListRow(String title, String artist, String cover,
                              List<Track> knownTracks, String sub) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(8), dp(16), dp(8));
        ImageView art = coverView(dp(56), 8);
        row.addView(art, new LinearLayout.LayoutParams(dp(56), dp(56)));
        if (cover != null && !cover.isEmpty()) {
            loadCoverInto(art, cover.replaceAll("=w\\d+-h\\d+", "=w200-h200"));
        }
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setPadding(dp(12), 0, dp(8), 0);
        TextView titleView = text(title, 16, TEXT, true);
        titleView.setSingleLine(true);
        titleView.setEllipsize(TextUtils.TruncateAt.END);
        texts.addView(titleView);
        texts.addView(text(sub, 13, MUTED, false));
        row.addView(texts, new LinearLayout.LayoutParams(0, -2, 1f));
        row.setOnClickListener(v -> openAlbum(title, artist, cover, knownTracks));
        pressable(row);
        return row;
    }

    private void runSearch(String query) {
        // Hasil pencarian tampil = keyboard wajib tertutup, biar lagu
        // tidak ketutup keyboard seperti laporan user.
        if (searchInput != null) hideKeyboard(searchInput);
        searchBaseQuery = query;
        lastSearchQuery = query;
        pushSearchHistory(query);
        final int token = ++searchToken;
        searchBody.removeAllViews();
        searchBody.addView(quickPlaceholder());
        // Filter Album mencari albumnya langsung.
        String apiQuery = searchFilter.equals("album") ? "album " + query : query;
        Api.search(apiQuery, new Api.SearchCallback() {
            @Override
            public void onResult(List<Track> items) {
                runOnUiThread(() -> {
                    if (token != searchToken) return;
                    shelfCache.put(apiQuery, items);
                    renderSearchResults(query, items, token);
                });
            }

            @Override
            public void onError(String message) {
                runOnUiThread(() -> {
                    if (token != searchToken) return;
                    searchBody.removeAllViews();
                    searchBody.addView(errorRow(message, v -> runSearch(lastSearchQuery)));
                });
            }
        });
    }

    private void renderSearchResults(String query, List<Track> items, int token) {
        searchBody.removeAllViews();
        if (items.isEmpty()) {
            searchBody.addView(emptyState(
                    "Tidak ada hasil buat \"" + query + "\".\nCoba kata lain.",
                    "empty_search.jpg"));
            return;
        }
        if (searchFilter.equals("album")) {
            TextView head = text("Album", 18, TEXT, true);
            head.setTypeface(Assets.extrabold(this));
            head.setPadding(dp(16), dp(12), dp(16), dp(8));
            searchBody.addView(head);
            for (Track t : items) {
                searchBody.addView(albumListRow(t.title, t.artist, t.cover,
                        null, "Album • " + t.artist));
            }
            return;
        }
        if (searchFilter.equals("artis")) {
            TextView head = text("Artis", 18, TEXT, true);
            head.setTypeface(Assets.extrabold(this));
            head.setPadding(dp(16), dp(12), dp(16), dp(8));
            searchBody.addView(head);
            Set<String> seen = new java.util.HashSet<>();
            for (Track t : items) {
                if (seen.add(t.artist.toLowerCase(Locale.US))) {
                    searchBody.addView(artistListRow(t.artist, t.cover, "Artis"));
                }
            }
            return;
        }
        // Semua / Lagu: kartu artis teratas (Semua saja), lalu lagu.
        if (searchFilter.equals("semua")) {
            Track first = items.get(0);
            LinearLayout artistCard = new LinearLayout(this);
            artistCard.setOrientation(LinearLayout.HORIZONTAL);
            artistCard.setGravity(Gravity.CENTER_VERTICAL);
            artistCard.setBackground(roundedStroke(SURFACE, 16));
            artistCard.setPadding(dp(14), dp(10), dp(14), dp(10));
            ImageView artistCover = coverView(dp(48), 24);
            artistCard.addView(artistCover,
                    new LinearLayout.LayoutParams(dp(48), dp(48)));
            loadCoverInto(artistCover, first.coverSized(200));
            LinearLayout artistTexts = new LinearLayout(this);
            artistTexts.setOrientation(LinearLayout.VERTICAL);
            artistTexts.setPadding(dp(16), 0, dp(8), 0);
            artistTexts.addView(text("Artis", 12, MUTED, false));
            TextView artistName = text(first.artist, 17, TEXT, true);
            artistName.setTypeface(Assets.extrabold(this));
            artistName.setSingleLine(true);
            artistName.setEllipsize(TextUtils.TruncateAt.END);
            artistTexts.addView(artistName);
            artistTexts.addView(text(store.isFollowing(first.artist)
                    ? "Mengikuti • ketuk buat halaman artis"
                    : "Ketuk buat halaman artis", 13, MUTED, false));
            artistCard.addView(artistTexts, new LinearLayout.LayoutParams(0, -2, 1f));
            artistCard.setOnClickListener(v -> openArtist(first.artist, first.cover));
            pressable(artistCard);
            LinearLayout.LayoutParams acLp = new LinearLayout.LayoutParams(-1, -2);
            acLp.setMargins(dp(16), dp(12), dp(16), dp(8));
            searchBody.addView(artistCard, acLp);
            animateIn(artistCard, 0);
        }
        TextView head = text("Lagu", 18, TEXT, true);
        head.setTypeface(Assets.extrabold(this));
        head.setPadding(dp(16), dp(16), dp(16), dp(8));
        searchBody.addView(head);
        for (int i = 0; i < items.size(); i++) {
            searchBody.addView(trackRow(items, i, true));
        }
        if (searchFilter.equals("semua")) {
            // Album terkait di bawah lagu, dimuat terpisah.
            LinearLayout albumSection = new LinearLayout(this);
            albumSection.setOrientation(LinearLayout.VERTICAL);
            searchBody.addView(albumSection);
            cachedSearch("album " + query, new Api.SearchCallback() {
                @Override
                public void onResult(List<Track> albumItems) {
                    if (token != searchToken || albumItems.isEmpty()) return;
                    TextView albumHead = text("Album", 18, TEXT, true);
                    albumHead.setTypeface(Assets.extrabold(MainActivity.this));
                    albumHead.setPadding(dp(16), dp(20), dp(16), dp(8));
                    albumSection.addView(albumHead);
                    albumSection.addView(albumCardRow(albumItems));
                }

                @Override
                public void onError(String message) {
                    // Bagian album gagal diam-diam, lagu tetap tampil.
                }
            });
        }
    }

    // ================= pustaka =================

    private View buildLibrary() {
        libChips.clear();
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(topBar("Pustaka", true));
        col.addView(buildAccountCard());

        HorizontalScrollView chipScroll = new HorizontalScrollView(this);
        chipScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout chips = new LinearLayout(this);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        chips.setPadding(dp(16), dp(12), dp(16), dp(8));
        String[][] defs = {
                {"Semua", "semua"}, {"Playlist", "playlist"},
                {"Artis", "artis"}, {"Album", "album"},
                {"Terunduh", "terunduh"}, {"Favorit", "favorit"},
                {"Riwayat", "riwayat"},
        };
        for (String[] def : defs) {
            TextView c = text(def[0], 14, TEXT, false);
            c.setPadding(dp(16), dp(8), dp(16), dp(8));
            c.setTag(def[1]);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.rightMargin = dp(8);
            c.setOnClickListener(v -> {
                libFilter = def[1];
                paintLibChips();
                renderLibrary();
            });
            pressable(c);
            chips.addView(c, lp);
            libChips.add(c);
        }
        chipScroll.addView(chips);
        col.addView(chipScroll);
        paintLibChips();

        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        libraryBody = new LinearLayout(this);
        libraryBody.setOrientation(LinearLayout.VERTICAL);
        libraryBody.setPadding(0, dp(4), 0, dp(24));
        scroll.addView(libraryBody);
        col.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));
        return col;
    }

    private void paintLibChips() {
        for (TextView c : libChips) {
            boolean active = libFilter.equals(c.getTag());
            c.setBackground(rounded(active ? TEXT : SURFACE2, 8));
            c.setTextColor(active ? Color.BLACK : TEXT);
        }
    }

    private View playlistCard(String art, String title, String sub, String filter) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackground(roundedStroke(SURFACE, 16));
        card.setPadding(dp(12), dp(12), dp(16), dp(12));
        card.addView(artworkView(art, 12),
                new LinearLayout.LayoutParams(dp(72), dp(72)));
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setPadding(dp(16), 0, dp(8), 0);
        TextView t = text(title, 18, TEXT, true);
        t.setTypeface(Assets.extrabold(this));
        texts.addView(t);
        texts.addView(text(sub, 13, MUTED, false));
        card.addView(texts, new LinearLayout.LayoutParams(0, -2, 1f));
        IconView play = new IconView(this, IconView.PLAY);
        play.setColor(Color.BLACK);
        play.setBackground(circle(TEXT));
        play.setContentDescription("Putar " + title);
        play.setOnClickListener(v -> {
            List<Track> list = filter.equals("favorit")
                    ? store.favorites()
                    : filter.equals("terunduh") ? store.downloads()
                    : store.history();
            if (list.isEmpty()) toast("Belum ada lagu di " + title + ".");
            else playFrom(new ArrayList<>(list), 0);
        });
        card.addView(play, new LinearLayout.LayoutParams(dp(48), dp(48)));
        card.setOnClickListener(v -> {
            libFilter = filter;
            paintLibChips();
            renderLibrary();
        });
        pressable(card);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(dp(16), dp(8), dp(16), dp(4));
        card.setLayoutParams(lp);
        return card;
    }

    /** Urutkan daftar lagu sesuai pilihan Pustaka. */
    private List<Track> sortTracks(List<Track> items) {
        List<Track> out = new ArrayList<>(items);
        if (libSort.equals("az")) {
            java.util.Collections.sort(out, (a, b) ->
                    a.title.compareToIgnoreCase(b.title));
        }
        return out;
    }

    private View libSortRow() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(8), dp(16), dp(4));
        IconView icon = new IconView(this, IconView.SORT);
        icon.setColor(MUTED);
        icon.setClickable(false);
        row.addView(icon, new LinearLayout.LayoutParams(dp(22), dp(22)));
        TextView label = text(libSort.equals("az") ? "Urut: A–Z" : "Urut: Terbaru",
                13, MUTED, true);
        label.setPadding(dp(8), dp(6), dp(12), dp(6));
        row.addView(label);
        row.setOnClickListener(v -> {
            libSort = libSort.equals("az") ? "terbaru" : "az";
            renderLibrary();
        });
        pressable(row);
        return row;
    }

    /** Kartu playlist buatan sendiri di Pustaka. */
    private View userPlaylistCard(Store.Playlist playlist) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackground(roundedStroke(SURFACE, 16));
        card.setPadding(dp(12), dp(12), dp(8), dp(12));
        if (!playlist.tracks.isEmpty() && !playlist.tracks.get(0).cover.isEmpty()) {
            ImageView cover = coverView(dp(72), 12);
            card.addView(cover, new LinearLayout.LayoutParams(dp(72), dp(72)));
            loadCoverInto(cover, playlist.tracks.get(0).coverSized(200));
        } else {
            card.addView(artworkView("playlist_favorites.jpg", 12),
                    new LinearLayout.LayoutParams(dp(72), dp(72)));
        }
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setPadding(dp(16), 0, dp(8), 0);
        TextView t = text(playlist.name, 18, TEXT, true);
        t.setTypeface(Assets.extrabold(this));
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.END);
        texts.addView(t);
        texts.addView(text("Playlist • " + playlist.tracks.size() + " lagu",
                13, MUTED, false));
        card.addView(texts, new LinearLayout.LayoutParams(0, -2, 1f));
        IconView play = new IconView(this, IconView.PLAY);
        play.setColor(Color.BLACK);
        play.setBackground(circle(TEXT));
        play.setContentDescription("Putar playlist " + playlist.name);
        play.setOnClickListener(v -> {
            if (playlist.tracks.isEmpty()) toast("Playlist ini masih kosong.");
            else playFrom(new ArrayList<>(playlist.tracks), 0);
        });
        card.addView(play, new LinearLayout.LayoutParams(dp(48), dp(48)));
        IconView dots = new IconView(this, IconView.DOTS);
        dots.setColor(MUTED);
        dots.setContentDescription("Pilihan playlist");
        dots.setOnClickListener(v -> showPlaylistMenu(playlist));
        card.addView(dots, new LinearLayout.LayoutParams(dp(44), dp(44)));
        card.setOnClickListener(v -> openPlaylist(playlist.id));
        pressable(card);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(dp(16), dp(8), dp(16), dp(4));
        card.setLayoutParams(lp);
        return card;
    }

    private void showPlaylistMenu(Store.Playlist playlist) {
        String[] options = {"Buka", "Putar semua", "Putar acak",
                "Ganti nama", "Hapus playlist"};
        new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle(playlist.name)
                .setItems(options, (dialog, which) -> {
                    switch (which) {
                        case 0:
                            openPlaylist(playlist.id);
                            break;
                        case 1:
                            if (playlist.tracks.isEmpty()) {
                                toast("Playlist ini masih kosong.");
                            } else {
                                playFrom(new ArrayList<>(playlist.tracks), 0);
                            }
                            break;
                        case 2:
                            playShuffled(playlist.tracks);
                            break;
                        case 3:
                            showRenamePlaylist(playlist.id);
                            break;
                        case 4:
                            confirmDeletePlaylist(playlist.id, playlist.name);
                            break;
                    }
                })
                .show();
    }

    private void renderLibrary() {
        if (libraryBody == null) return;
        libraryBody.removeAllViews();
        libraryBody.addView(libSortRow());

        if (libFilter.equals("playlist") || libFilter.equals("semua")) {
            TextView head = text("Playlist lu", 18, TEXT, true);
            head.setTypeface(Assets.extrabold(this));
            head.setPadding(dp(16), dp(12), dp(16), dp(4));
            libraryBody.addView(head);
            LinearLayout newRow = new LinearLayout(this);
            newRow.setOrientation(LinearLayout.HORIZONTAL);
            newRow.setGravity(Gravity.CENTER_VERTICAL);
            newRow.setPadding(dp(16), dp(10), dp(16), dp(10));
            IconView plus = new IconView(this, IconView.PLUS);
            plus.setColor(ACCENT);
            plus.setClickable(false);
            newRow.addView(plus, new LinearLayout.LayoutParams(dp(28), dp(28)));
            TextView newLabel = text("Playlist baru", 16, TEXT, true);
            newLabel.setPadding(dp(12), 0, 0, 0);
            newRow.addView(newLabel);
            newRow.setOnClickListener(v -> showCreatePlaylist(null, null));
            pressable(newRow);
            libraryBody.addView(newRow);
            View favCard = playlistCard("playlist_favorites.jpg",
                    "Lagu yang disukai",
                    store.favorites().size() + " lagu yang lu suka", "favorit");
            libraryBody.addView(favCard);
            animateIn(favCard, 0);
            View downloadCard = playlistCard("playlist_recent.jpg", "Terunduh",
                    store.downloads().size() + " lagu • "
                            + formatBytes(downloadsBytes()) + " offline",
                    "terunduh");
            libraryBody.addView(downloadCard);
            animateIn(downloadCard, 1);
            View recentCard = playlistCard("playlist_recent.jpg", "Baru Diputar",
                    store.history().size() + " lagu terakhir", "riwayat");
            libraryBody.addView(recentCard);
            animateIn(recentCard, 2);
            List<Store.Playlist> mine = new ArrayList<>(store.playlists());
            if (libSort.equals("az")) {
                java.util.Collections.sort(mine, (a, b) ->
                        a.name.compareToIgnoreCase(b.name));
            }
            int idx = 3;
            for (Store.Playlist p : mine) {
                View card = userPlaylistCard(p);
                libraryBody.addView(card);
                animateIn(card, idx++);
            }
            if (libFilter.equals("playlist")) return;
        }

        if (libFilter.equals("artis") || libFilter.equals("semua")) {
            List<Store.FollowedArtist> artists =
                    new ArrayList<>(store.followedArtists());
            if (libSort.equals("az")) {
                java.util.Collections.sort(artists, (a, b) ->
                        a.name.compareToIgnoreCase(b.name));
            }
            if (libFilter.equals("artis") && artists.isEmpty()) {
                libraryBody.addView(emptyState(
                        "Belum mengikuti artis.\nBuka halaman artis, ketuk Ikuti.",
                        "empty_library.jpg"));
                return;
            }
            if (!artists.isEmpty()) {
                TextView head = text("Artis diikuti", 18, TEXT, true);
                head.setTypeface(Assets.extrabold(this));
                head.setPadding(dp(16), dp(20), dp(16), dp(4));
                libraryBody.addView(head);
                for (Store.FollowedArtist a : artists) {
                    libraryBody.addView(artistListRow(a.name, a.cover, "Artis"));
                }
            }
            if (libFilter.equals("artis")) return;
        }

        if (libFilter.equals("album") || libFilter.equals("semua")) {
            List<Store.SavedAlbum> albums = new ArrayList<>(store.savedAlbums());
            if (libSort.equals("az")) {
                java.util.Collections.sort(albums, (a, b) ->
                        a.name.compareToIgnoreCase(b.name));
            }
            if (libFilter.equals("album") && albums.isEmpty()) {
                libraryBody.addView(emptyState(
                        "Belum ada album tersimpan.\nBuka album, ketuk Simpan album.",
                        "empty_library.jpg"));
                return;
            }
            if (!albums.isEmpty()) {
                TextView head = text("Album tersimpan", 18, TEXT, true);
                head.setTypeface(Assets.extrabold(this));
                head.setPadding(dp(16), dp(20), dp(16), dp(4));
                libraryBody.addView(head);
                for (Store.SavedAlbum a : albums) {
                    libraryBody.addView(albumListRow(a.name, a.artist, a.cover,
                            new ArrayList<>(a.tracks),
                            "Album • " + a.artist + " • " + a.tracks.size() + " lagu"));
                }
            }
            if (libFilter.equals("album")) return;
        }

        if (libFilter.equals("semua")) {
            TextView head = text("Lainnya", 18, TEXT, true);
            head.setTypeface(Assets.extrabold(this));
            head.setPadding(dp(16), dp(20), dp(16), dp(4));
            libraryBody.addView(head);
            libraryBody.addView(settingActionRow(IconView.CHART,
                    "Statistik dengar",
                    store.totalPlays() + " total putaran • ±"
                            + store.estimatedMinutes() + " menit",
                    v -> openStats()));
            libraryBody.addView(settingActionRow(IconView.GEAR, "Pengaturan",
                    "Autoplay, timer, equalizer, riwayat",
                    v -> openSettings()));
            TextView songsHead = text("Lagu lu", 18, TEXT, true);
            songsHead.setTypeface(Assets.extrabold(this));
            songsHead.setPadding(dp(16), dp(20), dp(16), dp(4));
            libraryBody.addView(songsHead);
        }

        List<Track> items;
        String emptyMsg;
        switch (libFilter) {
            case "favorit":
                items = sortTracks(store.favorites());
                emptyMsg = "Belum ada favorit.\nKetuk hati di lagu yang lu suka.";
                break;
            case "riwayat":
                items = sortTracks(store.history());
                emptyMsg = "Belum ada riwayat.\nPutar satu lagu dulu dari Beranda.";
                break;
            case "terunduh":
                items = sortTracks(store.downloads());
                emptyMsg = "Belum ada unduhan.\nKetuk titik tiga lagu, pilih Unduh buat dengar offline.";
                break;
            default: {
                List<Track> merged = new ArrayList<>();
                Set<String> seen = new java.util.HashSet<>();
                for (Track t : store.favorites()) if (seen.add(t.id)) merged.add(t);
                for (Track t : store.history()) if (seen.add(t.id)) merged.add(t);
                items = sortTracks(merged);
                emptyMsg = "Pustaka masih kosong.\nLagu favorit dan yang pernah lu putar kumpul di sini.";
                break;
            }
        }
        if (libFilter.equals("riwayat") && store.pauseHistory()) {
            TextView paused = text("Riwayat lagi dijeda. Lagu baru tidak dicatat.",
                    13, ACCENT, true);
            paused.setPadding(dp(16), dp(8), dp(16), dp(4));
            libraryBody.addView(paused);
        }
        if (items.isEmpty()) {
            String art = libFilter.equals("favorit") ? "empty_favorites.jpg"
                    : libFilter.equals("riwayat") ? "empty_history.jpg"
                    : "empty_library.jpg";
            libraryBody.addView(emptyState(emptyMsg, art));
            return;
        }
        LinearLayout countRow = new LinearLayout(this);
        countRow.setOrientation(LinearLayout.HORIZONTAL);
        countRow.setGravity(Gravity.CENTER_VERTICAL);
        countRow.setPadding(dp(16), dp(8), dp(16), dp(4));
        countRow.addView(text(items.size() + " lagu", 13, MUTED, false),
                new LinearLayout.LayoutParams(0, -2, 1f));
        if (libFilter.equals("terunduh")) {
            TextView clearDl = text("Hapus semua unduhan", 13, DANGER, true);
            clearDl.setPadding(dp(12), dp(6), dp(4), dp(6));
            clearDl.setOnClickListener(v -> confirmClearDownloads());
            pressable(clearDl);
            countRow.addView(clearDl);
        }
        if (libFilter.equals("riwayat")) {
            TextView clear = text("Hapus riwayat", 13, DANGER, true);
            clear.setPadding(dp(12), dp(6), dp(4), dp(6));
            clear.setOnClickListener(v -> confirmClearHistory());
            pressable(clear);
            countRow.addView(clear);
        }
        libraryBody.addView(countRow);
        for (int i = 0; i < items.size(); i++) {
            libraryBody.addView(trackRow(items, i, true));
        }
    }

    // ================= baris lagu =================

    private View trackRow(List<Track> items, int idx, boolean withDots) {
        return trackRow(items, idx, withDots, null);
    }

    private View trackRow(List<Track> items, int idx, boolean withDots,
                          String playlistId) {
        Track track = items.get(idx);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(8), dp(8), dp(8));
        ImageView cover = coverView(dp(56), 8);
        row.addView(cover, new LinearLayout.LayoutParams(dp(56), dp(56)));
        loadCoverInto(cover, track.coverSized(160));
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setPadding(dp(12), 0, dp(8), 0);
        boolean isCurrent = service != null && track.equals(service.current());
        TextView title = text(track.title, 16, TEXT, isCurrent);
        title.setSingleLine(true);
        title.setEllipsize(TextUtils.TruncateAt.END);
        TextView sub = text(track.artist
                + (track.duration.isEmpty() ? "" : " • " + track.duration)
                + (store.isDownloaded(track) ? " • Terunduh" : ""),
                13, MUTED, false);
        sub.setSingleLine(true);
        sub.setEllipsize(TextUtils.TruncateAt.END);
        texts.addView(title);
        texts.addView(sub);
        row.addView(texts, new LinearLayout.LayoutParams(0, -2, 1f));
        rowTitles.put(track.id, title);
        if (isCurrent) {
            FxView eq = new FxView(this, FxView.EQ);
            eq.setAccent(ACCENT);
            eq.setPlaying(service.isPlaying() || service.isLoading());
            row.addView(eq, new LinearLayout.LayoutParams(dp(24), dp(20)));
        }
        pressable(row);
        if (withDots) {
            IconView dots = new IconView(this, IconView.DOTS);
            dots.setColor(MUTED);
            dots.setContentDescription("Pilihan lagu");
            dots.setOnClickListener(v -> showTrackMenu(track, items, idx, playlistId));
            row.addView(dots, new LinearLayout.LayoutParams(dp(44), dp(44)));
        }
        row.setOnClickListener(v -> playFrom(items, idx));
        return row;
    }

    /** Menu titik tiga di player penuh. Semua pilihan benar-benar jalan. */
    private void showPlayerMenu() {
        if (service == null || service.current() == null) return;
        Track track = service.current();
        boolean fav = store.isFavorite(track);
        boolean disliked = store.isDisliked(track);
        int sleepLeft = service.sleepRemainingMinutes();
        String speedLabel = "Kecepatan putar (" + speedText(service.playbackSpeed()) + ")";
        String sleepLabel = sleepLeft > 0
                ? "Timer tidur (sisa " + sleepLeft + " menit)" : "Timer tidur";
        List<String> options = new ArrayList<>();
        options.add(fav ? "Hapus dari favorit" : "Tambah ke favorit");
        options.add("Tambah ke playlist");
        options.add("Mulai radio");
        options.add("Ke halaman artis");
        options.add("Putar berikutnya");
        options.add("Tambah ke antrean");
        options.add(store.isDownloaded(track)
                ? "Hapus unduhan" : "Unduh buat offline");
        options.add(disliked ? "Batalkan tidak suka" : "Tidak suka");
        options.add("Bagikan");
        options.add("Bagikan lirik");
        options.add(sleepLabel);
        options.add(speedLabel);
        options.add("Equalizer");
        options.add("Salin log diagnostik");
        new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle(track.title)
                .setItems(options.toArray(new String[0]), (dialog, which) -> {
                    String pick = options.get(which);
                    if (pick.equals("Tambah ke favorit")
                            || pick.equals("Hapus dari favorit")) {
                        boolean now = store.toggleFavorite(track);
                        toast(now ? "Masuk favorit." : "Dihapus dari favorit.");
                        syncSoon();
                        refreshAll();
                    } else if (pick.equals("Tambah ke playlist")) {
                        showAddToPlaylist(track);
                    } else if (pick.equals("Mulai radio")) {
                        startRadio(track);
                    } else if (pick.equals("Ke halaman artis")) {
                        hidePlayer();
                        openArtist(track.artist, track.cover);
                    } else if (pick.equals("Putar berikutnya")) {
                        service.enqueueNext(track);
                        toast("Lagu ini diputar lagi berikutnya.");
                    } else if (pick.equals("Tambah ke antrean")) {
                        service.enqueue(track);
                        toast("Lagu ini masuk antrean.");
                    } else if (pick.equals("Tidak suka")
                            || pick.equals("Batalkan tidak suka")) {
                        dislikeTrack(track);
                    } else if (pick.equals("Unduh buat offline")) {
                        downloadTrack(track);
                    } else if (pick.equals("Hapus unduhan")) {
                        deleteDownload(track);
                    } else if (pick.equals("Bagikan lirik")) {
                        shareLyrics();
                    } else if (pick.equals("Bagikan")) {
                        shareTrack(track);
                    } else if (pick.startsWith("Timer tidur")) {
                        showSleepTimerMenu();
                    } else if (pick.startsWith("Kecepatan putar")) {
                        showSpeedMenu();
                    } else if (pick.equals("Equalizer")) {
                        openEqualizer();
                    } else if (pick.equals("Salin log diagnostik")) {
                        android.content.ClipboardManager cm =
                                (android.content.ClipboardManager)
                                        getSystemService(Context.CLIPBOARD_SERVICE);
                        if (cm != null) {
                            cm.setPrimaryClip(android.content.ClipData.newPlainText(
                                    "Rido Music diagnostik", service.diagLogText()));
                            toast("Log diagnostik disalin. Tempel ke chat buat dicek.");
                        }
                    }
                })
                .show();
    }

    private String speedText(float speed) {
        if (speed == 1f) return "normal";
        return String.format(Locale.US, "%.2gx", speed);
    }

    private void showSleepTimerMenu() {
        String[] labels = {"Mati", "5 menit", "10 menit", "15 menit",
                "30 menit", "45 menit", "60 menit"};
        int[] minutes = {0, 5, 10, 15, 30, 45, 60};
        new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle("Timer tidur")
                .setItems(labels, (dialog, which) -> {
                    if (service == null) return;
                    service.setSleepTimerMinutes(minutes[which]);
                    toast(minutes[which] == 0 ? "Timer tidur mati."
                            : "Musik berhenti dalam " + minutes[which] + " menit.");
                    if (detailOverlay.getVisibility() == View.VISIBLE
                            && !detailStack.isEmpty()) detailStack.peek().run();
                })
                .show();
    }

    private void showSpeedMenu() {
        float[] speeds = {0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f};
        String[] labels = new String[speeds.length];
        for (int i = 0; i < speeds.length; i++) {
            labels[i] = speedText(speeds[i]) + (speeds[i] == 1f ? " (normal)" : "");
        }
        new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle("Kecepatan putar")
                .setItems(labels, (dialog, which) -> {
                    if (service == null) return;
                    service.setPlaybackSpeed(speeds[which]);
                    toast("Kecepatan " + speedText(speeds[which]) + ".");
                    if (detailOverlay.getVisibility() == View.VISIBLE
                            && !detailStack.isEmpty()) detailStack.peek().run();
                })
                .show();
    }

    /**
     * Tidak suka: simpan lokal, cabut dari favorit, saring dari
     * radio/campuran/pilihan cepat. Kalau lagu itu sedang diputar,
     * langsung dilewati.
     */
    private void dislikeTrack(Track track) {
        boolean now = store.toggleDislike(track);
        if (now) {
            toast("Oke, lagu ini tidak akan disarankan lagi.");
            if (service != null && track.equals(service.current())) {
                if (service.queue().size() > 1) service.next(true);
                else service.pause();
            }
        } else {
            toast("Tidak suka dibatalkan.");
        }
        if (tab.equals("pustaka")) renderLibrary();
        refreshAll();
    }

    private void showTrackMenu(Track track, List<Track> items, int idx) {
        showTrackMenu(track, items, idx, null);
    }

    /** Menu lagu lengkap di semua daftar. Semua pilihan jalan. */
    private void showTrackMenu(Track track, List<Track> items, int idx,
                               String playlistId) {
        boolean fav = store.isFavorite(track);
        boolean disliked = store.isDisliked(track);
        List<String> options = new ArrayList<>();
        options.add("Putar");
        options.add("Putar berikutnya");
        options.add("Tambah ke antrean");
        options.add("Tambah ke playlist");
        options.add("Mulai radio");
        options.add("Ke halaman artis");
        options.add(fav ? "Hapus dari favorit" : "Tambah ke favorit");
        options.add(store.isDownloaded(track)
                ? "Hapus unduhan" : "Unduh buat offline");
        options.add(disliked ? "Batalkan tidak suka" : "Tidak suka");
        if (playlistId != null) options.add("Hapus dari playlist");
        options.add("Bagikan");
        new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle(track.title)
                .setItems(options.toArray(new String[0]), (dialog, which) -> {
                    String pick = options.get(which);
                    switch (pick) {
                        case "Putar":
                            playFrom(items, idx);
                            break;
                        case "Putar berikutnya":
                            if (service != null) {
                                service.enqueueNext(track);
                                toast("\"" + track.title + "\" diputar berikutnya.");
                            }
                            break;
                        case "Tambah ke antrean":
                            if (service != null) {
                                service.enqueue(track);
                                toast("\"" + track.title + "\" masuk antrean.");
                            }
                            break;
                        case "Tambah ke playlist":
                            showAddToPlaylist(track);
                            break;
                        case "Mulai radio":
                            startRadio(track);
                            break;
                        case "Ke halaman artis":
                            if (playerOverlay.getVisibility() == View.VISIBLE) {
                                hidePlayer();
                            }
                            openArtist(track.artist, track.cover);
                            break;
                        case "Tambah ke favorit":
                        case "Hapus dari favorit": {
                            boolean now = store.toggleFavorite(track);
                            toast(now ? "Masuk favorit." : "Dihapus dari favorit.");
                            syncSoon();
                            if (tab.equals("pustaka")) renderLibrary();
                            refreshAll();
                            break;
                        }
                        case "Unduh buat offline":
                            downloadTrack(track);
                            break;
                        case "Hapus unduhan":
                            deleteDownload(track);
                            break;
                        case "Tidak suka":
                        case "Batalkan tidak suka":
                            dislikeTrack(track);
                            break;
                        case "Hapus dari playlist":
                            if (store.removeFromPlaylist(playlistId, track)) {
                                toast("Dihapus dari playlist.");
                                if (!detailStack.isEmpty()) detailStack.peek().run();
                                if (tab.equals("pustaka")) renderLibrary();
                            }
                            break;
                        case "Bagikan":
                            shareTrack(track);
                            break;
                        default:
                            break;
                    }
                })
                .show();
    }

    private void shareTrack(Track track) {
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_TEXT,
                track.title + " - " + track.artist + "\nDiputar di Rido Music");
        startActivity(Intent.createChooser(send, "Bagikan lagu"));
    }

    private void playFrom(List<Track> items, int idx) {
        if (service == null) {
            toast("Pemutar belum siap, coba lagi sebentar.");
            return;
        }
        Track track = items.get(idx);
        if (track.equals(service.current())
                && (service.isLoading() || service.isPlaying() || service.durationMs() > 0)) {
            showPlayer();
            return;
        }
        List<Track> queue = new ArrayList<>();
        for (Track t : items) queue.add(preferDownloaded(t));
        service.playQueue(queue, idx);
        showPlayer();
    }

    // ================= v12: bantu pencarian =================

    /** Indeks suasana dari query dasarnya, -1 kalau bukan suasana. */
    private int moodIndexForQuery(String query) {
        if (query == null) return -1;
        for (int i = 0; i < MOODS.length; i++) {
            if (MOODS[i][1].equals(query)) return i;
        }
        return -1;
    }

    /** Query rak Beranda yang termasuk suasana dipetakan ke suasana dasar. */
    private String moodQueryForShelf(String query) {
        if (moodIndexForQuery(query) >= 0) return query;
        if ("lagu galau indonesia terbaru".equals(query)) return MOODS[3][1];
        if ("lagu akustik indonesia santai".equals(query)) return MOODS[1][1];
        if ("rock legendaris indonesia".equals(query)) return MOODS[7][1];
        return null;
    }

    /**
     * Lagu suasana segar teracak: dua varian query suasana yang sama
     * dipilih acak, hasilnya digabung, didedupe, diacak, dan lagu yang
     * baru saja tampil didorong ke belakang. Galau tetap galau,
     * Semangat tetap semangat, tapi isinya ganti tiap refresh.
     * Callback selalu di UI thread.
     */
    private void searchMoodFresh(String moodQuery, Api.SearchCallback cb) {
        int idx = moodIndexForQuery(moodQuery);
        if (idx < 0) {
            Api.search(moodQuery, new Api.SearchCallback() {
                @Override
                public void onResult(List<Track> items) {
                    List<Track> shuffled = new ArrayList<>(items);
                    java.util.Collections.shuffle(shuffled, moodRandom);
                    runOnUiThread(() -> cb.onResult(shuffled));
                }

                @Override
                public void onError(String message) {
                    runOnUiThread(() -> cb.onError(message));
                }
            });
            return;
        }
        String[] variants = MOOD_VARIANTS[idx];
        int first = moodRandom.nextInt(variants.length);
        int second = moodRandom.nextInt(variants.length - 1);
        if (second >= first) second++;
        final String q1 = variants[first];
        final String q2 = variants[second];
        Api.search(q1, new Api.SearchCallback() {
            @Override
            public void onResult(List<Track> items1) {
                Api.search(q2, new Api.SearchCallback() {
                    @Override
                    public void onResult(List<Track> items2) {
                        runOnUiThread(() -> cb.onResult(
                                mergeMoodTracks(moodQuery, items1, items2)));
                    }

                    @Override
                    public void onError(String message) {
                        // Satu varian gagal, varian lain tetap dipakai.
                        runOnUiThread(() -> cb.onResult(
                                mergeMoodTracks(moodQuery, items1, null)));
                    }
                });
            }

            @Override
            public void onError(String message) {
                Api.search(q2, new Api.SearchCallback() {
                    @Override
                    public void onResult(List<Track> items2) {
                        runOnUiThread(() -> cb.onResult(
                                mergeMoodTracks(moodQuery, items2, null)));
                    }

                    @Override
                    public void onError(String message2) {
                        runOnUiThread(() -> cb.onError(message2));
                    }
                });
            }
        });
    }

    /**
     * Lagu dangdut/koplo: tempatnya playlist Dangdut sendiri.
     * Di Galau dan suasana lain wajib tidak ada, perintah user.
     */
    private boolean isDangdutTrack(Track t) {
        String hay = (t.title + " " + t.artist).toLowerCase(Locale.US);
        String[] keywords = {"dangdut", "koplo", "jaipong", "campursari",
                "tarling", "jaranan", "kendang", "pantura"};
        for (String k : keywords) if (hay.contains(k)) return true;
        String[] artists = {"evie tamala", "denny caknan", "happy asmara",
                "nella kharisma", "via vallen", "gilga sahid", "ndarboy",
                "farel prayoga", "difarina indra", "lala widy", "yeni inka",
                "dike sabrina", "shinta arsinta", "jihan audy",
                "tasya rosmala", "erie suzan", "mansyur s", "rhoma irama",
                "elvy sukaesih", "rita sugiarto", "inul daratista",
                "ayu ting ting", "zaskia gotik", "cita citata",
                "siti badriah", "wika salim", "dewi perssik",
                "uut permatasari", "ikke nurjanah", "camelia malik",
                "meggy z", "hamdan att", "lesti kejora", "slemanreceh",
                "arneta julia", "safira inema", "della monica"};
        for (String a : artists) if (hay.contains(a)) return true;
        return false;
    }

    private List<Track> mergeMoodTracks(String moodQuery,
                                        List<Track> a, List<Track> b) {
        // Dangdut hanya boleh di suasana Dangdut (indeks 5).
        boolean allowDangdut = moodIndexForQuery(moodQuery) == 5;
        List<Track> merged = new ArrayList<>();
        Set<String> seen = new java.util.HashSet<>();
        if (a != null) for (Track t : a) {
            if (!allowDangdut && isDangdutTrack(t)) continue;
            if (seen.add(t.id)) merged.add(t);
        }
        if (b != null) for (Track t : b) {
            if (!allowDangdut && isDangdutTrack(t)) continue;
            if (seen.add(t.id)) merged.add(t);
        }
        java.util.Collections.shuffle(merged, moodRandom);
        // Lagu yang tampil di refresh sebelumnya didorong ke belakang,
        // jadi yang di depan benar-benar lagu lain.
        Set<String> last = lastMoodIds.get(moodQuery);
        if (last != null && !last.isEmpty()) {
            merged.sort((x, y) -> Boolean.compare(
                    last.contains(x.id), last.contains(y.id)));
        }
        if (merged.size() > 20) merged = new ArrayList<>(merged.subList(0, 20));
        Set<String> now = new java.util.HashSet<>();
        for (Track t : merged) now.add(t.id);
        lastMoodIds.put(moodQuery, now);
        return merged;
    }

    /** Pencarian dengan cache sesi, dipakai halaman detail/radio/rak. */
    private void cachedSearch(String query, Api.SearchCallback cb) {
        List<Track> cached = shelfCache.get(query);
        if (cached != null) {
            cb.onResult(new ArrayList<>(cached));
            return;
        }
        Api.search(query, new Api.SearchCallback() {
            @Override
            public void onResult(List<Track> items) {
                shelfCache.put(query, items);
                runOnUiThread(() -> cb.onResult(new ArrayList<>(items)));
            }

            @Override
            public void onError(String message) {
                runOnUiThread(() -> cb.onError(message));
            }
        });
    }

    /** Buang duplikat dan lagu yang di-dislike user. */
    private List<Track> cleanTracks(List<Track> items, String excludeId) {
        List<Track> out = new ArrayList<>();
        Set<String> seen = new java.util.HashSet<>();
        Set<String> disliked = store.dislikedIds();
        for (Track t : items) {
            if (t.id.equals(excludeId) || disliked.contains(t.id)) continue;
            if (seen.add(t.id)) out.add(t);
        }
        return out;
    }

    private void playShuffled(List<Track> tracks) {
        if (tracks == null || tracks.isEmpty()) {
            toast("Belum ada lagu buat diputar.");
            return;
        }
        List<Track> shuffled = new ArrayList<>(tracks);
        java.util.Collections.shuffle(shuffled);
        playFrom(shuffled, 0);
    }

    // ================= v12: overlay detail =================

    private FrameLayout buildDetailOverlay() {
        FrameLayout overlay = new FrameLayout(this);
        overlay.setBackgroundColor(BG);
        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        detailBody = new LinearLayout(this);
        detailBody.setOrientation(LinearLayout.VERTICAL);
        detailBody.setPadding(0, 0, 0, dp(32));
        scroll.addView(detailBody);
        overlay.addView(scroll, new FrameLayout.LayoutParams(-1, -1));
        return overlay;
    }

    /** Buka halaman detail baru di atas tumpukan. */
    private void openDetail(Runnable renderer) {
        detailStack.push(renderer);
        detailOverlay.setVisibility(View.VISIBLE);
        detailOverlay.setAlpha(0f);
        detailOverlay.setTranslationX(dp(32));
        detailOverlay.animate().alpha(1f).translationX(0f)
                .setDuration(260).setInterpolator(EASE).start();
        renderer.run();
    }

    /** Mundur selangkah; halaman terakhir ditutup. */
    private void popDetail() {
        if (!detailStack.isEmpty()) detailStack.pop();
        if (detailStack.isEmpty()) {
            closeDetail();
        } else {
            detailStack.peek().run();
        }
    }

    private void closeDetail() {
        detailStack.clear();
        detailOverlay.animate().alpha(0f).translationX(dp(32))
                .setDuration(200).setInterpolator(EASE)
                .withEndAction(() -> detailOverlay.setVisibility(View.GONE)).start();
    }

    /** Kepala halaman detail: tombol kembali + judul kecil. */
    private View detailHeader(String title) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(8), dp(12), dp(16), dp(4));
        IconView back = new IconView(this, IconView.CHEVRON_LEFT);
        back.setColor(TEXT);
        back.setContentDescription("Kembali");
        back.setOnClickListener(v -> popDetail());
        pressable(back);
        row.addView(back, new LinearLayout.LayoutParams(dp(44), dp(44)));
        TextView label = text(title, 15, TEXT, true);
        label.setSingleLine(true);
        label.setEllipsize(TextUtils.TruncateAt.END);
        row.addView(label, new LinearLayout.LayoutParams(0, -2, 1f));
        return row;
    }

    /** Tombol pil aksi halaman detail. */
    private TextView pillButton(String label, boolean primary,
                                View.OnClickListener click) {
        TextView btn = text(label, 14, primary ? Color.BLACK : TEXT, true);
        btn.setGravity(Gravity.CENTER);
        btn.setPadding(dp(18), dp(11), dp(18), dp(11));
        btn.setBackground(rounded(primary ? TEXT : SURFACE2, 999));
        btn.setOnClickListener(click);
        pressable(btn);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.rightMargin = dp(8);
        btn.setLayoutParams(lp);
        return btn;
    }

    private View actionRow(View... buttons) {
        HorizontalScrollView scroll = new HorizontalScrollView(this);
        scroll.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(dp(16), dp(16), dp(8), dp(8));
        for (View b : buttons) row.addView(b);
        scroll.addView(row);
        return scroll;
    }

    // ================= v12: radio =================

    /** Radio dari satu lagu: lagu itu dulu, lalu lagu mirip. */
    private void startRadio(Track seed) {
        toast("Membuat radio dari \"" + seed.title + "\"…");
        String query = "lagu mirip " + seed.artist + " " + seed.title;
        cachedSearch(query, new Api.SearchCallback() {
            @Override
            public void onResult(List<Track> items) {
                List<Track> related = cleanTracks(items, seed.id);
                if (related.size() >= 3) {
                    List<Track> queue = new ArrayList<>();
                    queue.add(seed);
                    queue.addAll(related);
                    playFrom(queue, 0);
                    toast("Radio " + seed.artist + " jalan.");
                } else {
                    radioFallback(seed, related);
                }
            }

            @Override
            public void onError(String message) {
                radioFallback(seed, new ArrayList<>());
            }
        });
    }

    private void radioFallback(Track seed, List<Track> have) {
        cachedSearch(seed.artist, new Api.SearchCallback() {
            @Override
            public void onResult(List<Track> items) {
                List<Track> merged = new ArrayList<>(have);
                Set<String> seen = new java.util.HashSet<>();
                seen.add(seed.id);
                for (Track t : merged) seen.add(t.id);
                for (Track t : cleanTracks(items, seed.id)) {
                    if (seen.add(t.id)) merged.add(t);
                }
                if (merged.isEmpty()) {
                    toast("Radio belum ketemu lagu terkait. Coba lagi sebentar.");
                    return;
                }
                List<Track> queue = new ArrayList<>();
                queue.add(seed);
                queue.addAll(merged);
                playFrom(queue, 0);
                toast("Radio " + seed.artist + " jalan.");
            }

            @Override
            public void onError(String message) {
                toast("Radio gagal dibuat: " + message);
            }
        });
    }

    /** Radio artis: lagu teratas artis + yang mirip, tanpa dislike. */
    private void startArtistRadio(String artist) {
        toast("Membuat radio " + artist + "…");
        cachedSearch(artist, new Api.SearchCallback() {
            @Override
            public void onResult(List<Track> items) {
                List<Track> queue = cleanTracks(items, "");
                if (queue.isEmpty()) {
                    toast("Radio " + artist + " belum ketemu lagunya.");
                    return;
                }
                playFrom(queue, 0);
                toast("Radio " + artist + " jalan.");
            }

            @Override
            public void onError(String message) {
                toast("Radio gagal dibuat: " + message);
            }
        });
    }

    // ================= v12: halaman artis =================

    private void openArtist(String artist, String cover) {
        if (artist == null || artist.trim().isEmpty()
                || artist.equals("Artis tidak diketahui")) {
            toast("Nama artis lagu ini tidak diketahui.");
            return;
        }
        final String name = artist.trim();
        openDetail(() -> renderArtist(name, cover));
    }

    private void renderArtist(String name, String cover) {
        detailBody.removeAllViews();
        detailBody.addView(detailHeader("Artis"));
        final List<Track>[] topHolder = new List[]{new ArrayList<>()};

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.VERTICAL);
        head.setGravity(Gravity.CENTER_HORIZONTAL);
        head.setPadding(dp(24), dp(16), dp(24), 0);
        ImageView photo = coverView(dp(144), 72);
        head.addView(photo, new LinearLayout.LayoutParams(dp(144), dp(144)));
        if (cover != null && !cover.isEmpty()) {
            loadCoverInto(photo, cover.replaceAll("=w\\d+-h\\d+", "=w360-h360"));
        }
        TextView title = text(name, 28, TEXT, true);
        title.setTypeface(Assets.extrabold(this));
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, dp(16), 0, 0);
        head.addView(title);
        head.addView(text("Artis", 13, MUTED, false));
        detailBody.addView(head);

        final TextView[] followBtn = new TextView[1];
        followBtn[0] = pillButton(store.isFollowing(name)
                        ? "Berhenti mengikuti" : "Ikuti",
                !store.isFollowing(name), v -> {
                    String cov = cover;
                    if ((cov == null || cov.isEmpty()) && !topHolder[0].isEmpty()) {
                        cov = topHolder[0].get(0).cover;
                    }
                    boolean now = store.toggleFollow(name, cov);
                    followBtn[0].setText(now ? "Berhenti mengikuti" : "Ikuti");
                    followBtn[0].setBackground(rounded(now ? SURFACE2 : TEXT, 999));
                    followBtn[0].setTextColor(now ? TEXT : Color.BLACK);
                    toast(now ? "Mengikuti " + name + "."
                            : "Berhenti mengikuti " + name + ".");
                    if (tab.equals("pustaka")) renderLibrary();
                });
        detailBody.addView(actionRow(
                pillButton("Putar acak", true, v -> {
                    if (topHolder[0].isEmpty()) toast("Lagu teratas masih dimuat…");
                    else playShuffled(topHolder[0]);
                }),
                followBtn[0],
                pillButton("Radio artis", false, v -> startArtistRadio(name))));

        detailBody.addView(sectionTitle("Lagu teratas", ""));
        LinearLayout topBox = new LinearLayout(this);
        topBox.setOrientation(LinearLayout.VERTICAL);
        topBox.addView(quickPlaceholder());
        detailBody.addView(topBox);
        cachedSearch(name, new Api.SearchCallback() {
            @Override
            public void onResult(List<Track> items) {
                // Lagu teratas = hasil yang artisnya memang dia dulu.
                List<Track> mine = new ArrayList<>();
                List<Track> rest = new ArrayList<>();
                for (Track t : items) {
                    if (t.artist.equalsIgnoreCase(name)) mine.add(t);
                    else rest.add(t);
                }
                mine.addAll(rest);
                topHolder[0] = mine;
                topBox.removeAllViews();
                if (mine.isEmpty()) {
                    topBox.addView(emptyText("Belum ada lagu buat artis ini."));
                    return;
                }
                if ((cover == null || cover.isEmpty()) && !mine.get(0).cover.isEmpty()) {
                    loadCoverInto(photo, mine.get(0).coverSized(360));
                }
                for (int i = 0; i < mine.size(); i++) {
                    topBox.addView(trackRow(mine, i, true));
                }
            }

            @Override
            public void onError(String message) {
                topBox.removeAllViews();
                topBox.addView(errorRow(message, v -> renderArtist(name, cover)));
            }
        });

        detailBody.addView(sectionTitle("Album", "Dari hasil pencarian"));
        LinearLayout albumBox = new LinearLayout(this);
        albumBox.setOrientation(LinearLayout.VERTICAL);
        albumBox.addView(shelfPlaceholder());
        detailBody.addView(albumBox);

        detailBody.addView(sectionTitle("Single & EP", "Dari hasil pencarian"));
        LinearLayout singleBox = new LinearLayout(this);
        singleBox.setOrientation(LinearLayout.VERTICAL);
        singleBox.addView(shelfPlaceholder());
        detailBody.addView(singleBox);
        cachedSearch("single " + name, new Api.SearchCallback() {
            @Override
            public void onResult(List<Track> items) {
                singleBox.removeAllViews();
                if (items.isEmpty()) {
                    singleBox.addView(emptyText("Belum ada single ketemu."));
                    return;
                }
                singleBox.addView(albumCardRow(items, "Single"));
            }

            @Override
            public void onError(String message) {
                singleBox.removeAllViews();
                singleBox.addView(errorRow(message,
                        v -> renderArtist(name, cover)));
            }
        });

        detailBody.addView(sectionTitle("Artis mirip", ""));
        LinearLayout similarBox = new LinearLayout(this);
        similarBox.setOrientation(LinearLayout.VERTICAL);
        similarBox.addView(quickPlaceholder());
        detailBody.addView(similarBox);
        cachedSearch("lagu mirip " + name, new Api.SearchCallback() {
            @Override
            public void onResult(List<Track> items) {
                similarBox.removeAllViews();
                Set<String> seen = new java.util.HashSet<>();
                seen.add(name.toLowerCase(Locale.US));
                int shown = 0;
                for (Track t : items) {
                    if (shown >= 6) break;
                    if (seen.add(t.artist.toLowerCase(Locale.US))) {
                        similarBox.addView(
                                artistListRow(t.artist, t.cover, "Artis"));
                        shown++;
                    }
                }
                if (shown == 0) {
                    similarBox.addView(emptyText("Belum ada artis mirip ketemu."));
                }
            }

            @Override
            public void onError(String message) {
                similarBox.removeAllViews();
                similarBox.addView(errorRow(message,
                        v -> renderArtist(name, cover)));
            }
        });

        detailBody.addView(sectionTitle("Tentang artis", ""));
        TextView about = text(name + " di Rido Music dibangun dari hasil "
                + "pencarian API RidoTools, bukan biografi resmi. Lagu "
                + "teratas, album, dan single di halaman ini adalah hasil "
                + "pencarian yang berkaitan dengan " + name + ". "
                + (store.isFollowing(name)
                        ? "Lu mengikuti artis ini; rilisan barunya muncul "
                                + "di Beranda."
                        : "Ketuk Ikuti biar rilisan barunya muncul di Beranda."),
                14, MUTED, false);
        about.setPadding(dp(16), 0, dp(16), dp(8));
        about.setLineSpacing(0, 1.35f);
        detailBody.addView(about);
        cachedSearch("album " + name, new Api.SearchCallback() {
            @Override
            public void onResult(List<Track> items) {
                albumBox.removeAllViews();
                if (items.isEmpty()) {
                    albumBox.addView(emptyText("Belum ada album ketemu."));
                    return;
                }
                albumBox.addView(albumCardRow(items));
            }

            @Override
            public void onError(String message) {
                albumBox.removeAllViews();
                albumBox.addView(errorRow(message, v -> renderArtist(name, cover)));
            }
        });
    }

    private View albumCardRow(List<Track> items) {
        return albumCardRow(items, "Album");
    }

    /** Baris kartu album/single dari hasil pencarian. Ketuk = halaman album. */
    private View albumCardRow(List<Track> items, String kindLabel) {
        HorizontalScrollView scroll = new HorizontalScrollView(this);
        scroll.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(dp(16), 0, dp(8), 0);
        for (Track track : items) {
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            ImageView cover = coverView(dp(148), 12);
            card.addView(cover, new LinearLayout.LayoutParams(dp(148), dp(148)));
            loadCoverInto(cover, track.coverSized(360));
            TextView title = text(track.title, 15, TEXT, true);
            title.setMaxLines(2);
            title.setEllipsize(TextUtils.TruncateAt.END);
            title.setPadding(0, dp(8), 0, 0);
            card.addView(title);
            TextView sub = text(kindLabel + " • " + track.artist, 12, MUTED, false);
            sub.setSingleLine(true);
            sub.setEllipsize(TextUtils.TruncateAt.END);
            card.addView(sub);
            card.setOnClickListener(v ->
                    openAlbum(track.title, track.artist, track.cover, null));
            pressable(card);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(148), -2);
            lp.rightMargin = dp(12);
            row.addView(card, lp);
        }
        scroll.addView(row);
        return scroll;
    }

    // ================= v12: halaman album / koleksi / playlist =================

    private void openAlbum(String title, String artist, String cover,
                           List<Track> knownTracks) {
        openDetail(() -> renderCollection(title, "Album • " + artist, cover, null,
                knownTracks, title + " " + artist, artist, null));
    }

    private void openPlaylist(String playlistId) {
        openDetail(() -> {
            Store.Playlist p = store.playlistById(playlistId);
            if (p == null) {
                detailBody.removeAllViews();
                detailBody.addView(detailHeader("Playlist"));
                detailBody.addView(emptyText("Playlist ini sudah tidak ada."));
                return;
            }
            String cover = p.tracks.isEmpty() ? "" : p.tracks.get(0).cover;
            renderCollection(p.name, "Playlist • " + p.tracks.size() + " lagu",
                    cover, "playlist_favorites.jpg",
                    new ArrayList<>(p.tracks), null, null, playlistId);
        });
    }

    /**
     * Halaman koleksi generik: album (dari pencarian), playlist
     * buatan sendiri, suasana. Semua tombolnya jalan beneran.
     */
    private void renderCollection(String title, String subtitle, String cover,
                                  String artFile, List<Track> knownTracks,
                                  String query, String albumArtist,
                                  String playlistId) {
        detailBody.removeAllViews();
        detailBody.addView(detailHeader(playlistId != null ? "Playlist"
                : albumArtist != null ? "Album" : title));
        final List<Track>[] holder = new List[]{
                knownTracks == null ? new ArrayList<>() : new ArrayList<>(knownTracks)};

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.VERTICAL);
        head.setGravity(Gravity.CENTER_HORIZONTAL);
        head.setPadding(dp(24), dp(16), dp(24), 0);
        ImageView art;
        if (cover != null && !cover.isEmpty()) {
            art = coverView(dp(200), 16);
            loadCoverInto(art, cover.replaceAll("=w\\d+-h\\d+", "=w544-h544"));
        } else if (artFile != null) {
            art = artworkView(artFile, 16);
        } else {
            art = coverView(dp(200), 16);
        }
        head.addView(art, new LinearLayout.LayoutParams(dp(200), dp(200)));
        TextView titleView = text(title, 26, TEXT, true);
        titleView.setTypeface(Assets.extrabold(this));
        titleView.setGravity(Gravity.CENTER);
        titleView.setPadding(0, dp(16), 0, 0);
        head.addView(titleView);
        boolean moodPage = playlistId == null && albumArtist == null
                && moodIndexForQuery(query) >= 0;
        TextView subView = text(moodPage
                ? "Suasana " + title + " \u2022 ketuk Acak ulang buat lagu lain"
                : subtitle, 13, MUTED, false);
        subView.setGravity(Gravity.CENTER);
        subView.setPadding(0, dp(4), 0, 0);
        head.addView(subView);
        if (albumArtist != null) {
            TextView note = text("Isi album dari hasil pencarian API, "
                    + "bukan katalog resmi label.", 12, FAINT, false);
            note.setGravity(Gravity.CENTER);
            note.setPadding(dp(16), dp(8), dp(16), 0);
            head.addView(note);
        }
        detailBody.addView(head);

        List<View> actions = new ArrayList<>();
        actions.add(pillButton("Putar semua", true, v -> {
            if (holder[0].isEmpty()) toast("Lagunya masih dimuat…");
            else playFrom(new ArrayList<>(holder[0]), 0);
        }));
        actions.add(pillButton("Acak", false, v -> {
            if (holder[0].isEmpty()) toast("Lagunya masih dimuat…");
            else playShuffled(holder[0]);
        }));
        actions.add(pillButton("Tambah ke antrean", false, v -> {
            if (holder[0].isEmpty() || service == null) {
                toast("Lagunya masih dimuat…");
                return;
            }
            int added = service.appendToQueue(new ArrayList<>(holder[0]));
            toast(added + " lagu masuk antrean.");
        }));
        if (albumArtist != null) {
            final TextView[] saveBtn = new TextView[1];
            boolean saved = store.isAlbumSaved(title, albumArtist);
            saveBtn[0] = pillButton(saved ? "Tersimpan" : "Simpan album", false, v -> {
                if (!store.isAlbumSaved(title, albumArtist) && holder[0].isEmpty()) {
                    toast("Lagunya masih dimuat, sebentar lagi ya.");
                    return;
                }
                boolean now = store.toggleSavedAlbum(title, albumArtist, cover,
                        new ArrayList<>(holder[0]));
                saveBtn[0].setText(now ? "Tersimpan" : "Simpan album");
                toast(now ? "Album disimpan ke Pustaka."
                        : "Album dihapus dari simpanan.");
                if (tab.equals("pustaka")) renderLibrary();
            });
            actions.add(saveBtn[0]);
            actions.add(pillButton("Ke artis", false,
                    v -> openArtist(albumArtist, cover)));
        }
        final boolean isMood = playlistId == null && albumArtist == null
                && moodIndexForQuery(query) >= 0;
        if (isMood) {
            actions.add(pillButton("Acak ulang", false, v -> {
                toast(title + " diacak ulang, lagunya ganti.");
                renderCollection(title, subtitle, cover, artFile, null,
                        query, albumArtist, playlistId);
            }));
        }
        if (playlistId != null) {
            actions.add(pillButton("Tambah lagu", false,
                    v -> showAddSongToPlaylist(playlistId)));
            actions.add(pillButton("Ganti nama", false,
                    v -> showRenamePlaylist(playlistId)));
            actions.add(pillButton("Hapus playlist", false,
                    v -> confirmDeletePlaylist(playlistId, title)));
        }
        detailBody.addView(actionRow(actions.toArray(new View[0])));

        LinearLayout listBox = new LinearLayout(this);
        listBox.setOrientation(LinearLayout.VERTICAL);
        detailBody.addView(listBox);
        Runnable renderList = () -> {
            listBox.removeAllViews();
            if (holder[0].isEmpty()) {
                listBox.addView(emptyState(playlistId != null
                                ? "Playlist ini masih kosong.\nTambah lagu dari menu titik tiga lagu mana pun."
                                : "Belum ada lagu di sini.",
                        "empty_library.jpg"));
                return;
            }
            for (int i = 0; i < holder[0].size(); i++) {
                listBox.addView(trackRow(holder[0], i, true, playlistId));
            }
        };
        if (knownTracks != null && (!knownTracks.isEmpty() || query == null)) {
            renderList.run();
        } else {
            listBox.addView(quickPlaceholder());
            Api.SearchCallback collectionCb = new Api.SearchCallback() {
                @Override
                public void onResult(List<Track> items) {
                    holder[0] = new ArrayList<>(items);
                    renderList.run();
                }

                @Override
                public void onError(String message) {
                    listBox.removeAllViews();
                    listBox.addView(errorRow(message, v -> renderCollection(
                            title, subtitle, cover, artFile, null, query,
                            albumArtist, playlistId)));
                }
            };
            // Halaman suasana selalu segar teracak, album pakai cache.
            if (isMood) searchMoodFresh(query, collectionCb);
            else cachedSearch(query, collectionCb);
        }
    }

    // ================= v12: playlist CRUD =================

    private void showCreatePlaylist(List<Track> initial, Runnable after) {
        EditText input = authField("Nama playlist", false);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(24), dp(8), dp(24), 0);
        box.addView(input);
        AlertDialog textDialog = new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle("Playlist baru")
                .setView(box)
                .setPositiveButton("Buat", (dialog, which) -> {
                    String name = input.getText().toString().trim();
                    if (name.isEmpty()) {
                        toast("Nama playlist tidak boleh kosong.");
                        return;
                    }
                    Store.Playlist p = store.createPlaylist(name, initial);
                    toast("Playlist \"" + p.name + "\" dibuat"
                            + (initial == null || initial.isEmpty() ? "."
                            : " dengan " + p.tracks.size() + " lagu."));
                    if (tab.equals("pustaka")) renderLibrary();
                    if (after != null) after.run();
                })
                .setNegativeButton("Batal", null)
                .create();
        hideChromeForDialog(textDialog);
        textDialog.show();
        input.requestFocus();
    }

    private void showRenamePlaylist(String playlistId) {
        Store.Playlist p = store.playlistById(playlistId);
        if (p == null) return;
        EditText input = authField("Nama playlist", false);
        input.setText(p.name);
        input.setSelection(p.name.length());
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(24), dp(8), dp(24), 0);
        box.addView(input);
        AlertDialog textDialog = new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle("Ganti nama playlist")
                .setView(box)
                .setPositiveButton("Simpan", (dialog, which) -> {
                    if (store.renamePlaylist(playlistId,
                            input.getText().toString())) {
                        toast("Nama playlist diganti.");
                        // Gambar ulang halaman playlist yang sedang dibuka.
                        if (!detailStack.isEmpty()) detailStack.peek().run();
                        if (tab.equals("pustaka")) renderLibrary();
                    } else {
                        toast("Nama playlist tidak boleh kosong.");
                    }
                })
                .setNegativeButton("Batal", null)
                .create();
        hideChromeForDialog(textDialog);
        textDialog.show();
        input.requestFocus();
    }

    private void confirmDeletePlaylist(String playlistId, String name) {
        new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle("Hapus playlist?")
                .setMessage("\"" + name + "\" dan daftar lagunya dihapus "
                        + "dari HP ini. Lagunya sendiri tetap bisa dicari lagi.")
                .setPositiveButton("Hapus", (dialog, which) -> {
                    if (store.deletePlaylist(playlistId)) {
                        toast("Playlist dihapus.");
                        popDetail();
                        if (tab.equals("pustaka")) renderLibrary();
                    }
                })
                .setNegativeButton("Batal", null)
                .show();
    }

    /** Pilih playlist tujuan buat satu lagu, atau buat baru sekalian. */
    private void showAddToPlaylist(Track track) {
        List<Store.Playlist> all = store.playlists();
        List<String> labels = new ArrayList<>();
        labels.add("Playlist baru…");
        for (Store.Playlist p : all) {
            labels.add(p.name + " (" + p.tracks.size() + " lagu)");
        }
        new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle("Tambah ke playlist")
                .setItems(labels.toArray(new String[0]), (dialog, which) -> {
                    if (which == 0) {
                        showCreatePlaylist(
                                java.util.Collections.singletonList(track), null);
                        return;
                    }
                    Store.Playlist p = all.get(which - 1);
                    boolean added = store.addToPlaylist(p.id, track);
                    toast(added ? "Masuk playlist \"" + p.name + "\"."
                            : "Lagu ini sudah ada di \"" + p.name + "\".");
                    if (tab.equals("pustaka")) renderLibrary();
                })
                .show();
    }

    /** Tambah lagu ke playlist dari pencarian cepat. */
    private void showAddSongToPlaylist(String playlistId) {
        EditText input = authField("Cari lagu atau artis", false);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(24), dp(8), dp(24), 0);
        box.addView(input);
        AlertDialog textDialog = new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle("Tambah lagu")
                .setView(box)
                .setPositiveButton("Cari", (dialog, which) -> {
                    String q = input.getText().toString().trim();
                    if (q.isEmpty()) return;
                    toast("Mencari \"" + q + "\"…");
                    cachedSearch(q, new Api.SearchCallback() {
                        @Override
                        public void onResult(List<Track> items) {
                            if (items.isEmpty()) {
                                toast("Tidak ada hasil buat \"" + q + "\".");
                                return;
                            }
                            List<String> labels = new ArrayList<>();
                            for (Track t : items) {
                                labels.add(t.title + " — " + t.artist);
                            }
                            new AlertDialog.Builder(MainActivity.this,
                                    android.R.style.Theme_Material_Dialog_Alert)
                                    .setTitle("Pilih lagu")
                                    .setItems(labels.toArray(new String[0]),
                                            (d2, which2) -> {
                                                Track picked = items.get(which2);
                                                boolean added = store.addToPlaylist(
                                                        playlistId, picked);
                                                toast(added
                                                        ? "\"" + picked.title
                                                        + "\" masuk playlist."
                                                        : "Lagu ini sudah ada di playlist.");
                                                if (!detailStack.isEmpty()) {
                                                    detailStack.peek().run();
                                                }
                                            })
                                    .show();
                        }

                        @Override
                        public void onError(String message) {
                            toast(message);
                        }
                    });
                })
                .setNegativeButton("Batal", null)
                .create();
        hideChromeForDialog(textDialog);
        textDialog.show();
        input.requestFocus();
    }

    // ================= v12: Jelajahi =================

    private View buildExplore() {
        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(0, 0, 0, dp(24));
        col.addView(topBar("Jelajahi", false));
        exploreBody = new LinearLayout(this);
        exploreBody.setOrientation(LinearLayout.VERTICAL);
        col.addView(exploreBody);
        scroll.addView(col);
        return scroll;
    }

    private void loadExplore() {
        exploreLoaded = true;
        exploreBody.removeAllViews();

        // Charts paling atas: daftar bernomor dari pencarian chart.
        exploreBody.addView(sectionTitleAction("Charts",
                "Top lagu Indonesia", "Lihat semua", this::openCharts));
        LinearLayout chartBox = new LinearLayout(this);
        chartBox.setOrientation(LinearLayout.VERTICAL);
        chartBox.addView(quickPlaceholder());
        exploreBody.addView(chartBox);
        cachedSearch("tangga lagu indonesia terpopuler", new Api.SearchCallback() {
            @Override
            public void onResult(List<Track> items) {
                chartBox.removeAllViews();
                if (items.isEmpty()) {
                    chartBox.addView(emptyText("Tangga lagu lagi kosong."));
                    return;
                }
                for (int i = 0; i < Math.min(10, items.size()); i++) {
                    chartBox.addView(chartRow(items, i));
                }
            }

            @Override
            public void onError(String message) {
                chartBox.removeAllViews();
                chartBox.addView(errorRow(message, v -> {
                    exploreLoaded = false;
                    loadExplore();
                }));
            }
        });

        // Rilis baru.
        exploreBody.addView(sectionTitle("Rilis baru", ""));
        LinearLayout newBox = new LinearLayout(this);
        newBox.setOrientation(LinearLayout.VERTICAL);
        newBox.addView(shelfPlaceholder());
        exploreBody.addView(newBox);
        cachedSearch("lagu indonesia terbaru rilis baru", new Api.SearchCallback() {
            @Override
            public void onResult(List<Track> items) {
                newBox.removeAllViews();
                if (items.isEmpty()) {
                    newBox.addView(emptyText("Belum ada rilis baru ketemu."));
                    return;
                }
                newBox.addView(shelfRow(items));
            }

            @Override
            public void onError(String message) {
                newBox.removeAllViews();
                newBox.addView(errorRow(message, v -> {
                    exploreLoaded = false;
                    loadExplore();
                }));
            }
        });

        // Suasana & genre.
        exploreBody.addView(sectionTitle("Suasana & genre", ""));
        for (int r = 0; r < MOODS.length; r += 2) {
            LinearLayout gridRow = new LinearLayout(this);
            gridRow.setOrientation(LinearLayout.HORIZONTAL);
            gridRow.setPadding(dp(16), 0, dp(16), dp(12));
            for (int c = 0; c < 2 && r + c < MOODS.length; c++) {
                final int idx = r + c;
                FrameLayout card = new FrameLayout(this);
                card.addView(artworkView(MOOD_ART[idx], 14),
                        new FrameLayout.LayoutParams(-1, -1));
                TextView label = text(MOODS[idx][0], 17, TEXT, true);
                label.setTypeface(Assets.extrabold(this));
                label.setPadding(dp(14), dp(12), dp(14), dp(12));
                FrameLayout.LayoutParams labelLp = new FrameLayout.LayoutParams(-2, -2);
                labelLp.gravity = Gravity.BOTTOM | Gravity.START;
                card.addView(label, labelLp);
                card.setContentDescription("Suasana " + MOODS[idx][0]);
                card.setOnClickListener(v -> openDetail(() -> renderCollection(
                        MOODS[idx][0], "Suasana", "", MOOD_ART[idx], null,
                        MOODS[idx][1], null, null)));
                pressable(card);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(104), 1f);
                if (c == 0) lp.rightMargin = dp(12);
                gridRow.addView(card, lp);
                animateIn(card, idx);
            }
            exploreBody.addView(gridRow);
        }

        // Artis populer.
        exploreBody.addView(sectionTitle("Artis populer", ""));
        HorizontalScrollView artistScroll = new HorizontalScrollView(this);
        artistScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout artistRow = new LinearLayout(this);
        artistRow.setOrientation(LinearLayout.HORIZONTAL);
        artistRow.setPadding(dp(16), 0, dp(8), 0);
        for (String artist : POPULAR_ARTISTS) {
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setGravity(Gravity.CENTER_HORIZONTAL);
            TextView initial = text(artist.substring(0, 1), 26, ACCENT, true);
            initial.setTypeface(Assets.extrabold(this));
            initial.setGravity(Gravity.CENTER);
            initial.setBackground(circle(SURFACE2));
            card.addView(initial, new LinearLayout.LayoutParams(dp(96), dp(96)));
            TextView nameView = text(artist, 13, TEXT, true);
            nameView.setGravity(Gravity.CENTER);
            nameView.setMaxLines(2);
            nameView.setEllipsize(TextUtils.TruncateAt.END);
            nameView.setPadding(0, dp(8), 0, 0);
            card.addView(nameView);
            card.setContentDescription("Artis " + artist);
            card.setOnClickListener(v -> openArtist(artist, ""));
            pressable(card);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(104), -2);
            lp.rightMargin = dp(8);
            artistRow.addView(card, lp);
        }
        artistScroll.addView(artistRow);
        exploreBody.addView(artistScroll);

        // Album populer dari pencarian album.
        exploreBody.addView(sectionTitle("Album populer", "Dari hasil pencarian"));
        LinearLayout albumBox = new LinearLayout(this);
        albumBox.setOrientation(LinearLayout.VERTICAL);
        albumBox.addView(shelfPlaceholder());
        exploreBody.addView(albumBox);
        cachedSearch("album indonesia terpopuler", new Api.SearchCallback() {
            @Override
            public void onResult(List<Track> items) {
                albumBox.removeAllViews();
                if (items.isEmpty()) {
                    albumBox.addView(emptyText("Belum ada album ketemu."));
                    return;
                }
                albumBox.addView(albumCardRow(items));
            }

            @Override
            public void onError(String message) {
                albumBox.removeAllViews();
                albumBox.addView(errorRow(message, v -> {
                    exploreLoaded = false;
                    loadExplore();
                }));
            }
        });

        addExplorePodcast();
    }

    /** Podcast populer di Jelajahi, sesudah Album populer. */
    private void addExplorePodcast() {
        exploreBody.addView(sectionTitle("Podcast populer", ""));
        LinearLayout podcastBox = new LinearLayout(this);
        podcastBox.setOrientation(LinearLayout.VERTICAL);
        podcastBox.addView(shelfPlaceholder());
        exploreBody.addView(podcastBox);
        cachedSearch("podcast indonesia terbaru", new Api.SearchCallback() {
            @Override
            public void onResult(List<Track> items) {
                podcastBox.removeAllViews();
                if (items.isEmpty()) {
                    podcastBox.addView(emptyText("Belum ada podcast ketemu."));
                    return;
                }
                podcastBox.addView(shelfRow(items));
            }

            @Override
            public void onError(String message) {
                podcastBox.removeAllViews();
                podcastBox.addView(errorRow(message, v -> {
                    exploreLoaded = false;
                    loadExplore();
                }));
            }
        });
    }

    /** Baris tangga lagu bernomor besar. */
    private View chartRow(List<Track> items, int idx) {
        Track track = items.get(idx);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(8), dp(8), dp(8));
        TextView rank = text(String.valueOf(idx + 1), 22, ACCENT, true);
        rank.setTypeface(Assets.extrabold(this));
        rank.setGravity(Gravity.CENTER);
        row.addView(rank, new LinearLayout.LayoutParams(dp(40), -2));
        ImageView cover = coverView(dp(56), 8);
        row.addView(cover, new LinearLayout.LayoutParams(dp(56), dp(56)));
        loadCoverInto(cover, track.coverSized(160));
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setPadding(dp(12), 0, dp(8), 0);
        TextView title = text(track.title, 16, TEXT, true);
        title.setSingleLine(true);
        title.setEllipsize(TextUtils.TruncateAt.END);
        TextView sub = text(track.artist
                + (track.duration.isEmpty() ? "" : " • " + track.duration),
                13, MUTED, false);
        sub.setSingleLine(true);
        sub.setEllipsize(TextUtils.TruncateAt.END);
        texts.addView(title);
        texts.addView(sub);
        row.addView(texts, new LinearLayout.LayoutParams(0, -2, 1f));
        rowTitles.put(track.id, title);
        IconView dots = new IconView(this, IconView.DOTS);
        dots.setColor(MUTED);
        dots.setContentDescription("Pilihan lagu");
        dots.setOnClickListener(v -> showTrackMenu(track, items, idx));
        row.addView(dots, new LinearLayout.LayoutParams(dp(44), dp(44)));
        row.setOnClickListener(v -> playFrom(items, idx));
        pressable(row);
        return row;
    }

    // ================= v12: rak personal Beranda =================

    private void renderPersonalShelves() {
        if (personalBox == null) return;
        personalBox.removeAllViews();
        Set<String> usedIds = new java.util.HashSet<>();

        // Sering diputar dari hitungan putar lokal.
        List<Track> frequent = new ArrayList<>();
        for (Store.PlayStat stat : store.playStats()) {
            if (stat.count >= 2 || store.playStats().size() >= 3) {
                if (!store.isDisliked(stat.track)) frequent.add(stat.track);
            }
            if (frequent.size() >= 12) break;
        }
        // Favorit terlupakan.
        List<Track> forgotten = new ArrayList<>();
        for (Track t : store.forgottenFavorites()) {
            if (!frequent.contains(t)) forgotten.add(t);
            if (forgotten.size() >= 12) break;
        }
        for (Track t : frequent) usedIds.add(t.id);
        for (Track t : forgotten) usedIds.add(t.id);

        // Campuran buat lu: lagu lain dari artis favorit/riwayat.
        // Belum punya data personal = trending, raknya tetap berguna.
        LinearLayout mixBox = new LinearLayout(this);
        mixBox.setOrientation(LinearLayout.VERTICAL);
        personalBox.addView(mixBox);
        String mixArtist = topPersonalArtist();
        String mixQuery = mixArtist == null
                ? "lagu indonesia terpopuler" : mixArtist;
        cachedSearch(mixQuery, new Api.SearchCallback() {
            @Override
            public void onResult(List<Track> items) {
                List<Track> mix = new ArrayList<>();
                Set<String> mine = new java.util.HashSet<>(usedIds);
                for (Track t : store.favorites()) mine.add(t.id);
                for (Track t : store.history()) mine.add(t.id);
                for (Track t : cleanTracks(items, "")) {
                    if (!mine.contains(t.id)) mix.add(t);
                    if (mix.size() >= 12) break;
                }
                // Kalau semua sudah dikenal, tampilkan apa adanya
                // daripada rak kosong.
                if (mix.size() < 3) mix = cleanTracks(items, "");
                mixBox.removeAllViews();
                if (mix.size() < 3) return;
                mixBox.addView(sectionTitle("Campuran buat lu",
                        mixArtist == null ? "Lagi ramai didengar"
                                : "Karena lu dengar " + mixArtist));
                mixBox.addView(shelfRow(mix));
            }

            @Override
            public void onError(String message) {
                // Rak personal gagal diam-diam, Beranda lain tetap jalan.
                mixBox.removeAllViews();
            }
        });

        if (frequent.size() >= 2) {
            personalBox.addView(sectionTitle("Sering diputar", ""));
            personalBox.addView(shelfRow(frequent));
        }
        if (!forgotten.isEmpty()) {
            personalBox.addView(sectionTitle("Favorit terlupakan",
                    "Sudah lama tidak lu putar"));
            personalBox.addView(shelfRow(forgotten));
        }
    }

    /** Artis paling personal: favorit dulu, lalu riwayat. */
    private String topPersonalArtist() {
        Map<String, Integer> score = new HashMap<>();
        for (Track t : store.favorites()) {
            Integer cur = score.get(t.artist);
            score.put(t.artist, (cur == null ? 0 : cur) + 2);
        }
        for (Track t : store.history()) {
            Integer cur = score.get(t.artist);
            score.put(t.artist, (cur == null ? 0 : cur) + 1);
        }
        String best = null;
        int bestScore = 0;
        for (Map.Entry<String, Integer> e : score.entrySet()) {
            if (e.getValue() > bestScore
                    && !e.getKey().equals("Artis tidak diketahui")) {
                best = e.getKey();
                bestScore = e.getValue();
            }
        }
        return best;
    }

    // ================= v12: statistik =================

    private void openStats() {
        openDetail(this::renderStats);
    }

    private void renderStats() {
        detailBody.removeAllViews();
        detailBody.addView(detailHeader("Statistik dengar"));
        int total = store.totalPlays();
        if (total == 0) {
            detailBody.addView(emptyState(
                    "Belum ada putaran tercatat.\nPutar lagu, statistiknya kumpul di sini.",
                    "empty_history.jpg"));
            return;
        }
        LinearLayout statsRow = new LinearLayout(this);
        statsRow.setOrientation(LinearLayout.HORIZONTAL);
        statsRow.setPadding(dp(16), dp(16), dp(16), 0);
        statsRow.addView(statCard(String.valueOf(total), "total putaran"));
        View spacer = new View(this);
        statsRow.addView(spacer, new LinearLayout.LayoutParams(dp(12), 1));
        statsRow.addView(statCard("±" + store.estimatedMinutes(), "menit dengar"));
        detailBody.addView(statsRow);

        List<String[]> artists = store.topArtists(5);
        if (!artists.isEmpty()) {
            detailBody.addView(sectionTitle("Artis teratas", ""));
            for (String[] a : artists) {
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(dp(16), dp(10), dp(16), dp(10));
                TextView initial = text(a[0].substring(0, 1), 18, ACCENT, true);
                initial.setGravity(Gravity.CENTER);
                initial.setBackground(circle(SURFACE2));
                row.addView(initial, new LinearLayout.LayoutParams(dp(48), dp(48)));
                TextView nameView = text(a[0], 16, TEXT, true);
                nameView.setSingleLine(true);
                nameView.setEllipsize(TextUtils.TruncateAt.END);
                LinearLayout.LayoutParams nameLp =
                        new LinearLayout.LayoutParams(0, -2, 1f);
                nameLp.leftMargin = dp(12);
                row.addView(nameView, nameLp);
                row.addView(text(a[1] + "x diputar", 13, MUTED, false));
                final String artistName = a[0];
                row.setOnClickListener(v -> openArtist(artistName, ""));
                pressable(row);
                detailBody.addView(row);
            }
        }

        List<Store.PlayStat> top = store.playStats();
        detailBody.addView(sectionTitle("Lagu teratas", ""));
        List<Track> topTracks = new ArrayList<>();
        for (int i = 0; i < Math.min(10, top.size()); i++) {
            topTracks.add(top.get(i).track);
        }
        for (int i = 0; i < topTracks.size(); i++) {
            LinearLayout wrap = new LinearLayout(this);
            wrap.setOrientation(LinearLayout.HORIZONTAL);
            wrap.setGravity(Gravity.CENTER_VERTICAL);
            wrap.addView(trackRow(topTracks, i, true),
                    new LinearLayout.LayoutParams(0, -2, 1f));
            TextView count = text(top.get(i).count + "x", 13, ACCENT, true);
            count.setPadding(0, 0, dp(16), 0);
            wrap.addView(count);
            detailBody.addView(wrap);
        }
    }

    private View statCard(String value, String label) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        card.setBackground(roundedStroke(SURFACE, 16));
        card.setPadding(dp(16), dp(20), dp(16), dp(20));
        TextView v = text(value, 30, TEXT, true);
        v.setTypeface(Assets.extrabold(this));
        card.addView(v);
        card.addView(text(label, 13, MUTED, false));
        card.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
        return card;
    }

    // ================= v12: pengaturan =================

    private void openSettings() {
        openDetail(this::renderSettings);
    }

    private void renderSettings() {
        detailBody.removeAllViews();
        detailBody.addView(detailHeader("Pengaturan"));
        detailBody.addView(plainHeader("Pengaturan"));

        detailBody.addView(sectionTitle("Pemutaran", ""));
        detailBody.addView(settingToggleRow(IconView.RADIO, "Autoplay",
                "Antrean habis, lagu terkait diputar otomatis",
                store.autoplay(), on -> {
                    store.setAutoplay(on);
                    toast(on ? "Autoplay nyala." : "Autoplay mati.");
                }));
        detailBody.addView(settingActionRow(IconView.MOON, "Timer tidur",
                service != null && service.sleepRemainingMinutes() > 0
                        ? "Sisa " + service.sleepRemainingMinutes() + " menit"
                        : "Musik berhenti sendiri",
                v -> showSleepTimerMenu()));
        detailBody.addView(settingActionRow(IconView.GAUGE, "Kecepatan putar",
                service == null ? "Normal"
                        : "Sekarang " + speedText(service.playbackSpeed()),
                v -> showSpeedMenu()));
        detailBody.addView(settingActionRow(IconView.CHART, "Equalizer",
                "Buka equalizer bawaan HP",
                v -> openEqualizer()));

        detailBody.addView(settingToggleRow(IconView.BOOKMARK,
                "Notifikasi rilisan artis diikuti",
                "Rilisan baru artis diikuti muncul di Beranda saat aplikasi dibuka",
                store.releaseNotify(), on -> {
                    store.setReleaseNotify(on);
                    toast(on ? "Notifikasi rilisan nyala."
                            : "Notifikasi rilisan mati.");
                    renderExtraHomeShelves();
                }));
        detailBody.addView(settingToggleRow(IconView.DOWNLOAD,
                "Mode hemat data",
                "Cover lagu dimuat ukuran kecil",
                store.dataSaver(), on -> {
                    store.setDataSaver(on);
                    toast(on ? "Hemat data nyala, cover jadi kecil."
                            : "Hemat data mati.");
                }));

        detailBody.addView(sectionTitle("Riwayat & data", ""));
        detailBody.addView(settingToggleRow(IconView.CLOCK, "Jeda riwayat",
                "Lagu yang diputar tidak dicatat ke riwayat",
                store.pauseHistory(), on -> {
                    store.setPauseHistory(on);
                    toast(on ? "Riwayat dijeda." : "Riwayat dicatat lagi.");
                }));
        detailBody.addView(settingActionRow(IconView.TRASH, "Hapus riwayat",
                store.history().size() + " lagu tercatat",
                v -> confirmClearHistory()));
        detailBody.addView(settingActionRow(IconView.CHART, "Statistik dengar",
                store.totalPlays() + " total putaran",
                v -> openStats()));
        detailBody.addView(settingActionRow(IconView.TRASH, "Hapus unduhan",
                store.downloads().size() + " lagu • "
                        + formatBytes(downloadsBytes()),
                v -> confirmClearDownloads()));

        detailBody.addView(sectionTitle("Tentang", ""));
        detailBody.addView(settingActionRow(IconView.MOON, "Tema",
                "Gelap (satu-satunya tema Rido Music)",
                v -> toast("Tema gelap memang satu-satunya di Rido Music.")));
        detailBody.addView(settingActionRow(IconView.LOGO, "Rido Music 13.0",
                "Protect by Rido • streaming langsung, unduh offline opsional",
                v -> toast("Rido Music v13.0, protect by Rido.")));
        TextView note = text("Rido Music bukan aplikasi resmi YouTube. "
                + "Halaman artis, album, dan charts dibangun dari hasil "
                + "pencarian API RidoTools, bukan katalog resmi label. "
                + "Tidak ada video, komentar, cast, atau langganan premium. "
                + "Playlist, artis diikuti, album tersimpan, unduhan, dan "
                + "statistik tersimpan lokal di HP ini.", 12, FAINT, false);
        note.setPadding(dp(16), dp(12), dp(16), 0);
        note.setLineSpacing(0, 1.3f);
        detailBody.addView(note);
    }

    private interface ToggleAction {
        void onToggle(boolean on);
    }

    private View settingToggleRow(int iconType, String title, String sub,
                                  boolean initial, ToggleAction action) {
        LinearLayout row = settingRowBase(iconType, title, sub);
        final boolean[] state = {initial};
        TextView pill = text(state[0] ? "Nyala" : "Mati", 13,
                state[0] ? Color.BLACK : TEXT, true);
        pill.setGravity(Gravity.CENTER);
        pill.setPadding(dp(16), dp(8), dp(16), dp(8));
        pill.setBackground(rounded(state[0] ? ACCENT : SURFACE2, 999));
        row.addView(pill);
        row.setOnClickListener(v -> {
            state[0] = !state[0];
            pill.setText(state[0] ? "Nyala" : "Mati");
            pill.setTextColor(state[0] ? Color.BLACK : TEXT);
            pill.setBackground(rounded(state[0] ? ACCENT : SURFACE2, 999));
            action.onToggle(state[0]);
        });
        pressable(row);
        return row;
    }

    private View settingActionRow(int iconType, String title, String sub,
                                  View.OnClickListener click) {
        LinearLayout row = settingRowBase(iconType, title, sub);
        TextView chevron = text("›", 22, MUTED, false);
        chevron.setPadding(dp(8), 0, dp(4), 0);
        row.addView(chevron);
        row.setOnClickListener(click);
        pressable(row);
        return row;
    }

    private LinearLayout settingRowBase(int iconType, String title, String sub) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(14), dp(16), dp(14));
        IconView icon = new IconView(this, iconType);
        icon.setColor(TEXT);
        icon.setClickable(false);
        row.addView(icon, new LinearLayout.LayoutParams(dp(28), dp(28)));
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setPadding(dp(16), 0, dp(8), 0);
        texts.addView(text(title, 16, TEXT, true));
        texts.addView(text(sub, 13, MUTED, false));
        row.addView(texts, new LinearLayout.LayoutParams(0, -2, 1f));
        return row;
    }

    private void confirmClearHistory() {
        new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle("Hapus riwayat?")
                .setMessage("Semua riwayat putar di HP ini dihapus. "
                        + "Favorit, playlist, dan statistik tidak ikut hilang.")
                .setPositiveButton("Hapus", (dialog, which) -> {
                    store.clearHistory();
                    toast("Riwayat dihapus.");
                    renderHistoryShelf();
                    if (tab.equals("pustaka")) renderLibrary();
                    renderSettings();
                })
                .setNegativeButton("Batal", null)
                .show();
    }

    /** Equalizer sistem; jujur kalau HP tidak punya aplikasinya. */
    private void openEqualizer() {
        int sessionId = service == null ? 0 : service.audioSessionId();
        if (sessionId == 0) {
            toast("Putar satu lagu dulu, baru equalizer bisa dibuka.");
            return;
        }
        Intent intent = new Intent(
                android.media.audiofx.AudioEffect.ACTION_DISPLAY_AUDIO_EFFECT_CONTROL_PANEL);
        intent.putExtra(android.media.audiofx.AudioEffect.EXTRA_AUDIO_SESSION, sessionId);
        intent.putExtra(android.media.audiofx.AudioEffect.EXTRA_PACKAGE_NAME,
                getPackageName());
        intent.putExtra(android.media.audiofx.AudioEffect.EXTRA_CONTENT_TYPE,
                android.media.audiofx.AudioEffect.CONTENT_TYPE_MUSIC);
        try {
            startActivity(intent);
        } catch (Exception e) {
            toast("HP ini tidak punya aplikasi equalizer bawaan.");
        }
    }


    // ================= v13: keyboard, cari layar penuh =================

    /**
     * Keyboard terbuka = navigasi bawah dan mini player sembunyi,
     * seperti YouTube Music. Deteksi dari window insets IME
     * (Android 11+), cadangan inset sistem di Android 8-10 yang
     * jendelanya menyusut karena adjustResize.
     */
    private void installKeyboardWatcher(View root) {
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            boolean ime;
            if (Build.VERSION.SDK_INT >= 30) {
                ime = insets.isVisible(WindowInsets.Type.ime())
                        && insets.getInsets(WindowInsets.Type.ime()).bottom > 0;
            } else {
                ime = insets.getSystemWindowInsetBottom() > dp(120);
            }
            setKeyboardVisible(ime);
            return insets;
        });
    }

    private void setKeyboardVisible(boolean visible) {
        if (keyboardVisible == visible && bottomNav != null) {
            // Tetap pastikan keadaan chrome cocok, misalnya sesudah
            // dialog teks ditutup manual.
            if (!visible) restoreChrome();
            return;
        }
        keyboardVisible = visible;
        if (visible) {
            if (bottomNav != null) bottomNav.setVisibility(View.GONE);
            if (miniWrap != null) miniWrap.setVisibility(View.GONE);
        } else {
            restoreChrome();
        }
    }

    private void restoreChrome() {
        if (bottomNav != null) bottomNav.setVisibility(View.VISIBLE);
        if (miniWrap != null && service != null && service.current() != null) {
            miniWrap.setVisibility(View.VISIBLE);
        }
    }

    /** Dialog berisi kolom teks: chrome bawah jangan menimpa keyboard. */
    private void hideChromeForDialog(AlertDialog dialog) {
        setKeyboardVisible(true);
        dialog.setOnDismissListener(d -> setKeyboardVisible(false));
    }

    private void openSearch() {
        if (searchOverlay == null) return;
        searchOverlay.setVisibility(View.VISIBLE);
        searchOverlay.setAlpha(0f);
        searchOverlay.setTranslationY(dp(24));
        searchOverlay.animate().alpha(1f).translationY(0f)
                .setDuration(240).setInterpolator(EASE).start();
        if (searchInput != null) {
            searchInput.requestFocus();
            showKeyboard(searchInput);
        }
    }

    private void closeSearch() {
        if (searchInput != null) hideKeyboard(searchInput);
        setKeyboardVisible(false);
        if (searchOverlay == null) return;
        searchOverlay.animate().alpha(0f).translationY(dp(24))
                .setDuration(200).setInterpolator(EASE)
                .withEndAction(() -> searchOverlay.setVisibility(View.GONE))
                .start();
    }

    /** Bar atas tab utama: judul kiri, ikon Cari (dan gear) kanan. */
    private View topBar(String title, boolean withGear) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(16), dp(12), dp(4));
        TextView t = text(title, 28, TEXT, true);
        t.setTypeface(Assets.extrabold(this));
        row.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
        IconView search = new IconView(this, IconView.SEARCH);
        search.setColor(TEXT);
        search.setContentDescription("Cari");
        search.setOnClickListener(v -> openSearch());
        pressable(search);
        row.addView(search, new LinearLayout.LayoutParams(dp(44), dp(44)));
        if (withGear) {
            IconView gear = new IconView(this, IconView.GEAR);
            gear.setColor(TEXT);
            gear.setContentDescription("Pengaturan");
            gear.setOnClickListener(v -> openSettings());
            pressable(gear);
            row.addView(gear, new LinearLayout.LayoutParams(dp(44), dp(44)));
        }
        return row;
    }

    /** Judul bagian dengan aksi kanan, mis. Lagi trend + Lihat semua. */
    private View sectionTitleAction(String title, String subtitle,
                                    String actionLabel, Runnable action) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.BOTTOM);
        row.setPadding(dp(16), dp(28), dp(16), dp(12));
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        if (subtitle != null && !subtitle.isEmpty()) {
            texts.addView(text(subtitle, 13, MUTED, false));
        }
        TextView t = text(title, 22, TEXT, true);
        t.setTypeface(Assets.extrabold(this));
        texts.addView(t);
        row.addView(texts, new LinearLayout.LayoutParams(0, -2, 1f));
        if (actionLabel != null && action != null) {
            TextView btn = text(actionLabel, 13, TEXT, true);
            btn.setPadding(dp(14), dp(8), dp(14), dp(8));
            btn.setBackground(rounded(SURFACE2, 999));
            btn.setOnClickListener(v -> action.run());
            pressable(btn);
            row.addView(btn);
        }
        return row;
    }

    // ================= v13: Lagi trend + Charts =================

    /** Lagi trend nempel di Beranda, tidak ikut keacak ke bawah. */
    private void loadTrending() {
        if (trendingBox == null) return;
        trendingBox.removeAllViews();
        trendingBox.addView(sectionTitleAction("Lagi trend",
                "Tangga lagu Indonesia sekarang", "Lihat semua",
                this::openCharts));
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.addView(quickPlaceholder());
        trendingBox.addView(body);
        Api.search("tangga lagu indonesia terpopuler", new Api.SearchCallback() {
            @Override
            public void onResult(List<Track> items) {
                runOnUiThread(() -> {
                    shelfCache.put("tangga lagu indonesia terpopuler", items);
                    body.removeAllViews();
                    if (items.isEmpty()) {
                        body.addView(emptyText("Lagi trend lagi kosong."));
                        return;
                    }
                    int limit = Math.min(10, items.size());
                    for (int i = 0; i < limit; i++) {
                        body.addView(chartRow(items, i));
                    }
                });
            }

            @Override
            public void onError(String message) {
                runOnUiThread(() -> {
                    body.removeAllViews();
                    body.addView(errorRow(message, v -> loadTrending()));
                });
            }
        });
    }

    private void openCharts() {
        openDetail(this::renderCharts);
    }

    /** Halaman Charts penuh: top lagu, lagi trend, top artis, rilis baru. */
    private void renderCharts() {
        detailBody.removeAllViews();
        detailBody.addView(detailHeader("Charts"));
        detailBody.addView(plainHeader("Charts"));
        TextView note = text("Peringkat dari urutan hasil API pencarian "
                + "RidoTools, bukan chart resmi label.", 12, FAINT, false);
        note.setPadding(dp(16), dp(4), dp(16), 0);
        detailBody.addView(note);

        detailBody.addView(sectionTitle("Top lagu Indonesia", ""));
        LinearLayout topBox = new LinearLayout(this);
        topBox.setOrientation(LinearLayout.VERTICAL);
        topBox.addView(quickPlaceholder());
        detailBody.addView(topBox);

        detailBody.addView(sectionTitle("Lagi trend", "Yang lagi viral"));
        LinearLayout trendBox = new LinearLayout(this);
        trendBox.setOrientation(LinearLayout.VERTICAL);
        trendBox.addView(quickPlaceholder());
        detailBody.addView(trendBox);

        detailBody.addView(sectionTitle("Top artis", "Dari lagu di chart"));
        LinearLayout artistBox = new LinearLayout(this);
        artistBox.setOrientation(LinearLayout.VERTICAL);
        artistBox.addView(quickPlaceholder());
        detailBody.addView(artistBox);

        detailBody.addView(sectionTitle("Rilis baru", ""));
        LinearLayout newBox = new LinearLayout(this);
        newBox.setOrientation(LinearLayout.VERTICAL);
        newBox.addView(shelfPlaceholder());
        detailBody.addView(newBox);

        final List<Track>[] chartHolder = new List[]{new ArrayList<>()};
        final List<Track>[] viralHolder = new List[]{new ArrayList<>()};
        Runnable renderArtists = () -> {
            artistBox.removeAllViews();
            Map<String, Track> byArtist = new java.util.LinkedHashMap<>();
            for (Track t : chartHolder[0]) {
                byArtist.putIfAbsent(t.artist.toLowerCase(Locale.US), t);
            }
            for (Track t : viralHolder[0]) {
                byArtist.putIfAbsent(t.artist.toLowerCase(Locale.US), t);
            }
            if (byArtist.isEmpty()) {
                artistBox.addView(emptyText("Top artis lagi kosong."));
                return;
            }
            int rank = 1;
            for (Track t : byArtist.values()) {
                if (rank > 10) break;
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(dp(16), dp(8), dp(16), dp(8));
                TextView num = text(String.valueOf(rank), 22, ACCENT, true);
                num.setTypeface(Assets.extrabold(this));
                num.setGravity(Gravity.CENTER);
                row.addView(num, new LinearLayout.LayoutParams(dp(40), -2));
                ImageView photo = coverView(dp(56), 28);
                row.addView(photo, new LinearLayout.LayoutParams(dp(56), dp(56)));
                loadCoverInto(photo, t.coverSized(200));
                TextView nameView = text(t.artist, 16, TEXT, true);
                nameView.setSingleLine(true);
                nameView.setEllipsize(TextUtils.TruncateAt.END);
                LinearLayout.LayoutParams nameLp =
                        new LinearLayout.LayoutParams(0, -2, 1f);
                nameLp.leftMargin = dp(12);
                row.addView(nameView, nameLp);
                if (store.isFollowing(t.artist)) {
                    row.addView(text("Mengikuti", 12, ACCENT, true));
                }
                final Track ft = t;
                row.setOnClickListener(v -> openArtist(ft.artist, ft.cover));
                pressable(row);
                artistBox.addView(row);
                rank++;
            }
        };
        cachedSearch("tangga lagu indonesia terpopuler", new Api.SearchCallback() {
            @Override
            public void onResult(List<Track> items) {
                chartHolder[0] = items;
                topBox.removeAllViews();
                if (items.isEmpty()) topBox.addView(emptyText("Chart lagi kosong."));
                for (int i = 0; i < items.size(); i++) {
                    topBox.addView(chartRow(items, i));
                }
                renderArtists.run();
            }

            @Override
            public void onError(String message) {
                topBox.removeAllViews();
                topBox.addView(errorRow(message, v -> renderCharts()));
                renderArtists.run();
            }
        });
        cachedSearch("lagu indonesia viral trending terbaru", new Api.SearchCallback() {
            @Override
            public void onResult(List<Track> items) {
                viralHolder[0] = items;
                trendBox.removeAllViews();
                if (items.isEmpty()) trendBox.addView(emptyText("Lagi trend lagi kosong."));
                for (int i = 0; i < items.size(); i++) {
                    trendBox.addView(chartRow(items, i));
                }
                renderArtists.run();
            }

            @Override
            public void onError(String message) {
                trendBox.removeAllViews();
                trendBox.addView(errorRow(message, v -> renderCharts()));
                renderArtists.run();
            }
        });
        cachedSearch("lagu indonesia terbaru rilis baru", new Api.SearchCallback() {
            @Override
            public void onResult(List<Track> items) {
                newBox.removeAllViews();
                if (items.isEmpty()) newBox.addView(emptyText("Belum ada rilis baru."));
                else newBox.addView(shelfRow(items));
            }

            @Override
            public void onError(String message) {
                newBox.removeAllViews();
                newBox.addView(errorRow(message, v -> renderCharts()));
            }
        });
    }

    // ================= v13: rak Beranda tambahan =================

    /** Mix, rilis baru, album rekomendasi, artis buat lu, podcast, rilisan diikuti. */
    private void renderExtraHomeShelves() {
        if (extraHomeBox == null) return;
        extraHomeBox.removeAllViews();

        // Kartu Mix buat lu.
        extraHomeBox.addView(sectionTitle("Mix buat lu", "Diacak tiap dibuka"));
        String personal = topPersonalArtist();
        String[][] mixes = {
                {"My Mix", personal == null ? MOODS[0][1] : personal,
                 "mood_semua.jpg"},
                {"Chill Mix", MOODS[1][1], "mood_santai.jpg"},
                {"Galau Mix", MOODS[3][1], "mood_galau.jpg"},
                {"Semangat Mix", MOODS[2][1], "mood_semangat.jpg"},
        };
        HorizontalScrollView mixScroll = new HorizontalScrollView(this);
        mixScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout mixRow = new LinearLayout(this);
        mixRow.setOrientation(LinearLayout.HORIZONTAL);
        mixRow.setPadding(dp(16), 0, dp(8), 0);
        for (String[] mix : mixes) {
            FrameLayout card = new FrameLayout(this);
            card.addView(artworkView(mix[2], 16),
                    new FrameLayout.LayoutParams(-1, -1));
            LinearLayout labelCol = new LinearLayout(this);
            labelCol.setOrientation(LinearLayout.VERTICAL);
            labelCol.setGravity(Gravity.BOTTOM);
            labelCol.setPadding(dp(16), dp(16), dp(16), dp(14));
            TextView label = text(mix[0], 19, TEXT, true);
            label.setTypeface(Assets.extrabold(this));
            labelCol.addView(label);
            labelCol.addView(text(mix[0].equals("My Mix") && personal != null
                    ? "Karena lu dengar " + personal : "Putar mix ini",
                    12, 0xFFD8D8D8, false));
            card.addView(labelCol, new FrameLayout.LayoutParams(-1, -1));
            card.setContentDescription(mix[0]);
            final String[] fm = mix;
            card.setOnClickListener(v -> openDetail(() -> renderCollection(
                    fm[0], "Mix", "", fm[2], null, fm[1], null, null)));
            pressable(card);
            LinearLayout.LayoutParams lp =
                    new LinearLayout.LayoutParams(dp(220), dp(148));
            lp.rightMargin = dp(12);
            mixRow.addView(card, lp);
        }
        mixScroll.addView(mixRow);
        extraHomeBox.addView(mixScroll);

        // Rilisan baru artis diikuti (pemberitahuan dalam aplikasi).
        List<Store.FollowedArtist> followed = store.followedArtists();
        if (store.releaseNotify() && !followed.isEmpty()) {
            LinearLayout box = new LinearLayout(this);
            box.setOrientation(LinearLayout.VERTICAL);
            extraHomeBox.addView(box);
            String artist = followed.get(0).name;
            cachedSearch(artist + " lagu terbaru", new Api.SearchCallback() {
                @Override
                public void onResult(List<Track> items) {
                    List<Track> mine = new ArrayList<>();
                    for (Track t : items) {
                        if (t.artist.equalsIgnoreCase(artist)) mine.add(t);
                    }
                    if (mine.isEmpty()) mine = items;
                    if (mine.size() < 2) return;
                    box.removeAllViews();
                    box.addView(sectionTitle("Rilisan baru artis diikuti",
                            "Dari " + artist + " yang lu ikuti"));
                    box.addView(shelfRow(mine));
                }

                @Override
                public void onError(String message) {
                    box.removeAllViews();
                }
            });
        }

        addHomeShelf("Rilis baru", "lagu indonesia terbaru rilis baru", false);
        addHomeAlbumShelf("Album rekomendasi", "album indonesia terpopuler");

        // Artis buat lu: personal dulu, lalu artis populer.
        extraHomeBox.addView(sectionTitle("Artis buat lu", ""));
        List<String> artistNames = new ArrayList<>();
        Set<String> seenArtist = new java.util.HashSet<>();
        for (Store.FollowedArtist a : followed) {
            if (seenArtist.add(a.name.toLowerCase(Locale.US))) {
                artistNames.add(a.name);
            }
        }
        if (personal != null
                && seenArtist.add(personal.toLowerCase(Locale.US))) {
            artistNames.add(0, personal);
        }
        for (String a : POPULAR_ARTISTS) {
            if (seenArtist.add(a.toLowerCase(Locale.US))) artistNames.add(a);
        }
        HorizontalScrollView artistScroll = new HorizontalScrollView(this);
        artistScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout artistRow = new LinearLayout(this);
        artistRow.setOrientation(LinearLayout.HORIZONTAL);
        artistRow.setPadding(dp(16), 0, dp(8), 0);
        for (String artist : artistNames) {
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setGravity(Gravity.CENTER_HORIZONTAL);
            TextView initial = text(artist.substring(0, 1), 26, ACCENT, true);
            initial.setTypeface(Assets.extrabold(this));
            initial.setGravity(Gravity.CENTER);
            initial.setBackground(circle(SURFACE2));
            card.addView(initial, new LinearLayout.LayoutParams(dp(96), dp(96)));
            TextView nameView = text(artist, 13, TEXT, true);
            nameView.setGravity(Gravity.CENTER);
            nameView.setMaxLines(2);
            nameView.setEllipsize(TextUtils.TruncateAt.END);
            nameView.setPadding(0, dp(8), 0, 0);
            card.addView(nameView);
            card.setContentDescription("Artis " + artist);
            card.setOnClickListener(v -> openArtist(artist, ""));
            pressable(card);
            LinearLayout.LayoutParams lp =
                    new LinearLayout.LayoutParams(dp(104), -2);
            lp.rightMargin = dp(8);
            artistRow.addView(card, lp);
        }
        artistScroll.addView(artistRow);
        extraHomeBox.addView(artistScroll);

        addHomeShelf("Podcast", "podcast indonesia terbaru", false);
    }

    private void addHomeShelf(String title, String query, boolean numbered) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.addView(sectionTitle(title, ""));
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.addView(shelfPlaceholder());
        box.addView(body);
        extraHomeBox.addView(box);
        cachedSearch(query, new Api.SearchCallback() {
            @Override
            public void onResult(List<Track> items) {
                body.removeAllViews();
                if (items.size() < 2) {
                    box.setVisibility(View.GONE);
                    return;
                }
                body.addView(shelfRow(items));
            }

            @Override
            public void onError(String message) {
                box.setVisibility(View.GONE);
            }
        });
    }

    private void addHomeAlbumShelf(String title, String query) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.addView(sectionTitle(title, "Dari hasil pencarian"));
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.addView(shelfPlaceholder());
        box.addView(body);
        extraHomeBox.addView(box);
        cachedSearch(query, new Api.SearchCallback() {
            @Override
            public void onResult(List<Track> items) {
                body.removeAllViews();
                if (items.size() < 2) {
                    box.setVisibility(View.GONE);
                    return;
                }
                body.addView(albumCardRow(items));
            }

            @Override
            public void onError(String message) {
                box.setVisibility(View.GONE);
            }
        });
    }

    // ================= v13: Sampel =================

    private View buildSamples() {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(topBar("Sampel", false));
        TextView hint = text("Geser atas/bawah buat ganti lagu, "
                + "ketuk cover buat putar atau jeda.", 13, MUTED, false);
        hint.setPadding(dp(16), 0, dp(16), dp(8));
        col.addView(hint);

        FrameLayout coverWrap = new FrameLayout(this);
        sampleCover = coverView(dp(320), 20);
        FrameLayout.LayoutParams coverLp =
                new FrameLayout.LayoutParams(dp(320), dp(320));
        coverLp.gravity = Gravity.CENTER;
        coverWrap.addView(sampleCover, coverLp);
        sampleCover.setContentDescription(
                "Cover sampel, geser buat ganti lagu, ketuk buat putar atau jeda");
        final float[] touchY = {-1f};
        final boolean[] swiped = {false};
        sampleCover.setOnTouchListener((v, e) -> {
            if (e.getAction() == MotionEvent.ACTION_DOWN) {
                touchY[0] = e.getY();
                swiped[0] = false;
            } else if (e.getAction() == MotionEvent.ACTION_MOVE
                    && touchY[0] >= 0 && !swiped[0]) {
                float dy = e.getY() - touchY[0];
                if (dy < -dp(56)) {
                    swiped[0] = true;
                    nextSample();
                } else if (dy > dp(56)) {
                    swiped[0] = true;
                    prevSample();
                }
            } else if (e.getAction() == MotionEvent.ACTION_UP) {
                if (!swiped[0]) toggleSample();
                touchY[0] = -1f;
            }
            return true;
        });
        col.addView(coverWrap, new LinearLayout.LayoutParams(-1, 0, 1f));

        sampleTitle = text("Sampel lagi dimuat…", 22, TEXT, true);
        sampleTitle.setTypeface(Assets.extrabold(this));
        sampleTitle.setGravity(Gravity.CENTER);
        sampleTitle.setSingleLine(true);
        sampleTitle.setEllipsize(TextUtils.TruncateAt.END);
        sampleTitle.setPadding(dp(24), dp(12), dp(24), 0);
        col.addView(sampleTitle);
        sampleArtist = text("", 15, MUTED, false);
        sampleArtist.setGravity(Gravity.CENTER);
        sampleArtist.setSingleLine(true);
        sampleArtist.setEllipsize(TextUtils.TruncateAt.END);
        sampleArtist.setPadding(dp(24), dp(4), dp(24), 0);
        col.addView(sampleArtist);
        sampleStatus = text("", 13, ACCENT, false);
        sampleStatus.setGravity(Gravity.CENTER);
        sampleStatus.setPadding(dp(24), dp(4), dp(24), 0);
        col.addView(sampleStatus);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(Gravity.CENTER);
        actions.setPadding(dp(16), dp(12), dp(16), dp(4));
        sampleFav = new IconView(this, IconView.HEART);
        sampleFav.setColor(TEXT);
        sampleFav.setContentDescription("Suka");
        sampleFav.setOnClickListener(v -> {
            Track t = currentSample();
            if (t == null) return;
            boolean now = store.toggleFavorite(t);
            toast(now ? "Masuk favorit." : "Dihapus dari favorit.");
            syncSoon();
            updateSamplesUi();
            refreshAll();
        });
        actions.addView(sampleFav, new LinearLayout.LayoutParams(dp(52), dp(52)));
        IconView addPlaylist = new IconView(this, IconView.PLUS);
        addPlaylist.setColor(TEXT);
        addPlaylist.setContentDescription("Tambah ke playlist");
        addPlaylist.setOnClickListener(v -> {
            Track t = currentSample();
            if (t != null) showAddToPlaylist(t);
        });
        actions.addView(addPlaylist, new LinearLayout.LayoutParams(dp(52), dp(52)));
        IconView prev = new IconView(this, IconView.PREV);
        prev.setColor(TEXT);
        prev.setContentDescription("Sampel sebelumnya");
        prev.setOnClickListener(v -> prevSample());
        actions.addView(prev, new LinearLayout.LayoutParams(dp(52), dp(52)));
        samplePlay = new IconView(this, IconView.PLAY);
        samplePlay.setColor(Color.BLACK);
        samplePlay.setBackground(circle(TEXT));
        samplePlay.setContentDescription("Putar atau jeda sampel");
        samplePlay.setOnClickListener(v -> toggleSample());
        actions.addView(samplePlay, new LinearLayout.LayoutParams(dp(64), dp(64)));
        IconView next = new IconView(this, IconView.NEXT);
        next.setColor(TEXT);
        next.setContentDescription("Sampel berikutnya");
        next.setOnClickListener(v -> nextSample());
        actions.addView(next, new LinearLayout.LayoutParams(dp(52), dp(52)));
        IconView openPlayer = new IconView(this, IconView.CHEVRON_UP);
        openPlayer.setColor(TEXT);
        openPlayer.setContentDescription("Buka player");
        openPlayer.setOnClickListener(v -> {
            Track t = currentSample();
            if (t == null) return;
            if (service != null && t.equals(service.current())) showPlayer();
            else playSampleAt(sampleIndex, true);
        });
        actions.addView(openPlayer, new LinearLayout.LayoutParams(dp(52), dp(52)));
        IconView dots = new IconView(this, IconView.DOTS);
        dots.setColor(TEXT);
        dots.setContentDescription("Menu lagu sampel");
        dots.setOnClickListener(v -> {
            Track t = currentSample();
            if (t != null) showTrackMenu(t, new ArrayList<>(samples), sampleIndex);
        });
        actions.addView(dots, new LinearLayout.LayoutParams(dp(52), dp(52)));
        col.addView(actions);

        TextView refresh = text("Acak ulang sampel", 14, TEXT, true);
        refresh.setGravity(Gravity.CENTER);
        refresh.setPadding(dp(18), dp(10), dp(18), dp(10));
        refresh.setBackground(rounded(SURFACE2, 999));
        refresh.setOnClickListener(v -> {
            samplesLoaded = false;
            loadSamples();
        });
        pressable(refresh);
        LinearLayout refreshRow = new LinearLayout(this);
        refreshRow.setGravity(Gravity.CENTER);
        refreshRow.setPadding(0, dp(4), 0, dp(16));
        refreshRow.addView(refresh);
        col.addView(refreshRow);
        return col;
    }

    private Track currentSample() {
        return sampleIndex >= 0 && sampleIndex < samples.size()
                ? samples.get(sampleIndex) : null;
    }

    private void loadSamples() {
        samplesLoaded = true;
        if (sampleStatus != null) sampleStatus.setText("Memuat sampel…");
        cachedSearch("lagu indonesia viral trending terbaru",
                new Api.SearchCallback() {
                    @Override
                    public void onResult(List<Track> trending) {
                        searchMoodFresh(MOODS[0][1], new Api.SearchCallback() {
                            @Override
                            public void onResult(List<Track> mood) {
                                List<Track> merged = new ArrayList<>();
                                Set<String> seen = new java.util.HashSet<>();
                                for (Track t : cleanTracks(trending, "")) {
                                    if (seen.add(t.id)) merged.add(t);
                                }
                                for (Track t : cleanTracks(mood, "")) {
                                    if (seen.add(t.id)) merged.add(t);
                                }
                                java.util.Collections.shuffle(merged, moodRandom);
                                samples.clear();
                                samples.addAll(merged);
                                sampleIndex = 0;
                                updateSamplesUi();
                            }

                            @Override
                            public void onError(String message) {
                                samples.clear();
                                samples.addAll(cleanTracks(trending, ""));
                                sampleIndex = 0;
                                updateSamplesUi();
                            }
                        });
                    }

                    @Override
                    public void onError(String message) {
                        samplesLoaded = false;
                        if (sampleTitle != null) {
                            sampleTitle.setText("Sampel gagal dimuat");
                        }
                        if (sampleStatus != null) {
                            sampleStatus.setText(message
                                    + " Ketuk Acak ulang sampel buat coba lagi.");
                        }
                    }
                });
    }

    private void updateSamplesUi() {
        if (sampleCover == null) return;
        // Samakan posisi sampel dengan lagu yang sedang diputar.
        if (service != null && service.current() != null) {
            for (int i = 0; i < samples.size(); i++) {
                if (samples.get(i).id.equals(service.current().id)) {
                    sampleIndex = i;
                    break;
                }
            }
        }
        Track t = currentSample();
        if (t == null) {
            if (samplesLoaded) sampleTitle.setText("Belum ada sampel");
            return;
        }
        sampleTitle.setText(t.title);
        sampleArtist.setText(t.artist
                + (t.duration.isEmpty() ? "" : " • " + t.duration));
        loadCoverInto(sampleCover, t.coverSized(544), true);
        boolean fav = store.isFavorite(t);
        sampleFav.setType(fav ? IconView.HEART_FULL : IconView.HEART);
        sampleFav.setColor(fav ? ACCENT : TEXT);
        boolean playing = service != null && t.equals(service.current())
                && service.isPlaying();
        setPlayIcon(samplePlay, playing);
        if (service != null && t.equals(service.current())
                && service.isLoading()) {
            sampleStatus.setText(service.loadStatus().isEmpty()
                    ? "Memuat lagu…" : service.loadStatus());
        } else if (service != null && t.equals(service.current())
                && !service.loadError().isEmpty()) {
            sampleStatus.setText(service.loadError());
        } else {
            sampleStatus.setText("Sampel " + (sampleIndex + 1)
                    + " dari " + samples.size());
        }
    }

    private void playSampleAt(int idx, boolean openPlayer) {
        if (samples.isEmpty() || service == null) {
            if (!samplesLoaded) loadSamples();
            return;
        }
        sampleIndex = Math.max(0, Math.min(idx, samples.size() - 1));
        List<Track> queue = new ArrayList<>();
        for (Track t : samples) queue.add(preferDownloaded(t));
        service.playQueue(queue, sampleIndex);
        updateSamplesUi();
        if (openPlayer) showPlayer();
    }

    private void toggleSample() {
        Track t = currentSample();
        if (t == null) {
            loadSamples();
            return;
        }
        if (service != null && t.equals(service.current())) {
            service.toggle();
            updateSamplesUi();
        } else {
            playSampleAt(sampleIndex, false);
        }
    }

    private void nextSample() {
        if (samples.isEmpty()) {
            loadSamples();
            return;
        }
        int next = (sampleIndex + 1) % samples.size();
        playSampleAt(next, false);
    }

    private void prevSample() {
        if (samples.isEmpty()) {
            loadSamples();
            return;
        }
        int prev = (sampleIndex - 1 + samples.size()) % samples.size();
        playSampleAt(prev, false);
    }

    // ================= v13: unduh offline =================

    /** Lagu yang sudah terunduh diputar dari file lokalnya. */
    private Track preferDownloaded(Track t) {
        Track downloaded = store.downloadedTrack(t);
        if (downloaded != null
                && new java.io.File(downloaded.localPath).isFile()) {
            return downloaded;
        }
        return t;
    }

    private java.io.File downloadFileFor(Track track) {
        java.io.File dir = new java.io.File(getFilesDir(), "unduhan");
        String safe = track.id.replaceAll("[^A-Za-z0-9_-]", "_");
        return new java.io.File(dir, safe + ".aac");
    }

    private long downloadsBytes() {
        long total = 0;
        for (Track t : store.downloads()) {
            java.io.File f = new java.io.File(t.localPath);
            if (f.isFile()) total += f.length();
        }
        return total;
    }

    private String formatBytes(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return (bytes / 1024) + " KB";
        return String.format(Locale.US, "%.1f MB", bytes / 1048576.0);
    }

    /**
     * Unduh audio ke penyimpanan aplikasi. Streaming tetap jalur
     * utama; unduhan hanya opsional buat dengar offline. File rusak
     * atau kepotong tidak disimpan.
     */
    private void downloadTrack(Track track) {
        if (store.isDownloaded(track)) {
            toast("\"" + track.title + "\" sudah terunduh.");
            return;
        }
        if (!downloadingIds.add(track.id)) {
            toast("\"" + track.title + "\" lagi diunduh…");
            return;
        }
        toast("Mengunduh \"" + track.title + "\"…");
        Api.IO.execute(() -> {
            String error = null;
            java.io.File target = downloadFileFor(track);
            java.io.File tmp = new java.io.File(
                    target.getParentFile(), target.getName() + ".part");
            try {
                if (!target.getParentFile().exists()
                        && !target.getParentFile().mkdirs()) {
                    throw new java.io.IOException(
                            "Folder unduhan tidak bisa dibuat.");
                }
                boolean ok = fetchDownloadFile(track, tmp);
                if (!ok) {
                    // Server belum punya file utuh: panaskan dulu,
                    // persis jalur cadangan streaming.
                    runOnUiThread(() -> toast(
                            "Menyiapkan lagu di server buat diunduh…"));
                    boolean warmed = Api.warmCache(track,
                            new Api.WarmCallback() {
                                @Override
                                public void onStatus(String status) {
                                }

                                @Override
                                public void onProgress(int percent) {
                                }

                                @Override
                                public boolean isCancelled() {
                                    return false;
                                }
                            }, System.currentTimeMillis() + 4 * 60 * 1000L);
                    if (warmed) ok = fetchDownloadFile(track, tmp);
                }
                if (!ok) {
                    throw new java.io.IOException(
                            "Server belum bisa memberi file lagu ini.");
                }
                long size = tmp.length();
                long minSize = track.durationSec() > 0
                        ? Math.max(100_000L, track.durationSec() * 6_000L)
                        : 100_000L;
                if (size < minSize) {
                    throw new java.io.IOException(
                            "File dari server kepotong (" + formatBytes(size)
                                    + "), tidak disimpan.");
                }
                if (target.exists() && !target.delete()) {
                    throw new java.io.IOException(
                            "File unduhan lama tidak bisa diganti.");
                }
                if (!tmp.renameTo(target)) {
                    throw new java.io.IOException(
                            "File unduhan tidak bisa disimpan.");
                }
                store.addDownload(track.withLocal(target.getAbsolutePath()));
            } catch (Exception e) {
                error = e.getMessage() == null
                        ? "Unduhan gagal." : e.getMessage();
                //noinspection ResultOfMethodCallIgnored
                tmp.delete();
            } finally {
                downloadingIds.remove(track.id);
            }
            final String finalError = error;
            runOnUiThread(() -> {
                if (finalError == null) {
                    toast("\"" + track.title + "\" terunduh, bisa diputar offline.");
                    if (tab.equals("pustaka")) renderLibrary();
                } else {
                    toast("Unduh gagal: " + finalError);
                }
            });
        });
    }

    /** Ambil file utuh sekali jalan. true kalau byte-nya lengkap. */
    private boolean fetchDownloadFile(Track track, java.io.File tmp) {
        java.net.HttpURLConnection c = null;
        try {
            c = (java.net.HttpURLConnection) new java.net.URL(
                    Api.streamUrl(track, 1)).openConnection();
            c.setConnectTimeout(20000);
            c.setReadTimeout(60000);
            c.setInstanceFollowRedirects(true);
            c.setRequestProperty("User-Agent", Api.USER_AGENT);
            int code = c.getResponseCode();
            if (code < 200 || code >= 300) return false;
            String type = c.getContentType();
            if (type != null && type.contains("json")) return false;
            long total = c.getContentLengthLong();
            long written = 0;
            int lastPct = -1;
            try (java.io.InputStream in = c.getInputStream();
                 java.io.FileOutputStream out =
                         new java.io.FileOutputStream(tmp)) {
                byte[] buf = new byte[64 * 1024];
                int n;
                while ((n = in.read(buf)) > 0) {
                    out.write(buf, 0, n);
                    written += n;
                    if (total > 0) {
                        int pct = (int) (written * 100 / total);
                        if (pct >= lastPct + 25 && pct < 100) {
                            lastPct = pct;
                            final int shown = pct;
                            runOnUiThread(() -> toast("Mengunduh \""
                                    + track.title + "\" " + shown + "%…"));
                        }
                    }
                }
            }
            return total <= 0 || written >= total;
        } catch (Exception e) {
            return false;
        } finally {
            if (c != null) c.disconnect();
        }
    }

    private void deleteDownload(Track track) {
        Track removed = store.removeDownload(track);
        if (removed == null) {
            toast("Lagu ini belum terunduh.");
            return;
        }
        //noinspection ResultOfMethodCallIgnored
        new java.io.File(removed.localPath).delete();
        toast("Unduhan \"" + track.title + "\" dihapus.");
        if (tab.equals("pustaka")) renderLibrary();
    }

    private void confirmClearDownloads() {
        List<Track> downloads = store.downloads();
        if (downloads.isEmpty()) {
            toast("Belum ada unduhan.");
            return;
        }
        new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle("Hapus semua unduhan?")
                .setMessage(downloads.size() + " lagu ("
                        + formatBytes(downloadsBytes())
                        + ") dihapus dari HP ini. Lagunya tetap bisa "
                        + "distreaming dan diunduh lagi.")
                .setPositiveButton("Hapus", (dialog, which) -> {
                    for (Track t : store.downloads()) {
                        //noinspection ResultOfMethodCallIgnored
                        new java.io.File(t.localPath).delete();
                    }
                    store.clearDownloads();
                    toast("Semua unduhan dihapus.");
                    if (tab.equals("pustaka")) renderLibrary();
                    if (detailOverlay.getVisibility() == View.VISIBLE
                            && !detailStack.isEmpty()) detailStack.peek().run();
                })
                .setNegativeButton("Batal", null)
                .show();
    }

    /** Bagikan lirik lagu sekarang: baris aktif atau awal lirik. */
    private void shareLyrics() {
        if (service == null || service.current() == null) return;
        Track track = service.current();
        String text = null;
        if (lyricsResult != null && track.id.equals(lyricsForId)) {
            if (activeLyricIdx >= 0
                    && activeLyricIdx < lyricsResult.lines.size()) {
                text = lyricsResult.lines.get(activeLyricIdx).text;
            } else if (lyricsResult.plain != null
                    && !lyricsResult.plain.trim().isEmpty()) {
                String plain = lyricsResult.plain.trim();
                text = plain.length() > 280 ? plain.substring(0, 280) : plain;
            } else if (!lyricsResult.lines.isEmpty()) {
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < Math.min(4, lyricsResult.lines.size()); i++) {
                    sb.append(lyricsResult.lines.get(i).text).append("\n");
                }
                text = sb.toString().trim();
            }
        }
        if (text == null || text.trim().isEmpty()) {
            ensureLyrics(track, false);
            toast("Liriknya belum ketemu buat lagu ini.");
            return;
        }
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_TEXT, "\"" + text.trim() + "\"\n"
                + track.title + " - " + track.artist
                + "\nDiputar di Rido Music");
        startActivity(Intent.createChooser(send, "Bagikan lirik"));
    }


    // ================= mini player =================

    private FrameLayout buildMiniPlayer() {
        FrameLayout wrap = new FrameLayout(this);
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(roundedStroke(0xFF1E1E1E, 16));
        FrameLayout.LayoutParams cardLp = new FrameLayout.LayoutParams(-1, -2);
        cardLp.setMargins(dp(8), dp(4), dp(8), dp(4));
        wrap.addView(card, cardLp);

        miniProgress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        miniProgress.setMax(1000);
        miniProgress.setProgressDrawable(getResources().getDrawable(android.R.drawable.progress_horizontal));
        miniProgress.getProgressDrawable().setTint(TEXT);
        card.addView(miniProgress, new LinearLayout.LayoutParams(-1, dp(2)));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(12), dp(8), dp(8), dp(8));
        miniCover = coverView(dp(48), 8);
        row.addView(miniCover, new LinearLayout.LayoutParams(dp(48), dp(48)));
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setPadding(dp(12), 0, dp(8), 0);
        miniTitle = text("", 15, TEXT, true);
        miniTitle.setSingleLine(true);
        miniTitle.setEllipsize(TextUtils.TruncateAt.END);
        miniArtist = text("", 13, MUTED, false);
        miniArtist.setSingleLine(true);
        miniArtist.setEllipsize(TextUtils.TruncateAt.END);
        texts.addView(miniTitle);
        texts.addView(miniArtist);
        row.addView(texts, new LinearLayout.LayoutParams(0, -2, 1f));
        miniEq = new FxView(this, FxView.EQ);
        miniEq.setAccent(ACCENT);
        LinearLayout.LayoutParams eqLp = new LinearLayout.LayoutParams(dp(24), dp(20));
        eqLp.rightMargin = dp(4);
        row.addView(miniEq, eqLp);
        miniPlay = new IconView(this, IconView.PLAY);
        miniPlay.setColor(TEXT);
        miniPlay.setContentDescription("Putar atau jeda");
        miniPlay.setOnClickListener(v -> {
            if (service != null) service.toggle();
        });
        row.addView(miniPlay, new LinearLayout.LayoutParams(dp(48), dp(48)));
        IconView miniNext = new IconView(this, IconView.NEXT);
        miniNext.setColor(TEXT);
        miniNext.setContentDescription("Lagu berikutnya");
        miniNext.setOnClickListener(v -> {
            if (service != null) service.next(true);
        });
        row.addView(miniNext, new LinearLayout.LayoutParams(dp(44), dp(44)));
        card.addView(row);
        card.setOnClickListener(v -> showPlayer());
        // Geser mini player: kiri lagu berikutnya, kanan sebelumnya.
        final float[] miniTouchX = {-1f};
        card.setOnTouchListener((v, e) -> {
            if (e.getAction() == MotionEvent.ACTION_DOWN) {
                miniTouchX[0] = e.getX();
                v.animate().scaleX(0.99f).scaleY(0.99f).setDuration(100)
                        .setInterpolator(EASE).start();
            } else if (e.getAction() == MotionEvent.ACTION_UP) {
                float dx = e.getX() - miniTouchX[0];
                v.animate().scaleX(1f).scaleY(1f).setDuration(180)
                        .setInterpolator(EASE).start();
                if (service != null && dx < -dp(64)) {
                    coverDir = 1;
                    service.next(true);
                    return true;
                }
                if (service != null && dx > dp(64)) {
                    coverDir = -1;
                    service.prev();
                    return true;
                }
            } else if (e.getAction() == MotionEvent.ACTION_CANCEL) {
                v.animate().scaleX(1f).scaleY(1f).setDuration(180)
                        .setInterpolator(EASE).start();
            }
            return false;
        });
        return wrap;
    }

    // ================= player penuh =================

    private FrameLayout buildPlayerOverlay() {
        FrameLayout overlay = new FrameLayout(this);
        overlay.setBackgroundColor(BG);
        // Latar blur halus dari cover, digelapkan jauh supaya teks
        // tetap terbaca dan cover yang jadi warna utamanya.
        playerBg = new ImageView(this);
        playerBg.setScaleType(ImageView.ScaleType.CENTER_CROP);
        playerBg.setAlpha(0.5f);
        overlay.addView(playerBg, new FrameLayout.LayoutParams(-1, -1));
        View veil = new View(this);
        veil.setBackground(new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0x990F0F0F, 0xCC0F0F0F, 0xFF0F0F0F}));
        overlay.addView(veil, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(24), dp(8), dp(24), dp(8));
        overlay.addView(col, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout topRow = new LinearLayout(this);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);
        IconView down = new IconView(this, IconView.CHEVRON_DOWN);
        down.setColor(TEXT);
        down.setContentDescription("Tutup player");
        down.setOnClickListener(v -> hidePlayer());
        topRow.addView(down, new LinearLayout.LayoutParams(dp(44), dp(44)));
        TextView label = text("Sedang diputar", 14, TEXT, true);
        label.setGravity(Gravity.CENTER);
        topRow.addView(label, new LinearLayout.LayoutParams(0, -2, 1f));
        IconView dots = new IconView(this, IconView.DOTS);
        dots.setColor(TEXT);
        dots.setContentDescription("Pilihan lagu");
        dots.setOnClickListener(v -> showPlayerMenu());
        topRow.addView(dots, new LinearLayout.LayoutParams(dp(44), dp(44)));
        col.addView(topRow);

        int screenW = getResources().getDisplayMetrics().widthPixels;
        int screenH = getResources().getDisplayMetrics().heightPixels;
        // Cover menyesuaikan tinggi layar: semua kontrol dan tab
        // Berikutnya/Lirik harus muat utuh, tidak terpotong tepi.
        int coverSize = Math.min(screenW - dp(48),
                Math.max(dp(216), Math.min(dp(320), screenH - dp(552))));
        coverWrap = new FrameLayout(this);
        // Bayangan halus satu, cover terasa terangkat dari latar hitam.
        coverWrap.setElevation(dp(12));
        coverBack = coverView(coverSize, 12);
        coverBack.setAlpha(0f);
        coverWrap.addView(coverBack, new FrameLayout.LayoutParams(coverSize, coverSize));
        bigCover = coverView(coverSize, 12);
        bigCover.setContentDescription("Cover lagu, ketuk buat lirik layar penuh, geser buat ganti lagu");
        coverWrap.addView(bigCover, new FrameLayout.LayoutParams(coverSize, coverSize));
        LinearLayout.LayoutParams coverLp = new LinearLayout.LayoutParams(coverSize, coverSize);
        coverLp.gravity = Gravity.CENTER_HORIZONTAL;
        coverLp.topMargin = dp(12);
        coverLp.bottomMargin = dp(16);
        col.addView(coverWrap, coverLp);
        // Ketuk cover membuka lirik, geser kiri/kanan ganti lagu.
        final float[] coverTouchX = {-1f};
        coverWrap.setOnTouchListener((v, e) -> {
            if (e.getAction() == MotionEvent.ACTION_DOWN) {
                coverTouchX[0] = e.getX();
                v.animate().scaleX(0.99f).scaleY(0.99f).setDuration(120)
                        .setInterpolator(EASE).start();
                return true;
            }
            if (e.getAction() == MotionEvent.ACTION_UP) {
                float dx = e.getX() - coverTouchX[0];
                v.animate().scaleX(lastPlayingShown ? 1f : 0.94f)
                        .scaleY(lastPlayingShown ? 1f : 0.94f)
                        .setDuration(220).setInterpolator(EASE).start();
                if (service != null && dx < -dp(56)) {
                    coverDir = 1;
                    service.next(true);
                } else if (service != null && dx > dp(56)) {
                    coverDir = -1;
                    service.prev();
                } else if (Math.abs(dx) < dp(12)) {
                    openLyricsFull();
                }
                return true;
            }
            if (e.getAction() == MotionEvent.ACTION_CANCEL) {
                v.animate().scaleX(lastPlayingShown ? 1f : 0.94f)
                        .scaleY(lastPlayingShown ? 1f : 0.94f)
                        .setDuration(220).setInterpolator(EASE).start();
                return true;
            }
            return true;
        });

        // Judul dan artis di kiri, hati di kanan, seperti tata letak
        // player contoh user. Judul panjang berjalan pelan (marquee).
        LinearLayout titleRow = new LinearLayout(this);
        titleRow.setOrientation(LinearLayout.HORIZONTAL);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout titleCol = new LinearLayout(this);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        playerTitle = text("", 24, TEXT, true);
        playerTitle.setSingleLine(true);
        playerTitle.setEllipsize(TextUtils.TruncateAt.MARQUEE);
        playerTitle.setMarqueeRepeatLimit(-1);
        playerTitle.setSelected(true);
        titleCol.addView(playerTitle);
        playerArtist = text("", 16, MUTED, false);
        playerArtist.setSingleLine(true);
        playerArtist.setEllipsize(TextUtils.TruncateAt.END);
        playerArtist.setPadding(0, dp(4), 0, 0);
        titleCol.addView(playerArtist);
        titleRow.addView(titleCol, new LinearLayout.LayoutParams(0, -2, 1f));
        btnFav = new IconView(this, IconView.HEART);
        btnFav.setColor(TEXT);
        btnFav.setContentDescription("Suka");
        btnFav.setOnClickListener(v -> {
            if (service != null && service.current() != null) {
                boolean now = store.toggleFavorite(service.current());
                // Denyut kecil sekali, tanda hati berubah keadaan.
                v.setScaleX(0.82f);
                v.setScaleY(0.82f);
                v.animate().scaleX(1f).scaleY(1f).setDuration(240)
                        .setInterpolator(EASE).start();
                toast(now ? "Masuk favorit." : "Dihapus dari favorit.");
                syncSoon();
                refreshAll();
            }
        });
        LinearLayout.LayoutParams favLp = new LinearLayout.LayoutParams(dp(52), dp(52));
        favLp.leftMargin = dp(8);
        titleRow.addView(btnFav, favLp);
        col.addView(titleRow);
        LinearLayout statusRow = new LinearLayout(this);
        statusRow.setOrientation(LinearLayout.HORIZONTAL);
        statusRow.setGravity(Gravity.CENTER_VERTICAL);
        statusRow.setPadding(0, dp(8), 0, 0);
        bufferRing = new FxView(this, FxView.RING);
        bufferRing.setAccent(ACCENT);
        bufferRing.setVisibility(View.GONE);
        LinearLayout.LayoutParams ringLp = new LinearLayout.LayoutParams(dp(16), dp(16));
        ringLp.rightMargin = dp(8);
        statusRow.addView(bufferRing, ringLp);
        playerStatus = text("", 13, MUTED, false);
        playerStatus.setOnClickListener(v -> {
            if (service != null && !service.isLoading()
                    && !service.loadError().isEmpty()) {
                service.retryCurrent();
            }
        });
        statusRow.addView(playerStatus, new LinearLayout.LayoutParams(0, -2, 1f));
        col.addView(statusRow);
        // Diagnostik kecil di bawah status: versi, mode, percobaan,
        // kode error terakhir. Ketuk buat menyalin log lengkapnya.
        playerDiag = text("", 11, MUTED, false);
        playerDiag.setSingleLine(true);
        playerDiag.setEllipsize(TextUtils.TruncateAt.END);
        playerDiag.setPadding(0, dp(4), 0, 0);
        playerDiag.setOnClickListener(v -> {
            if (service == null) return;
            android.content.ClipboardManager cm = (android.content.ClipboardManager)
                    getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(android.content.ClipData.newPlainText(
                        "Rido Music diagnostik", service.diagLogText()));
                toast("Log diagnostik disalin. Tempel ke chat buat dicek.");
            }
        });
        col.addView(playerDiag);

        // Baris aksi: suka, putar berikutnya, bagikan, antrean
        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams actLp = new LinearLayout.LayoutParams(-1, -2);
        actLp.topMargin = dp(8);
        col.addView(actions, actLp);

        btnEnqueue = new IconView(this, IconView.MUSIC);
        btnEnqueue.setColor(TEXT);
        btnEnqueue.setContentDescription("Putar berikutnya");
        btnEnqueue.setOnClickListener(v -> {
            if (service == null || service.current() == null) return;
            service.enqueueNext(service.current());
            toast("Lagu ini diputar lagi berikutnya.");
        });
        actions.addView(btnEnqueue, new LinearLayout.LayoutParams(dp(48), dp(48)));

        IconView btnShare = new IconView(this, IconView.SHARE);
        btnShare.setColor(TEXT);
        btnShare.setContentDescription("Bagikan");
        btnShare.setOnClickListener(v -> {
            if (service != null && service.current() != null) shareTrack(service.current());
        });
        actions.addView(btnShare, new LinearLayout.LayoutParams(dp(48), dp(48)));

        TextView btnLyricsFull = text("Lirik", 14, TEXT, true);
        btnLyricsFull.setPadding(dp(16), dp(9), dp(16), dp(9));
        btnLyricsFull.setBackground(rounded(SURFACE2, 999));
        btnLyricsFull.setContentDescription("Lirik layar penuh");
        btnLyricsFull.setOnClickListener(v -> openLyricsFull());
        pressable(btnLyricsFull);
        LinearLayout.LayoutParams lyricsBtnLp =
                new LinearLayout.LayoutParams(-2, -2);
        lyricsBtnLp.leftMargin = dp(8);
        actions.addView(btnLyricsFull, lyricsBtnLp);

        View actSpacer = new View(this);
        actions.addView(actSpacer, new LinearLayout.LayoutParams(0, 1, 1f));

        IconView btnQueue = new IconView(this, IconView.QUEUE);
        btnQueue.setColor(TEXT);
        btnQueue.setContentDescription("Antrean");
        btnQueue.setOnClickListener(v -> openSheet("berikutnya"));
        actions.addView(btnQueue, new LinearLayout.LayoutParams(dp(48), dp(48)));

        seekBar = new SeekBar(this);
        seekBar.setMax(1000);
        seekBar.getProgressDrawable().setTint(TEXT);
        seekBar.getThumb().setTint(TEXT);
        LinearLayout.LayoutParams seekLp = new LinearLayout.LayoutParams(-1, -2);
        seekLp.topMargin = dp(8);
        col.addView(seekBar, seekLp);
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                if (fromUser && service != null) {
                    int dur = service.durationMs();
                    timeNow.setText(fmt(dur > 0 ? (int) ((long) dur * progress / 1000) : 0));
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar sb) {
                seeking = true;
                // Pegangan membesar saat digeser, waktu tujuan tampil.
                sb.animate().scaleY(1.6f).setDuration(160).setInterpolator(EASE).start();
                timeNow.setTextColor(TEXT);
            }

            @Override
            public void onStopTrackingTouch(SeekBar sb) {
                seeking = false;
                sb.animate().scaleY(1f).setDuration(200).setInterpolator(EASE).start();
                timeNow.setTextColor(MUTED);
                if (service != null) {
                    int dur = service.durationMs();
                    if (dur > 0) service.seekTo((int) ((long) dur * sb.getProgress() / 1000));
                }
            }
        });

        LinearLayout times = new LinearLayout(this);
        times.setOrientation(LinearLayout.HORIZONTAL);
        timeNow = text("0:00", 12, MUTED, false);
        timeTotal = text("0:00", 12, MUTED, false);
        timeTotal.setGravity(Gravity.END);
        times.addView(timeNow, new LinearLayout.LayoutParams(0, -2, 1f));
        times.addView(timeTotal, new LinearLayout.LayoutParams(0, -2, 1f));
        col.addView(times);

        // Kontrol utama
        LinearLayout controls = new LinearLayout(this);
        controls.setOrientation(LinearLayout.HORIZONTAL);
        controls.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams ctrlLp = new LinearLayout.LayoutParams(-1, -2);
        ctrlLp.topMargin = dp(12);
        col.addView(controls, ctrlLp);

        btnShuffle = new IconView(this, IconView.SHUFFLE);
        btnShuffle.setColor(MUTED);
        btnShuffle.setContentDescription("Acak");
        btnShuffle.setOnClickListener(v -> {
            if (service != null) {
                service.setShuffle(!service.isShuffle());
                toast(service.isShuffle() ? "Acak nyala." : "Acak mati.");
            }
        });
        FrameLayout shuffleWrap = new FrameLayout(this);
        shuffleWrap.addView(btnShuffle, new FrameLayout.LayoutParams(dp(48), dp(48)));
        shuffleDot = new View(this);
        shuffleDot.setBackground(circle(ACCENT));
        shuffleDot.setVisibility(View.GONE);
        FrameLayout.LayoutParams shuffleDotLp = new FrameLayout.LayoutParams(dp(5), dp(5));
        shuffleDotLp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        shuffleDotLp.bottomMargin = dp(2);
        shuffleWrap.addView(shuffleDot, shuffleDotLp);
        controls.addView(shuffleWrap, new LinearLayout.LayoutParams(dp(48), dp(48)));
        controls.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));

        IconView btnPrev = new IconView(this, IconView.PREV);
        btnPrev.setColor(TEXT);
        btnPrev.setContentDescription("Lagu sebelumnya");
        btnPrev.setOnClickListener(v -> {
            coverDir = -1;
            if (service != null) service.prev();
        });
        controls.addView(btnPrev, new LinearLayout.LayoutParams(dp(56), dp(56)));

        btnPlay = new IconView(this, IconView.PLAY);
        btnPlay.setColor(Color.BLACK);
        btnPlay.setBackground(circle(TEXT));
        btnPlay.setContentDescription("Putar atau jeda");
        btnPlay.setOnClickListener(v -> {
            if (service != null) service.toggle();
        });
        LinearLayout.LayoutParams playLp = new LinearLayout.LayoutParams(dp(68), dp(68));
        playLp.leftMargin = dp(16);
        playLp.rightMargin = dp(16);
        controls.addView(btnPlay, playLp);

        IconView btnNext = new IconView(this, IconView.NEXT);
        btnNext.setColor(TEXT);
        btnNext.setContentDescription("Lagu berikutnya");
        btnNext.setOnClickListener(v -> {
            coverDir = 1;
            if (service != null) service.next(true);
        });
        controls.addView(btnNext, new LinearLayout.LayoutParams(dp(56), dp(56)));
        controls.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));

        FrameLayout repeatWrap = new FrameLayout(this);
        btnRepeat = new IconView(this, IconView.REPEAT);
        btnRepeat.setColor(MUTED);
        btnRepeat.setContentDescription("Ulang");
        btnRepeat.setOnClickListener(v -> {
            if (service != null) {
                service.cycleRepeat();
                int m = service.repeatMode();
                toast(m == PlayerService.REPEAT_OFF ? "Ulang mati."
                        : m == PlayerService.REPEAT_ALL ? "Ulang semua lagu." : "Ulang lagu ini.");
            }
        });
        repeatWrap.addView(btnRepeat, new FrameLayout.LayoutParams(dp(48), dp(48)));
        repeatBadge = text("1", 10, TEXT, true);
        repeatBadge.setVisibility(View.GONE);
        FrameLayout.LayoutParams badgeLp = new FrameLayout.LayoutParams(-2, -2);
        badgeLp.gravity = Gravity.TOP | Gravity.END;
        repeatWrap.addView(repeatBadge, badgeLp);
        repeatDot = new View(this);
        repeatDot.setBackground(circle(ACCENT));
        repeatDot.setVisibility(View.GONE);
        FrameLayout.LayoutParams repeatDotLp = new FrameLayout.LayoutParams(dp(5), dp(5));
        repeatDotLp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        repeatDotLp.bottomMargin = dp(2);
        repeatWrap.addView(repeatDot, repeatDotLp);
        controls.addView(repeatWrap, new LinearLayout.LayoutParams(dp(48), dp(48)));

        pressable(btnFav); pressable(btnEnqueue); pressable(btnShare); pressable(btnQueue);
        pressable(btnShuffle); pressable(btnPrev); pressable(btnPlay);
        pressable(btnNext); pressable(btnRepeat);

        // Pegangan Berikutnya / Lirik, garis bawah bergeser ke tab aktif.
        sheetTabsRow = new LinearLayout(this);
        sheetTabsRow.setOrientation(LinearLayout.HORIZONTAL);
        sheetTabsRow.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams stLp = new LinearLayout.LayoutParams(-1, -2);
        stLp.topMargin = dp(10);
        col.addView(sheetTabsRow, stLp);
        tabQueue = text("Berikutnya", 15, TEXT, true);
        tabQueue.setGravity(Gravity.CENTER);
        tabQueue.setPadding(dp(8), dp(12), dp(8), dp(12));
        tabQueue.setOnClickListener(v -> openSheet("berikutnya"));
        sheetTabsRow.addView(tabQueue, new LinearLayout.LayoutParams(dp(128), -2));
        tabLyrics = text("Lirik", 15, MUTED, true);
        tabLyrics.setGravity(Gravity.CENTER);
        tabLyrics.setPadding(dp(8), dp(12), dp(8), dp(12));
        tabLyrics.setOnClickListener(v -> openSheet("lirik"));
        sheetTabsRow.addView(tabLyrics, new LinearLayout.LayoutParams(dp(128), -2));
        FrameLayout indicatorWrap = new FrameLayout(this);
        sheetIndicator = new View(this);
        sheetIndicator.setBackground(rounded(TEXT, 2));
        FrameLayout.LayoutParams indLp = new FrameLayout.LayoutParams(dp(56), dp(3));
        indLp.gravity = Gravity.CENTER_HORIZONTAL;
        indicatorWrap.addView(sheetIndicator, indLp);
        col.addView(indicatorWrap, new LinearLayout.LayoutParams(-1, dp(3)));

        // Lembar antrean/lirik
        sheetFrame = new FrameLayout(this);
        // Hitam tembus pandang tipis: hue blur cover di belakangnya
        // tetap terasa, teks lirik/antrean tetap terbaca.
        sheetFrame.setBackground(rounded(0xF2111111, 20));
        sheetFrame.setVisibility(View.GONE);
        FrameLayout.LayoutParams sheetLp = new FrameLayout.LayoutParams(-1, -1);
        sheetLp.topMargin = dp(120);
        overlay.addView(sheetFrame, sheetLp);

        LinearLayout sheetCol = new LinearLayout(this);
        sheetCol.setOrientation(LinearLayout.VERTICAL);
        sheetCol.setPadding(0, dp(12), 0, 0);
        sheetFrame.addView(sheetCol, new FrameLayout.LayoutParams(-1, -1));

        View handle = new View(this);
        handle.setBackground(rounded(FAINT, 2));
        LinearLayout.LayoutParams handleLp = new LinearLayout.LayoutParams(dp(40), dp(4));
        handleLp.gravity = Gravity.CENTER_HORIZONTAL;
        sheetCol.addView(handle, handleLp);

        LinearLayout sheetHead = new LinearLayout(this);
        sheetHead.setOrientation(LinearLayout.HORIZONTAL);
        sheetHead.setGravity(Gravity.CENTER_VERTICAL);
        sheetHead.setPadding(dp(20), dp(12), dp(8), dp(8));
        TextView sheetTitle = text("Berikutnya", 18, TEXT, true);
        sheetTitle.setTag("sheetTitle");
        sheetHead.addView(sheetTitle, new LinearLayout.LayoutParams(0, -2, 1f));
        IconView sheetClose = new IconView(this, IconView.CHEVRON_DOWN);
        sheetClose.setColor(TEXT);
        sheetClose.setContentDescription("Tutup antrean");
        sheetClose.setOnClickListener(v -> closeSheet());
        sheetHead.addView(sheetClose, new LinearLayout.LayoutParams(dp(44), dp(44)));
        sheetCol.addView(sheetHead);
        this.sheetTitleView = sheetTitle;
        // Tarik pegangan/kepala sheet ke bawah buat menutupnya.
        final float[] sheetDragY = {-1f};
        View.OnTouchListener sheetDrag = (v, e) -> {
            if (e.getAction() == MotionEvent.ACTION_DOWN) {
                sheetDragY[0] = e.getRawY();
                return true;
            }
            if (e.getAction() == MotionEvent.ACTION_MOVE && sheetDragY[0] >= 0) {
                float dy = Math.max(0f, e.getRawY() - sheetDragY[0]);
                sheetFrame.setTranslationY(dy);
                return true;
            }
            if (e.getAction() == MotionEvent.ACTION_UP
                    || e.getAction() == MotionEvent.ACTION_CANCEL) {
                float dy = sheetFrame.getTranslationY();
                sheetDragY[0] = -1f;
                if (dy > dp(96)) {
                    closeSheet();
                } else {
                    sheetFrame.animate().translationY(0f).setDuration(240)
                            .setInterpolator(EASE).start();
                }
                return true;
            }
            return true;
        };
        handle.setOnTouchListener(sheetDrag);
        sheetHead.setOnTouchListener(sheetDrag);

        sheetScroll = new ScrollView(this);
        sheetScroll.setVerticalScrollBarEnabled(false);
        sheetScroll.setOnTouchListener((v, e) -> {
            lastLyricsManualScroll = System.currentTimeMillis();
            return false;
        });
        LinearLayout sheetBody = new LinearLayout(this);
        sheetBody.setOrientation(LinearLayout.VERTICAL);
        sheetBody.setPadding(0, 0, 0, dp(24));
        sheetScroll.addView(sheetBody);
        sheetCol.addView(sheetScroll, new LinearLayout.LayoutParams(-1, 0, 1f));

        queueBox = new LinearLayout(this);
        queueBox.setOrientation(LinearLayout.VERTICAL);
        sheetBody.addView(queueBox);

        lyricsBox = new LinearLayout(this);
        lyricsBox.setOrientation(LinearLayout.VERTICAL);
        lyricsBox.setPadding(dp(28), dp(8), dp(28), dp(8));
        lyricsBox.setVisibility(View.GONE);
        lyricsArt = artworkView("empty_lyrics.jpg", 20);
        lyricsArt.setContentDescription("Ilustrasi lirik kosong");
        LinearLayout.LayoutParams artLp = new LinearLayout.LayoutParams(dp(220), dp(165));
        artLp.gravity = Gravity.CENTER_HORIZONTAL;
        artLp.topMargin = dp(24);
        lyricsArt.setLayoutParams(artLp);
        lyricsArt.setVisibility(View.GONE);
        lyricsBox.addView(lyricsArt);
        lyricsStatus = text("Mengambil lirik…", 15, MUTED, false);
        lyricsStatus.setGravity(Gravity.CENTER);
        lyricsStatus.setPadding(dp(8), dp(40), dp(8), dp(16));
        lyricsBox.addView(lyricsStatus);
        lyricsLinesBox = new LinearLayout(this);
        lyricsLinesBox.setOrientation(LinearLayout.VERTICAL);
        lyricsBox.addView(lyricsLinesBox);
        lyricsRetry = text("Coba lagi", 14, TEXT, true);
        lyricsRetry.setGravity(Gravity.CENTER);
        lyricsRetry.setPadding(dp(20), dp(12), dp(20), dp(12));
        lyricsRetry.setBackground(rounded(SURFACE2, 8));
        LinearLayout.LayoutParams retryLp = new LinearLayout.LayoutParams(-2, -2);
        retryLp.gravity = Gravity.CENTER_HORIZONTAL;
        retryLp.topMargin = dp(8);
        lyricsRetry.setLayoutParams(retryLp);
        lyricsRetry.setVisibility(View.GONE);
        lyricsRetry.setOnClickListener(v -> {
            if (service != null && service.current() != null) {
                ensureLyrics(service.current(), true);
            }
        });
        lyricsBox.addView(lyricsRetry);
        TextView lyricsCredit = text("Lirik dari LRCLib", 11, FAINT, false);
        lyricsCredit.setGravity(Gravity.CENTER);
        lyricsCredit.setPadding(0, dp(24), 0, 0);
        lyricsBox.addView(lyricsCredit);
        sheetBody.addView(lyricsBox);
        return overlay;
    }

    private TextView sheetTitleView;

    private void openSheet(String which) {
        sheetTab = which;
        tabQueue.setTextColor(which.equals("berikutnya") ? TEXT : MUTED);
        tabLyrics.setTextColor(which.equals("lirik") ? TEXT : MUTED);
        if (sheetIndicator != null) {
            sheetIndicator.animate()
                    .translationX(which.equals("lirik") ? dp(64) : -dp(64))
                    .setDuration(260).setInterpolator(EASE).start();
        }
        sheetTitleView.setText(which.equals("lirik") ? "Lirik" : "Berikutnya");
        queueBox.setVisibility(which.equals("berikutnya") ? View.VISIBLE : View.GONE);
        lyricsBox.setVisibility(which.equals("lirik") ? View.VISIBLE : View.GONE);
        if (which.equals("berikutnya")) renderQueue(true);
        if (which.equals("lirik") && service != null && service.current() != null) {
            ensureLyrics(service.current(), false);
            renderLyrics();
            updateLyricsHighlight(true);
            startKaraokeTicker();
        }
        if (sheetFrame.getVisibility() != View.VISIBLE) {
            sheetFrame.setVisibility(View.VISIBLE);
            sheetFrame.setTranslationY(dp(240));
            sheetFrame.animate().translationY(0f).setDuration(300)
                    .setInterpolator(EASE).start();
        }
    }

    private void closeSheet() {
        sheetFrame.animate().translationY(dp(320)).setDuration(220).setInterpolator(EASE)
                .withEndAction(() -> sheetFrame.setVisibility(View.GONE)).start();
    }

    private void renderQueue(boolean force) {
        if (service == null) return;
        List<Track> queue = service.queue();
        StringBuilder ids = new StringBuilder();
        for (Track t : queue) ids.append(t.id).append(",");
        String key = queue.size() + "|" + service.index() + "|"
                + (service.current() == null ? "-" : service.current().id)
                + "|" + ids;
        if (!force && key.equals(queueShownFor)) return;
        queueShownFor = key;
        queueBox.removeAllViews();
        if (queue.isEmpty()) {
            queueBox.addView(emptyText("Antrean kosong."));
            return;
        }
        // Aksi antrean: simpan jadi playlist, bersihkan sisakan lagu jalan.
        LinearLayout queueActions = new LinearLayout(this);
        queueActions.setOrientation(LinearLayout.HORIZONTAL);
        queueActions.setPadding(dp(16), dp(4), dp(8), dp(8));
        queueActions.addView(pillButton("Simpan jadi playlist", false, v ->
                showCreatePlaylist(new ArrayList<>(service.queue()), null)));
        queueActions.addView(pillButton("Bersihkan antrean", false, v -> {
            service.clearQueueKeepCurrent();
            toast("Antrean dibersihkan, lagu ini tetap jalan.");
            renderQueue(true);
        }));
        HorizontalScrollView queueActionScroll = new HorizontalScrollView(this);
        queueActionScroll.setHorizontalScrollBarEnabled(false);
        queueActionScroll.addView(queueActions);
        queueBox.addView(queueActionScroll);
        for (int i = 0; i < queue.size(); i++) {
            final int idx = i;
            Track track = queue.get(i);
            boolean isCurrent = i == service.index();
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(20), dp(8), dp(20), dp(8));
            if (isCurrent) row.setBackgroundColor(SURFACE2);
            ImageView cover = coverView(dp(48), 8);
            row.addView(cover, new LinearLayout.LayoutParams(dp(48), dp(48)));
            loadCoverInto(cover, track.coverSized(140));
            LinearLayout texts = new LinearLayout(this);
            texts.setOrientation(LinearLayout.VERTICAL);
            texts.setPadding(dp(12), 0, dp(8), 0);
            TextView title = text(track.title, 15, TEXT, isCurrent);
            title.setSingleLine(true);
            title.setEllipsize(TextUtils.TruncateAt.END);
            TextView sub = text(track.artist + (track.duration.isEmpty() ? "" : " • " + track.duration), 13, MUTED, false);
            sub.setSingleLine(true);
            sub.setEllipsize(TextUtils.TruncateAt.END);
            texts.addView(title);
            texts.addView(sub);
            row.addView(texts, new LinearLayout.LayoutParams(0, -2, 1f));
            if (isCurrent) {
                FxView eq = new FxView(this, FxView.EQ);
                eq.setAccent(ACCENT);
                eq.setPlaying(service.isPlaying() || service.isLoading());
                row.addView(eq, new LinearLayout.LayoutParams(dp(24), dp(20)));
            } else {
                IconView up = new IconView(this, IconView.ARROW_UP);
                up.setColor(MUTED);
                up.setContentDescription("Naikkan di antrean");
                up.setOnClickListener(v -> {
                    if (service != null && service.moveInQueue(idx, -1)) {
                        renderQueue(true);
                    } else {
                        toast("Lagu ini tidak bisa dinaikkan lagi.");
                    }
                });
                row.addView(up, new LinearLayout.LayoutParams(dp(40), dp(44)));
                IconView down = new IconView(this, IconView.ARROW_DOWN);
                down.setColor(MUTED);
                down.setContentDescription("Turunkan di antrean");
                down.setOnClickListener(v -> {
                    if (service != null && service.moveInQueue(idx, 1)) {
                        renderQueue(true);
                    } else {
                        toast("Lagu ini tidak bisa diturunkan lagi.");
                    }
                });
                row.addView(down, new LinearLayout.LayoutParams(dp(40), dp(44)));
                IconView remove = new IconView(this, IconView.CLOSE);
                remove.setColor(MUTED);
                remove.setContentDescription("Hapus dari antrean");
                remove.setOnClickListener(v -> {
                    if (service != null && service.removeFromQueue(idx)) {
                        toast("\"" + track.title + "\" dihapus dari antrean.");
                        renderQueue(true);
                    }
                });
                row.addView(remove, new LinearLayout.LayoutParams(dp(44), dp(44)));
            }
            pressable(row);
            row.setOnClickListener(v -> {
                if (service != null) service.playQueue(new ArrayList<>(service.queue()), idx);
            });
            row.setOnLongClickListener(v -> {
                if (service != null) {
                    showTrackMenu(track, new ArrayList<>(service.queue()), idx);
                }
                return true;
            });
            queueBox.addView(row);
        }
    }

    private void showPlayer() {
        if (playerOverlay.getVisibility() == View.VISIBLE) {
            refreshAll();
            return;
        }
        playerOverlay.setVisibility(View.VISIBLE);
        playerOverlay.setAlpha(0f);
        playerOverlay.setTranslationY(dp(48));
        playerOverlay.animate().alpha(1f).translationY(0f).setDuration(300)
                .setInterpolator(EASE).start();
        refreshAll();
    }

    private void hidePlayer() {
        if (sheetFrame.getVisibility() == View.VISIBLE) closeSheet();
        playerOverlay.animate().alpha(0f).translationY(dp(48))
                .setDuration(240).setInterpolator(EASE)
                .withEndAction(() -> playerOverlay.setVisibility(View.GONE)).start();
    }

    // ================= sinkron player =================

    @Override
    public void onStateChanged() {
        runOnUiThread(this::refreshAll);
    }

    @Override
    public void onError(String message) {
        runOnUiThread(() -> {
            toast(message);
            refreshAll();
        });
    }

    /** Ikon play/pause berganti dengan denyut kecil, bukan lompat kasar. */
    private void setPlayIcon(IconView icon, boolean playing) {
        int want = playing ? IconView.PAUSE : IconView.PLAY;
        if (icon.getType() == want) return;
        icon.animate().scaleX(0.86f).scaleY(0.86f).alpha(0.4f)
                .setDuration(110).setInterpolator(EASE)
                .withEndAction(() -> {
                    icon.setType(want);
                    icon.animate().scaleX(1f).scaleY(1f).alpha(1f)
                            .setDuration(200).setInterpolator(EASE).start();
                }).start();
    }

    private void refreshAll() {
        if (service == null) return;
        Track cur = service.current();
        boolean playing = service.isPlaying();
        boolean loading = service.isLoading();

        if (cur == null) {
            miniWrap.setVisibility(View.GONE);
            miniShownFor = "";
        } else {
            if (keyboardVisible) {
                miniWrap.setVisibility(View.GONE);
            } else if (miniWrap.getVisibility() != View.VISIBLE) {
                miniShownFor = cur.id;
                miniWrap.setVisibility(View.VISIBLE);
                miniWrap.setTranslationY(dp(24));
                miniWrap.setAlpha(0f);
                miniWrap.animate().translationY(0f).alpha(1f).setDuration(260)
                        .setInterpolator(EASE).start();
            }
            if (miniEq != null) miniEq.setPlaying(playing || loading);
            miniTitle.setText(cur.title);
            miniArtist.setText(loading
                    ? (!service.loadStatus().isEmpty() ? service.loadStatus() : "Memuat lagu…")
                    : !service.loadError().isEmpty() ? "Gagal memuat, ketuk buat coba lagi"
                    : cur.artist);
            setPlayIcon(miniPlay, playing);
            loadCoverInto(miniCover, cur.coverSized(140), true);
        }

        if (cur != null) {
            playerTitle.setText(cur.title);
            playerArtist.setText(cur.artist);
            if (loading) {
                playerStatus.setTextColor(MUTED);
                playerStatus.setText(!service.loadStatus().isEmpty()
                        ? service.loadStatus()
                        : "Memuat lagu…");
            } else if (!service.loadError().isEmpty()) {
                playerStatus.setTextColor(DANGER);
                playerStatus.setText(service.loadError());
            } else {
                playerStatus.setText("");
            }
            if (bufferRing != null) {
                bufferRing.setVisibility(loading ? View.VISIBLE : View.GONE);
            }
            if (playerDiag != null) {
                playerDiag.setText(service.diagSummary() + "  ·  ketuk buat salin log");
            }
            // Lirik diambil otomatis begitu lagu berganti, bukan nunggu tab.
            if (!cur.id.equals(lyricsForId)) ensureLyrics(cur, false);
            setPlayIcon(btnPlay, playing);
            if (playing != lastPlayingShown) {
                lastPlayingShown = playing;
                // Cover membesar saat play, mengecil halus saat pause.
                float target = playing ? 1f : 0.94f;
                coverWrap.animate().scaleX(target).scaleY(target)
                        .setDuration(320).setInterpolator(EASE).start();
            }
            btnShuffle.setColor(service.isShuffle() ? ACCENT : MUTED);
            if (shuffleDot != null) {
                shuffleDot.setVisibility(service.isShuffle() ? View.VISIBLE : View.GONE);
            }
            int rep = service.repeatMode();
            btnRepeat.setColor(rep == PlayerService.REPEAT_OFF ? MUTED : ACCENT);
            if (repeatDot != null) {
                repeatDot.setVisibility(rep == PlayerService.REPEAT_OFF
                        ? View.GONE : View.VISIBLE);
            }
            repeatBadge.setVisibility(rep == PlayerService.REPEAT_ONE ? View.VISIBLE : View.GONE);
            boolean fav = store.isFavorite(cur);
            btnFav.setType(fav ? IconView.HEART_FULL : IconView.HEART);
            btnFav.setColor(fav ? ACCENT : TEXT);
            if (!cur.id.equals(coverShownFor)) {
                boolean firstCover = coverShownFor.isEmpty();
                coverShownFor = cur.id;
                int idx = service.index();
                if (!firstCover && lastQueueIndex >= 0 && idx != lastQueueIndex) {
                    coverDir = idx > lastQueueIndex ? 1 : -1;
                }
                lastQueueIndex = idx;
                loadPlayerCover(cur);
                syncSoon();
            }
            if (sheetFrame.getVisibility() == View.VISIBLE && sheetTab.equals("berikutnya")) {
                renderQueue(false);
            }
            for (Map.Entry<String, TextView> e : rowTitles.entrySet()) {
                boolean isCur = e.getKey().equals(cur.id);
                e.getValue().setTypeface(isCur ? Assets.bold(this) : Assets.regular(this));
            }
        }
        refreshProgress();
        if (tab.equals("sampel")) updateSamplesUi();
        if (lyricsFullOverlay != null
                && lyricsFullOverlay.getVisibility() == View.VISIBLE) {
            updateLyricsCard();
        }
        if (playing) startKaraokeTicker();
    }

    private void loadPlayerCover(Track track) {
        coverRetry(track, 0);
    }

    /**
     * Cover player jalur prioritas, ukuran turun berjenjang kalau
     * gagal: 544, 360, 160, lalu URL asli. Di v10 satu kegagalan
     * membuat kotak cover kosong selamanya karena tidak ada retry.
     */
    private void coverRetry(Track track, int attempt) {
        int[] sizes = {544, 360, 160, 0};
        if (attempt >= sizes.length) {
            bigCover.setImageBitmap(placeholderCover());
            bigCover.setAlpha(1f);
            return;
        }
        String url = sizes[attempt] == 0 ? track.cover : track.coverSized(sizes[attempt]);
        bigCover.setTag(track.id);
        Bitmap hit = Api.cachedCover(url);
        if (hit != null) {
            applyPlayerCover(hit);
            return;
        }
        if (bigCover.getDrawable() == null) {
            bigCover.setImageBitmap(placeholderCover());
        }
        Api.loadCoverPriority(url, bmp -> runOnUiThread(() -> {
            if (!track.id.equals(bigCover.getTag())) return;
            if (bmp != null) applyPlayerCover(bmp);
            else coverRetry(track, attempt + 1);
        }));
    }

    private void applyPlayerCover(Bitmap bmp) {
        // Cover lama tinggal di lapisan belakang, cover baru masuk
        // bergeser searah next/prev sambil memudar masuk.
        if (bigCover.getDrawable() != null) {
            coverBack.setImageDrawable(bigCover.getDrawable());
            coverBack.setAlpha(1f);
            coverBack.setTranslationX(0f);
            coverBack.animate().alpha(0f).translationX(-coverDir * dp(28))
                    .setDuration(320).setInterpolator(EASE).start();
        }
        bigCover.setImageBitmap(bmp);
        bigCover.setAlpha(0f);
        bigCover.setTranslationX(coverDir * dp(28));
        bigCover.animate().alpha(1f).translationX(0f)
                .setDuration(320).setInterpolator(EASE).start();
        // Latar blur dari cover yang sama: kecilkan jauh lalu biarkan
        // ImageView meregangkannya, hasilnya blur halus satu hue.
        // Lapisan gelap di atasnya menjaga teks tetap terbaca.
        // Latar lirik layar penuh: warna dominan cover digelapkan,
        // transisi halus, teks putih tetap terbaca.
        int dominant = averageColor(bmp);
        int targetBg = mix(dominant, Color.BLACK, 0.58f);
        if (lyricsFullOverlay != null) {
            android.animation.ValueAnimator colorAnim =
                    android.animation.ValueAnimator.ofArgb(lyricsBgColor, targetBg);
            colorAnim.setDuration(600);
            colorAnim.addUpdateListener(a -> {
                lyricsBgColor = (int) a.getAnimatedValue();
                lyricsFullOverlay.setBackgroundColor(lyricsBgColor);
            });
            colorAnim.start();
        } else {
            lyricsBgColor = targetBg;
        }
        try {
            Bitmap tiny = Bitmap.createScaledBitmap(bmp, 24, 24, true);
            Bitmap blurred = Bitmap.createScaledBitmap(tiny, 240, 240, true);
            if (tiny != bmp) tiny.recycle();
            if (playerBg != null) {
                playerBg.setAlpha(0f);
                playerBg.setImageBitmap(blurred);
                playerBg.animate().alpha(0.5f).setDuration(420)
                        .setInterpolator(EASE).start();
            }
            if (lyricsFullBg != null) {
                lyricsFullBg.setAlpha(0f);
                lyricsFullBg.setImageBitmap(blurred);
                lyricsFullBg.animate().alpha(0.38f).setDuration(600)
                        .setInterpolator(EASE).start();
            }
        } catch (Exception ignored) {
        }
    }

    private int mix(int color, int toward, float amount) {
        return Color.rgb(
                (int) (Color.red(color) + (Color.red(toward) - Color.red(color)) * amount),
                (int) (Color.green(color) + (Color.green(toward) - Color.green(color)) * amount),
                (int) (Color.blue(color) + (Color.blue(toward) - Color.blue(color)) * amount));
    }

    private int averageColor(Bitmap bmp) {
        try {
            Bitmap small = Bitmap.createScaledBitmap(bmp, 12, 12, true);
            long r = 0, g = 0, b = 0;
            int n = 0;
            for (int x = 0; x < 12; x++) {
                for (int y = 0; y < 12; y++) {
                    int p = small.getPixel(x, y);
                    r += Color.red(p);
                    g += Color.green(p);
                    b += Color.blue(p);
                    n++;
                }
            }
            if (small != bmp) small.recycle();
            return Color.rgb((int) (r / n), (int) (g / n), (int) (b / n));
        } catch (Exception e) {
            return 0xFF2A2A2A;
        }
    }

    private void refreshProgress() {
        if (service == null || service.current() == null) return;
        int dur = service.durationMs();
        int pos = service.positionMs();
        int frac = dur > 0 ? (int) ((long) pos * 1000 / dur) : 0;
        miniProgress.setProgress(frac, true);
        if (!seeking) {
            seekBar.setProgress(frac, true);
            timeNow.setText(fmt(pos));
        }
        int buffered = service.bufferedMs();
        seekBar.setSecondaryProgress(dur > 0
                ? (int) ((long) Math.min(buffered, dur) * 1000 / dur) : 0);
        timeTotal.setText(fmt(dur));
        updateLyricsHighlight(false);
    }

    // ================= lirik =================

    private void ensureLyrics(Track track, boolean force) {
        if (track == null) return;
        if (!force && track.id.equals(lyricsForId)
                && (lyricsLoading || lyricsResult != null || lyricsFailed)) {
            return;
        }
        lyricsForId = track.id;
        lyricsResult = null;
        lyricsLoading = true;
        lyricsFailed = false;
        activeLyricIdx = -1;
        renderLyrics();
        Lyrics.fetch(getCacheDir(), track, force, new Lyrics.Callback() {
            @Override
            public void onResult(Lyrics.Result result) {
                runOnUiThread(() -> {
                    if (!track.id.equals(lyricsForId)) return;
                    lyricsLoading = false;
                    lyricsResult = result;
                    activeLyricIdx = -1;
                    renderLyrics();
                    updateLyricsHighlight(true);
                });
            }

            @Override
            public void onError(String message) {
                runOnUiThread(() -> {
                    if (!track.id.equals(lyricsForId)) return;
                    lyricsLoading = false;
                    lyricsFailed = true;
                    lyricsResult = null;
                    lyricsStatus.setText(message);
                    lyricsStatus.setVisibility(View.VISIBLE);
                    lyricsRetry.setVisibility(View.VISIBLE);
                    if (lyricsFullStatus != null) {
                        lyricsFullStatus.setText(message);
                        lyricsFullStatus.setVisibility(View.VISIBLE);
                    }
                });
            }
        });
    }

    private void renderLyrics() {
        renderSheetLyrics();
        renderFullLyrics();
        updateLyricsCard();
    }

    private void renderSheetLyrics() {
        if (lyricsBox == null) return;
        lyricsLinesBox.removeAllViews();
        lyricLineViews.clear();
        activeLyricIdx = -1;
        if (lyricsArt != null) lyricsArt.setVisibility(View.GONE);
        if (lyricsLoading) {
            lyricsStatus.setText("Mengambil lirik…");
            lyricsStatus.setVisibility(View.VISIBLE);
            lyricsRetry.setVisibility(View.GONE);
            return;
        }
        Lyrics.Result r = lyricsResult;
        if (r == null) {
            lyricsStatus.setText("Mengambil lirik…");
            lyricsStatus.setVisibility(View.VISIBLE);
            lyricsRetry.setVisibility(View.GONE);
            return;
        }
        if (r.instrumental) {
            if (lyricsArt != null) lyricsArt.setVisibility(View.VISIBLE);
            lyricsStatus.setText("Lagu ini instrumental, tidak ada liriknya.");
            lyricsStatus.setVisibility(View.VISIBLE);
            lyricsRetry.setVisibility(View.GONE);
            return;
        }
        if (r.hasSynced()) {
            lyricsStatus.setVisibility(View.GONE);
            lyricsRetry.setVisibility(View.GONE);
            // Ruang napas di atas dan bawah supaya baris pertama dan
            // terakhir bisa berhenti di tengah layar saat auto-scroll.
            View topSpace = new View(this);
            lyricsLinesBox.addView(topSpace, new LinearLayout.LayoutParams(-1, dp(120)));
            for (Lyrics.Line line : r.lines) {
                TextView t = text(line.text.isEmpty() ? "…" : line.text,
                        LYRIC_SP, MUTED, false);
                t.setPadding(0, dp(10), 0, dp(10));
                t.setLineSpacing(0, 1.25f);
                final long atMs = line.timeMs;
                t.setOnClickListener(v -> {
                    if (service != null) service.seekTo((int) atMs);
                });
                lyricsLinesBox.addView(t);
                lyricLineViews.add(t);
            }
            View bottomSpace = new View(this);
            lyricsLinesBox.addView(bottomSpace, new LinearLayout.LayoutParams(-1, dp(160)));
            return;
        }
        if (!r.plain.trim().isEmpty()) {
            lyricsStatus.setVisibility(View.GONE);
            lyricsRetry.setVisibility(View.GONE);
            TextView t = text(r.plain.trim(), 18, TEXT, false);
            t.setPadding(0, dp(12), 0, dp(12));
            t.setLineSpacing(0, 1.45f);
            lyricsLinesBox.addView(t);
            return;
        }
        if (lyricsArt != null) lyricsArt.setVisibility(View.VISIBLE);
        lyricsStatus.setText("Lirik belum ketemu buat lagu ini di LRCLib.");
        lyricsStatus.setVisibility(View.VISIBLE);
        lyricsRetry.setVisibility(View.VISIBLE);
    }

    /** Sorot baris aktif di sheet + layar penuh, auto-scroll halus. */
    private void updateLyricsHighlight(boolean forceScroll) {
        if (lyricsResult == null || !lyricsResult.hasSynced()
                || service == null) return;
        boolean fullOpen = lyricsFullOverlay != null
                && lyricsFullOverlay.getVisibility() == View.VISIBLE;
        boolean sheetOpen = sheetFrame != null
                && sheetFrame.getVisibility() == View.VISIBLE
                && sheetTab.equals("lirik");
        if (!fullOpen && !sheetOpen && !forceScroll) {
            // Tetap hitung baris aktif buat bagikan lirik, tanpa render.
            int pos0 = service.positionMs();
            int idx0 = -1;
            for (int i = 0; i < lyricsResult.lines.size(); i++) {
                if (lyricsResult.lines.get(i).timeMs <= pos0) idx0 = i;
                else break;
            }
            activeLyricIdx = idx0;
            return;
        }
        int pos = service.positionMs();
        List<Lyrics.Line> lines = lyricsResult.lines;
        int idx = -1;
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).timeMs <= pos) idx = i;
            else break;
        }
        boolean changed = idx != activeLyricIdx;
        if (!changed && !forceScroll) return;
        int previous = activeLyricIdx;
        activeLyricIdx = idx;
        // Baris sebelumnya kembali ke teks polos tanpa span karaoke.
        if (previous >= 0 && previous < lines.size()) {
            String plain = lines.get(previous).text.isEmpty()
                    ? "…" : lines.get(previous).text;
            if (previous < lyricLineViews.size()) {
                lyricLineViews.get(previous).setText(plain);
            }
            if (previous < fullLyricLineViews.size()) {
                fullLyricLineViews.get(previous).setText(plain);
            }
        }
        for (int i = 0; i < lyricLineViews.size(); i++) {
            TextView t = lyricLineViews.get(i);
            int dist = Math.abs(i - idx);
            float alpha = idx < 0 ? 0.85f
                    : Math.max(0.24f, 1f - dist * 0.24f);
            t.animate().alpha(alpha).setDuration(300)
                    .setInterpolator(EASE).start();
            t.setTextColor(i == idx ? TEXT : MUTED);
            t.setTypeface(i == idx ? Assets.bold(this) : Assets.regular(this));
            t.setTextSize(i == idx ? LYRIC_ACTIVE_SP : LYRIC_SP);
        }
        for (int i = 0; i < fullLyricLineViews.size(); i++) {
            TextView t = fullLyricLineViews.get(i);
            int dist = Math.abs(i - idx);
            float alpha;
            if (idx < 0) alpha = 0.55f;
            else if (dist == 0) alpha = 1f;
            else if (dist == 1) alpha = 0.55f;
            else if (dist == 2) alpha = 0.38f;
            else if (dist == 3) alpha = 0.26f;
            else alpha = 0.16f;
            t.animate().alpha(alpha).setDuration(350)
                    .setInterpolator(EASE).start();
            t.setTextSize(i == idx ? 34 : 30);
        }
        updateKaraokeSpans();
        if (idx < 0) return;
        boolean sheetUserScrolling =
                System.currentTimeMillis() - lastLyricsManualScroll < 4000;
        if (sheetOpen && idx < lyricLineViews.size()
                && (forceScroll || !sheetUserScrolling)) {
            TextView active = lyricLineViews.get(idx);
            active.post(() -> {
                int target = lyricsBox.getTop() + lyricsLinesBox.getTop()
                        + active.getTop() + active.getHeight() / 2
                        - sheetScroll.getHeight() / 2;
                sheetScroll.smoothScrollTo(0, Math.max(0, target));
            });
        }
        boolean fullUserScrolling =
                System.currentTimeMillis() - lastFullLyricsManualScroll < 4000;
        if (fullOpen && idx < fullLyricLineViews.size()
                && (forceScroll || !fullUserScrolling)) {
            TextView active = fullLyricLineViews.get(idx);
            active.post(() -> {
                int target = lyricsFullLines.getTop() + active.getTop()
                        + active.getHeight() / 2
                        - lyricsFullScroll.getHeight() / 2;
                lyricsFullScroll.smoothScrollTo(0, Math.max(0, target));
            });
        }
    }

    // ================= lirik layar penuh karaoke =================

    private FrameLayout buildLyricsFullOverlay() {
        FrameLayout overlay = new FrameLayout(this);
        overlay.setBackgroundColor(lyricsBgColor);
        lyricsFullBg = new ImageView(this);
        lyricsFullBg.setScaleType(ImageView.ScaleType.CENTER_CROP);
        lyricsFullBg.setAlpha(0.38f);
        overlay.addView(lyricsFullBg, new FrameLayout.LayoutParams(-1, -1));
        lyricsFullTint = new View(this);
        lyricsFullTint.setBackgroundColor(0x66000000);
        overlay.addView(lyricsFullTint, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        overlay.addView(col, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(dp(8), dp(14), dp(12), dp(4));
        IconView down = new IconView(this, IconView.CHEVRON_DOWN);
        down.setColor(TEXT);
        down.setContentDescription("Tutup lirik layar penuh");
        down.setOnClickListener(v -> closeLyricsFull());
        pressable(down);
        head.addView(down, new LinearLayout.LayoutParams(dp(48), dp(48)));
        TextView headTitle = text("Lirik", 16, TEXT, true);
        headTitle.setGravity(Gravity.CENTER);
        head.addView(headTitle, new LinearLayout.LayoutParams(0, -2, 1f));
        IconView share = new IconView(this, IconView.SHARE);
        share.setColor(TEXT);
        share.setContentDescription("Bagikan lirik");
        share.setOnClickListener(v -> shareLyrics());
        pressable(share);
        head.addView(share, new LinearLayout.LayoutParams(dp(48), dp(48)));
        col.addView(head);

        lyricsFullScroll = new ScrollView(this);
        lyricsFullScroll.setVerticalScrollBarEnabled(false);
        lyricsFullScroll.setOnTouchListener((v, e) -> {
            lastFullLyricsManualScroll = System.currentTimeMillis();
            return false;
        });
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(28), 0, dp(28), 0);
        lyricsFullStatus = text("Mengambil lirik…", 24, TEXT, true);
        lyricsFullStatus.setAlpha(0.75f);
        lyricsFullStatus.setPadding(0, dp(48), 0, dp(16));
        body.addView(lyricsFullStatus);
        lyricsFullLines = new LinearLayout(this);
        lyricsFullLines.setOrientation(LinearLayout.VERTICAL);
        body.addView(lyricsFullLines);
        TextView credit = text("Lirik dari LRCLib • karaoke kata diinterpolasi "
                + "dari timestamp baris", 11, 0xFFCCCCCC, false);
        credit.setAlpha(0.6f);
        credit.setPadding(0, dp(24), 0, dp(24));
        body.addView(credit);
        lyricsFullScroll.addView(body);
        col.addView(lyricsFullScroll, new LinearLayout.LayoutParams(-1, 0, 1f));

        // Kartu kontrol bawah seperti video contoh.
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(rounded(0xE61A1A1A, 24));
        card.setPadding(dp(18), dp(16), dp(18), dp(14));
        LinearLayout.LayoutParams cardLp =
                new LinearLayout.LayoutParams(-1, -2);
        cardLp.setMargins(dp(14), dp(8), dp(14), dp(18));
        LinearLayout songRow = new LinearLayout(this);
        songRow.setOrientation(LinearLayout.HORIZONTAL);
        songRow.setGravity(Gravity.CENTER_VERTICAL);
        lyricsCardCover = coverView(dp(56), 10);
        songRow.addView(lyricsCardCover,
                new LinearLayout.LayoutParams(dp(56), dp(56)));
        LinearLayout songTexts = new LinearLayout(this);
        songTexts.setOrientation(LinearLayout.VERTICAL);
        songTexts.setPadding(dp(14), 0, dp(8), 0);
        lyricsCardTitle = text("", 17, TEXT, true);
        lyricsCardTitle.setSingleLine(true);
        lyricsCardTitle.setEllipsize(TextUtils.TruncateAt.END);
        songTexts.addView(lyricsCardTitle);
        lyricsCardArtist = text("", 14, MUTED, false);
        lyricsCardArtist.setSingleLine(true);
        lyricsCardArtist.setEllipsize(TextUtils.TruncateAt.END);
        songTexts.addView(lyricsCardArtist);
        songRow.addView(songTexts, new LinearLayout.LayoutParams(0, -2, 1f));
        card.addView(songRow);

        lyricsCardSeek = new SeekBar(this);
        lyricsCardSeek.setMax(1000);
        lyricsCardSeek.getProgressDrawable().setTint(TEXT);
        lyricsCardSeek.getThumb().setTint(TEXT);
        LinearLayout.LayoutParams seekLp =
                new LinearLayout.LayoutParams(-1, -2);
        seekLp.topMargin = dp(10);
        card.addView(lyricsCardSeek, seekLp);
        lyricsCardSeek.setOnSeekBarChangeListener(
                new SeekBar.OnSeekBarChangeListener() {
                    @Override
                    public void onProgressChanged(SeekBar sb, int progress,
                                                  boolean fromUser) {
                        if (fromUser && service != null) {
                            int dur = service.durationMs();
                            int pos = dur > 0
                                    ? (int) ((long) dur * progress / 1000) : 0;
                            lyricsCardNow.setText(fmt(pos));
                            lyricsCardLeft.setText("-" + fmt(Math.max(0, dur - pos)));
                        }
                    }

                    @Override
                    public void onStartTrackingTouch(SeekBar sb) {
                        lyricsSeeking = true;
                    }

                    @Override
                    public void onStopTrackingTouch(SeekBar sb) {
                        lyricsSeeking = false;
                        if (service != null) {
                            int dur = service.durationMs();
                            if (dur > 0) {
                                service.seekTo((int) ((long) dur
                                        * sb.getProgress() / 1000));
                            }
                        }
                        startKaraokeTicker();
                    }
                });
        LinearLayout times = new LinearLayout(this);
        times.setOrientation(LinearLayout.HORIZONTAL);
        lyricsCardNow = text("0:00", 12, MUTED, false);
        lyricsCardLeft = text("-0:00", 12, MUTED, false);
        lyricsCardLeft.setGravity(Gravity.END);
        times.addView(lyricsCardNow, new LinearLayout.LayoutParams(0, -2, 1f));
        times.addView(lyricsCardLeft, new LinearLayout.LayoutParams(0, -2, 1f));
        card.addView(times);

        LinearLayout controls = new LinearLayout(this);
        controls.setOrientation(LinearLayout.HORIZONTAL);
        controls.setGravity(Gravity.CENTER);
        IconView prev = new IconView(this, IconView.PREV);
        prev.setColor(TEXT);
        prev.setContentDescription("Lagu sebelumnya");
        prev.setOnClickListener(v -> {
            if (service != null) service.prev();
        });
        pressable(prev);
        controls.addView(prev, new LinearLayout.LayoutParams(dp(56), dp(56)));
        lyricsCardPlay = new IconView(this, IconView.PLAY);
        lyricsCardPlay.setColor(Color.BLACK);
        lyricsCardPlay.setBackground(circle(TEXT));
        lyricsCardPlay.setContentDescription("Putar atau jeda");
        lyricsCardPlay.setOnClickListener(v -> {
            if (service != null) {
                service.toggle();
                startKaraokeTicker();
            }
        });
        pressable(lyricsCardPlay);
        LinearLayout.LayoutParams playLp =
                new LinearLayout.LayoutParams(dp(64), dp(64));
        playLp.leftMargin = dp(22);
        playLp.rightMargin = dp(22);
        controls.addView(lyricsCardPlay, playLp);
        IconView next = new IconView(this, IconView.NEXT);
        next.setColor(TEXT);
        next.setContentDescription("Lagu berikutnya");
        next.setOnClickListener(v -> {
            if (service != null) service.next(true);
        });
        pressable(next);
        controls.addView(next, new LinearLayout.LayoutParams(dp(56), dp(56)));
        card.addView(controls);
        col.addView(card, cardLp);
        return overlay;
    }

    private void openLyricsFull() {
        if (service == null || service.current() == null) {
            toast("Putar satu lagu dulu.");
            return;
        }
        ensureLyrics(service.current(), false);
        renderLyrics();
        updateLyricsCard();
        lyricsFullOverlay.setVisibility(View.VISIBLE);
        lyricsFullOverlay.setAlpha(0f);
        lyricsFullOverlay.setTranslationY(dp(40));
        lyricsFullOverlay.animate().alpha(1f).translationY(0f)
                .setDuration(300).setInterpolator(EASE).start();
        updateLyricsHighlight(true);
        updateKaraokeSpans();
        startKaraokeTicker();
    }

    private void closeLyricsFull() {
        karaokeHandler.removeCallbacks(karaokeTick);
        if (lyricsFullOverlay == null) return;
        lyricsFullOverlay.animate().alpha(0f).translationY(dp(40))
                .setDuration(220).setInterpolator(EASE)
                .withEndAction(() ->
                        lyricsFullOverlay.setVisibility(View.GONE)).start();
        // Sheet lirik yang mungkin terbuka di bawah tetap jalan.
        startKaraokeTicker();
    }

    private void startKaraokeTicker() {
        karaokeHandler.removeCallbacks(karaokeTick);
        boolean fullOpen = lyricsFullOverlay != null
                && lyricsFullOverlay.getVisibility() == View.VISIBLE;
        boolean sheetOpen = sheetFrame != null
                && sheetFrame.getVisibility() == View.VISIBLE
                && sheetTab.equals("lirik");
        if ((fullOpen || sheetOpen) && service != null && service.isPlaying()) {
            karaokeHandler.post(karaokeTick);
        }
    }

    private void updateLyricsCard() {
        if (lyricsCardTitle == null || service == null
                || service.current() == null) return;
        Track track = service.current();
        lyricsCardTitle.setText(track.title);
        lyricsCardArtist.setText(track.artist);
        loadCoverInto(lyricsCardCover, track.coverSized(200), true);
        setPlayIcon(lyricsCardPlay, service.isPlaying());
        updateLyricsCardProgress();
    }

    private void updateLyricsCardProgress() {
        if (lyricsCardSeek == null || service == null
                || service.current() == null) return;
        int dur = service.durationMs();
        int pos = service.positionMs();
        if (!lyricsSeeking) {
            lyricsCardSeek.setProgress(
                    dur > 0 ? (int) ((long) pos * 1000 / dur) : 0, true);
            lyricsCardNow.setText(fmt(pos));
            lyricsCardLeft.setText("-" + fmt(Math.max(0, dur - pos)));
        }
        setPlayIcon(lyricsCardPlay, service.isPlaying());
    }

    /** Isi lirik layar penuh: besar, redup bergradasi, ketuk baris seek. */
    private void renderFullLyrics() {
        if (lyricsFullLines == null) return;
        lyricsFullLines.removeAllViews();
        fullLyricLineViews.clear();
        Lyrics.Result r = lyricsResult;
        if (lyricsLoading || r == null) {
            lyricsFullStatus.setText("Mengambil lirik…");
            lyricsFullStatus.setVisibility(View.VISIBLE);
            return;
        }
        if (r.instrumental) {
            lyricsFullStatus.setText("Lagu ini instrumental,\ntidak ada liriknya.");
            lyricsFullStatus.setVisibility(View.VISIBLE);
            return;
        }
        if (r.hasSynced()) {
            lyricsFullStatus.setVisibility(View.GONE);
            View topSpace = new View(this);
            lyricsFullLines.addView(topSpace,
                    new LinearLayout.LayoutParams(-1, dp(220)));
            for (Lyrics.Line line : r.lines) {
                TextView t = text(line.text.isEmpty() ? "…" : line.text,
                        30, TEXT, true);
                t.setTypeface(Assets.extrabold(this));
                t.setPadding(0, dp(13), 0, dp(13));
                t.setLineSpacing(0, 1.12f);
                t.setAlpha(0.35f);
                final long atMs = line.timeMs;
                t.setOnClickListener(v -> {
                    if (service != null) {
                        service.seekTo((int) atMs);
                        lastFullLyricsManualScroll = 0;
                        startKaraokeTicker();
                    }
                });
                lyricsFullLines.addView(t);
                fullLyricLineViews.add(t);
            }
            View bottomSpace = new View(this);
            lyricsFullLines.addView(bottomSpace,
                    new LinearLayout.LayoutParams(-1, dp(260)));
            return;
        }
        if (!r.plain.trim().isEmpty()) {
            // Lirik tidak sinkron: besar redup, tanpa karaoke palsu.
            lyricsFullStatus.setVisibility(View.GONE);
            TextView t = text(r.plain.trim(), 27, TEXT, true);
            t.setTypeface(Assets.extrabold(this));
            t.setAlpha(0.72f);
            t.setPadding(0, dp(24), 0, dp(24));
            t.setLineSpacing(0, 1.3f);
            lyricsFullLines.addView(t);
            return;
        }
        lyricsFullStatus.setText("Lirik belum ketemu\nbuat lagu ini di LRCLib.");
        lyricsFullStatus.setVisibility(View.VISIBLE);
    }

    /**
     * Karaoke kata-per-kata di baris aktif. LRCLib hanya memberi
     * timestamp per baris, jadi kata diinterpolasi proporsional
     * panjang kata di dalam durasi baris.
     */
    private void updateKaraokeSpans() {
        if (lyricsResult == null || !lyricsResult.hasSynced()
                || service == null || activeLyricIdx < 0
                || activeLyricIdx >= lyricsResult.lines.size()) return;
        Lyrics.Line line = lyricsResult.lines.get(activeLyricIdx);
        long start = line.timeMs;
        long end;
        if (activeLyricIdx + 1 < lyricsResult.lines.size()) {
            end = lyricsResult.lines.get(activeLyricIdx + 1).timeMs;
        } else {
            int dur = service.durationMs();
            end = dur > start ? dur : start + 4000;
        }
        if (end <= start) end = start + 1000;
        double fraction = (service.positionMs() - start)
                / (double) (end - start);
        fraction = Math.max(0, Math.min(1, fraction));
        SpannableStringBuilder span = karaokeSpan(line.text, fraction);
        if (activeLyricIdx < lyricLineViews.size()) {
            lyricLineViews.get(activeLyricIdx).setText(span);
        }
        if (activeLyricIdx < fullLyricLineViews.size()) {
            fullLyricLineViews.get(activeLyricIdx).setText(span);
        }
    }

    private SpannableStringBuilder karaokeSpan(String text, double fraction) {
        String shown = text == null || text.isEmpty() ? "…" : text;
        SpannableStringBuilder span = new SpannableStringBuilder(shown);
        int total = Math.max(1, shown.length());
        double sungChars = fraction * total;
        int pos = 0;
        for (String word : shown.split("(?<=\\s)|(?=\\s)")) {
            if (word.isEmpty()) continue;
            int wordStart = pos;
            int wordEnd = pos + word.length();
            int alpha;
            if (sungChars >= wordEnd) {
                alpha = 255;
            } else if (sungChars <= wordStart) {
                alpha = 92;
            } else {
                double within = (sungChars - wordStart)
                        / Math.max(1, word.length());
                alpha = (int) (92 + within * (255 - 92));
            }
            span.setSpan(new ForegroundColorSpan(
                            Color.argb(alpha, 255, 255, 255)),
                    wordStart, wordEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            pos = wordEnd;
        }
        return span;
    }


    private void loadCoverInto(ImageView view, String url) {
        loadCoverInto(view, url, false);
    }

    private void loadCoverInto(ImageView view, String url, boolean priority) {
        // Mode hemat data: cover daftar/rak diminta kecil. Cover
        // player (priority) tetap besar biar tidak pecah.
        if (!priority && url != null && store != null && store.dataSaver()) {
            url = url.replaceAll("=w\\d+-h\\d+", "=w160-h160");
        }
        final String coverUrl = url;
        // URL yang sama sudah diminta atau sudah tampil di view ini:
        // jangan unduh ulang, jangan kosongkan gambar yang ada.
        Object coverTagShown = view.getTag();
        if (url != null && coverUrl != null && coverUrl.equals(coverTagShown)) return;
        view.setTag(coverUrl);
        Bitmap hit = Api.cachedCover(coverUrl);
        if (hit != null) {
            view.setImageBitmap(hit);
            return;
        }
        if (view.getDrawable() == null) view.setImageBitmap(placeholderCover());
        Api.CoverCallback cb = bmp -> runOnUiThread(() -> {
            if (coverUrl == null || !coverUrl.equals(view.getTag())) return;
            if (bmp != null) {
                view.setAlpha(0.4f);
                view.setImageBitmap(bmp);
                view.animate().alpha(1f).setDuration(200).setInterpolator(EASE).start();
            } else {
                // Gagal: placeholder tetap tampil, tag dilepas supaya
                // refresh berikutnya boleh mencoba lagi.
                view.setTag("");
                view.setImageBitmap(placeholderCover());
            }
        });
        if (priority) Api.loadCoverPriority(coverUrl, cb);
        else Api.loadCover(coverUrl, cb);
    }

    /** Umpan balik tekan kecil, satu easing buat semua gerak antarmuka. */
    private void pressable(View v) {
        v.setOnTouchListener((view, e) -> {
            if (e.getAction() == MotionEvent.ACTION_DOWN) {
                view.animate().scaleX(0.98f).scaleY(0.98f).setDuration(100)
                        .setInterpolator(EASE).start();
            } else if (e.getAction() == MotionEvent.ACTION_UP
                    || e.getAction() == MotionEvent.ACTION_CANCEL) {
                view.animate().scaleX(1f).scaleY(1f).setDuration(160)
                        .setInterpolator(EASE).start();
            }
            return false;
        });
    }

    // ================= akun di Pustaka =================

    private View buildAccountCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackground(roundedStroke(SURFACE, 16));
        card.setPadding(dp(16), dp(16), dp(16), dp(16));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(dp(16), dp(12), dp(16), dp(4));
        card.setLayoutParams(lp);
        card.setTag("accountCard");
        paintAccountCard(card);
        card.setOnClickListener(v -> openAuth());
        pressable(card);
        return card;
    }

    private void paintAccountCard(LinearLayout card) {
        card.removeAllViews();
        boolean in = auth != null && auth.loggedIn();
        String initial = in && !auth.name().isEmpty()
                ? auth.name().substring(0, 1).toUpperCase(Locale.US) : "R";
        TextView av = text(initial, 18, TEXT, true);
        av.setGravity(Gravity.CENTER);
        av.setBackground(circle(SURFACE2));
        card.addView(av, new LinearLayout.LayoutParams(dp(48), dp(48)));
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setPadding(dp(12), 0, dp(8), 0);
        texts.addView(text(in ? auth.name() : "Masuk / Daftar", 16, TEXT, true));
        texts.addView(text(in ? auth.email() + " • " + auth.provider()
                : "Email atau Google, favorit ikut tersinkron", 13, MUTED, false));
        card.addView(texts, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView go = text(in ? "Profil" : "Masuk", 13, TEXT, true);
        go.setPadding(dp(16), dp(8), dp(16), dp(8));
        go.setBackground(rounded(SURFACE2, 8));
        card.addView(go);
        if (avatarView != null) {
            avatarView.setText(initial);
            avatarView.setBackground(circle(SURFACE2));
        }
    }

    private void refreshAccountCard() {
        if (libraryView instanceof ViewGroup) {
            View card = libraryView.findViewWithTag("accountCard");
            if (card instanceof LinearLayout) paintAccountCard((LinearLayout) card);
        }
    }

    // ================= splash =================

    private void showSplash() {
        ViewGroup root = (ViewGroup) findViewById(android.R.id.content);
        FrameLayout splash = new FrameLayout(this);
        splash.setBackgroundColor(BG);
        LinearLayout center = new LinearLayout(this);
        center.setOrientation(LinearLayout.VERTICAL);
        center.setGravity(Gravity.CENTER);
        IconView logo = new IconView(this, IconView.LOGO);
        logo.setColor(TEXT);
        logo.setClickable(false);
        logo.setContentDescription("Logo Rido Music");
        LinearLayout.LayoutParams logoLp = new LinearLayout.LayoutParams(dp(96), dp(96));
        logoLp.gravity = Gravity.CENTER_HORIZONTAL;
        center.addView(logo, logoLp);
        TextView name = text("Rido Music", 28, TEXT, true);
        name.setGravity(Gravity.CENTER);
        name.setPadding(0, dp(16), 0, 0);
        center.addView(name);
        TextView tag = text("Protect by Rido", 13, MUTED, false);
        tag.setGravity(Gravity.CENTER);
        tag.setPadding(0, dp(4), 0, 0);
        center.addView(tag);
        splash.addView(center, new FrameLayout.LayoutParams(-1, -1));
        root.addView(splash, new ViewGroup.LayoutParams(-1, -1));

        center.setAlpha(0f);
        center.setScaleX(0.94f);
        center.setScaleY(0.94f);
        center.animate().alpha(1f).scaleX(1f).scaleY(1f)
                .setDuration(420).setInterpolator(EASE).start();
        Runnable dismiss = () -> {
            if (splash.getParent() == null) return;
            splash.animate().alpha(0f).setDuration(240)
                    .setInterpolator(EASE)
                    .withEndAction(() -> root.removeView(splash)).start();
        };
        splash.setOnClickListener(v -> dismiss.run());
        splash.postDelayed(dismiss, 1100);
    }

    // ================= akun: login / daftar / Google =================

    private void syncSoon() {
        if (auth == null || !auth.loggedIn()) return;
        long now = System.currentTimeMillis();
        if (now - lastSyncAt < 4000) return;
        lastSyncAt = now;
        auth.sync(store.favorites(), store.history(), new Auth.Callback() {
            @Override
            public void onOk(String name, String email, String provider,
                             List<Track> favorites, List<Track> history) {
                runOnUiThread(() -> {
                    store.replaceMerged(favorites, history);
                    renderHistoryShelf();
                    if (tab.equals("pustaka")) renderLibrary();
                });
            }

            @Override
            public void onError(String message) {
                // Sinkron gagal diam-diam, data lokal tetap aman.
            }
        });
    }

    private void afterLogin(String name, List<Track> favorites, List<Track> history) {
        // Gabungkan data lokal yang sudah ada ke akun, jangan dihapus.
        auth.sync(store.favorites(), store.history(), new Auth.Callback() {
            @Override
            public void onOk(String n, String e, String p,
                             List<Track> fav, List<Track> hist) {
                runOnUiThread(() -> {
                    store.replaceMerged(fav, hist);
                    refreshAccountCard();
                    renderHistoryShelf();
                    renderLibrary();
                    refreshAll();
                    toast("Halo " + name + ", favorit lu sudah tersinkron.");
                    renderAuthBody();
                });
            }

            @Override
            public void onError(String message) {
                runOnUiThread(() -> {
                    store.replaceMerged(favorites, history);
                    refreshAccountCard();
                    toast("Masuk sebagai " + name + ". Sinkron menyusul saat jaringan bagus.");
                    renderAuthBody();
                });
            }
        });
    }

    private void openAuth() {
        if (authOverlay == null) authOverlay = buildAuthOverlay();
        ViewGroup root = (ViewGroup) findViewById(android.R.id.content);
        if (authOverlay.getParent() == null) {
            root.addView(authOverlay, new ViewGroup.LayoutParams(-1, -1));
        }
        renderAuthBody();
        authOverlay.setVisibility(View.VISIBLE);
        authOverlay.setAlpha(0f);
        authOverlay.setTranslationY(dp(24));
        authOverlay.animate().alpha(1f).translationY(0f).setDuration(260)
                .setInterpolator(EASE).start();
    }

    private void closeAuth() {
        if (authOverlay == null) return;
        authOverlay.animate().alpha(0f).translationY(dp(24)).setDuration(220)
                .setInterpolator(EASE)
                .withEndAction(() -> authOverlay.setVisibility(View.GONE)).start();
    }

    private FrameLayout buildAuthOverlay() {
        FrameLayout overlay = new FrameLayout(this);
        overlay.setBackgroundColor(BG);
        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        authBody = new LinearLayout(this);
        authBody.setOrientation(LinearLayout.VERTICAL);
        authBody.setPadding(dp(24), dp(16), dp(24), dp(36));
        scroll.addView(authBody);
        overlay.addView(scroll, new FrameLayout.LayoutParams(-1, -1));
        return overlay;
    }

    private EditText authField(String hint, boolean password) {
        EditText field = new EditText(this);
        field.setHint(hint);
        field.setHintTextColor(MUTED);
        field.setTextColor(TEXT);
        field.setTypeface(Assets.regular(this));
        field.setTextSize(16);
        field.setSingleLine(true);
        field.setBackground(rounded(SURFACE, 12));
        field.setPadding(dp(16), dp(16), dp(16), dp(16));
        if (password) {
            field.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                    | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        } else if (hint.toLowerCase(Locale.US).contains("email")) {
            field.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                    | android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(12);
        field.setLayoutParams(lp);
        return field;
    }

    private TextView authButton(String label, boolean primary) {
        TextView btn = text(label, 16, primary ? Color.BLACK : TEXT, true);
        btn.setGravity(Gravity.CENTER);
        btn.setPadding(dp(16), dp(16), dp(16), dp(16));
        btn.setBackground(rounded(primary ? TEXT : SURFACE2, 12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(12);
        btn.setLayoutParams(lp);
        pressable(btn);
        return btn;
    }

    private void renderAuthBody() {
        if (authBody == null) return;
        authBody.removeAllViews();
        LinearLayout topRow = new LinearLayout(this);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);
        IconView down = new IconView(this, IconView.CHEVRON_DOWN);
        down.setColor(TEXT);
        down.setContentDescription("Tutup akun");
        down.setOnClickListener(v -> closeAuth());
        pressable(down);
        topRow.addView(down, new LinearLayout.LayoutParams(dp(44), dp(44)));
        TextView label = text("Akun Rido Music", 15, TEXT, true);
        label.setGravity(Gravity.CENTER);
        topRow.addView(label, new LinearLayout.LayoutParams(0, -2, 1f));
        topRow.addView(new View(this), new LinearLayout.LayoutParams(dp(44), dp(44)));
        authBody.addView(topRow);

        FrameLayout banner = new FrameLayout(this);
        banner.addView(artworkView("account_banner.jpg", 20),
                new FrameLayout.LayoutParams(-1, -1));
        IconView logo = new IconView(this, IconView.LOGO);
        logo.setColor(TEXT);
        logo.setClickable(false);
        logo.setContentDescription("Logo Rido Music");
        FrameLayout.LayoutParams logoLp = new FrameLayout.LayoutParams(dp(72), dp(72));
        logoLp.gravity = Gravity.CENTER;
        banner.addView(logo, logoLp);
        LinearLayout.LayoutParams bannerLp = new LinearLayout.LayoutParams(-1, dp(168));
        bannerLp.topMargin = dp(16);
        authBody.addView(banner, bannerLp);
        animateIn(banner, 0);

        if (auth.loggedIn()) {
            TextView hi = text(auth.name(), 24, TEXT, true);
            hi.setGravity(Gravity.CENTER);
            hi.setPadding(0, dp(16), 0, 0);
            authBody.addView(hi);
            TextView em = text(auth.email() + " • masuk lewat " + auth.provider(), 14, MUTED, false);
            em.setGravity(Gravity.CENTER);
            em.setPadding(0, dp(4), 0, dp(8));
            authBody.addView(em);
            TextView syncBtn = authButton("Sinkronkan favorit & riwayat sekarang", true);
            syncBtn.setOnClickListener(v -> {
                syncBtn.setText("Menyinkronkan…");
                auth.sync(store.favorites(), store.history(), new Auth.Callback() {
                    @Override
                    public void onOk(String n, String e, String p,
                                     List<Track> fav, List<Track> hist) {
                        runOnUiThread(() -> {
                            store.replaceMerged(fav, hist);
                            renderHistoryShelf();
                            renderLibrary();
                            toast("Tersinkron: " + fav.size() + " favorit, "
                                    + hist.size() + " riwayat.");
                            renderAuthBody();
                        });
                    }

                    @Override
                    public void onError(String message) {
                        runOnUiThread(() -> {
                            toast(message);
                            renderAuthBody();
                        });
                    }
                });
            });
            authBody.addView(syncBtn);
            TextView outBtn = authButton("Keluar", false);
            outBtn.setOnClickListener(v -> {
                auth.logout(() -> runOnUiThread(() -> {
                    refreshAccountCard();
                    toast("Sudah keluar. Musik tetap bisa diputar sebagai tamu.");
                    renderAuthBody();
                }));
            });
            authBody.addView(outBtn);
            addSettingsButtons();
            addGoogleSettings();
            return;
        }

        TextView title = text(authRegisterMode ? "Buat akun" : "Masuk", 24, TEXT, true);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, dp(16), 0, 0);
        authBody.addView(title);
        TextView sub = text("Favorit dan riwayat tersinkron ke akun lu. "
                + "Tanpa masuk pun musik tetap jalan.", 13, MUTED, false);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(dp(12), dp(8), dp(12), dp(8));
        authBody.addView(sub);

        EditText nameField = authField("Nama", false);
        EditText emailField = authField("Email", false);
        EditText passField = authField("Password (minimal 8 karakter)", true);
        if (authRegisterMode) authBody.addView(nameField);
        authBody.addView(emailField);
        authBody.addView(passField);

        TextView status = text("", 13, DANGER, false);
        status.setGravity(Gravity.CENTER);
        status.setPadding(0, dp(12), 0, 0);
        authBody.addView(status);

        TextView mainBtn = authButton(authRegisterMode ? "Daftar" : "Masuk", true);
        mainBtn.setOnClickListener(v -> {
            String email = emailField.getText().toString().trim();
            String pass = passField.getText().toString();
            String name = nameField.getText().toString().trim();
            if (authRegisterMode && name.length() < 2) {
                status.setText("Nama minimal 2 huruf.");
                return;
            }
            if (!email.contains("@") || !email.contains(".")) {
                status.setText("Format email tidak valid.");
                return;
            }
            if (pass.length() < 8) {
                status.setText("Password minimal 8 karakter.");
                return;
            }
            mainBtn.setText("Sebentar…");
            status.setText("");
            Auth.Callback cb = new Auth.Callback() {
                @Override
                public void onOk(String n, String e, String p,
                                 List<Track> fav, List<Track> hist) {
                    runOnUiThread(() -> afterLogin(n, fav, hist));
                }

                @Override
                public void onError(String message) {
                    runOnUiThread(() -> {
                        status.setText(message);
                        mainBtn.setText(authRegisterMode ? "Daftar" : "Masuk");
                    });
                }
            };
            if (authRegisterMode) auth.register(name, email, pass, cb);
            else auth.login(email, pass, cb);
        });
        authBody.addView(mainBtn);

        TextView googleBtn = authButton("Login dengan Google", false);
        googleBtn.setOnClickListener(v -> startGoogleLogin(status));
        authBody.addView(googleBtn);

        TextView toggle = text(authRegisterMode
                ? "Sudah punya akun? Masuk" : "Belum punya akun? Daftar", 14, TEXT, true);
        toggle.setGravity(Gravity.CENTER);
        toggle.setPadding(0, dp(20), 0, dp(4));
        toggle.setOnClickListener(v -> {
            authRegisterMode = !authRegisterMode;
            renderAuthBody();
        });
        pressable(toggle);
        authBody.addView(toggle);

        addSettingsButtons();
        addGoogleSettings();
    }

    private void addSettingsButtons() {
        TextView statsBtn = authButton("Statistik dengar", false);
        statsBtn.setOnClickListener(v -> {
            closeAuth();
            openStats();
        });
        authBody.addView(statsBtn);
        TextView settingsBtn = authButton("Pengaturan", false);
        settingsBtn.setOnClickListener(v -> {
            closeAuth();
            openSettings();
        });
        authBody.addView(settingsBtn);
    }

    private void renderAuthBodyKeep(String email, String name) {
        renderAuthBody();
    }

    private void addGoogleSettings() {
        TextView head = text("Pengaturan Login Google", 16, TEXT, true);
        head.setPadding(0, dp(28), 0, dp(4));
        authBody.addView(head);
        TextView info = text("Login Google butuh OAuth Client ID milik lu sendiri "
                + "(sekali buat di Google Cloud Console, gratis). Tempel Web Client ID-nya "
                + "di sini, sesudah itu tombol Login Google langsung jalan tanpa update aplikasi.\n\n"
                + "Langkahnya:\n"
                + "1. Buka console.cloud.google.com, buat project.\n"
                + "2. APIs & Services > OAuth consent screen: External, isi nama Rido Music.\n"
                + "3. Credentials > Create credentials > OAuth client ID > Android: "
                + "package com.rido.music, SHA-1 A8:89:91:91:0B:C0:88:A8:A0:9B:0E:5D:8E:0C:B0:32:C9:DB:3C:3A\n"
                + "4. Create credentials > OAuth client ID > Web application: tambah "
                + "Authorized redirect URI https://auth.ridodomain.web.id/oauth/callback\n"
                + "5. Salin Client ID yang Web (berakhiran .apps.googleusercontent.com), "
                + "tempel di kolom bawah, ketuk Simpan.", 12, MUTED, false);
        info.setLineSpacing(0, 1.25f);
        authBody.addView(info);
        EditText clientField = authField("Web Client ID Google", false);
        clientField.setText(auth.clientId());
        clientField.setSelection(clientField.getText().length());
        authBody.addView(clientField);
        TextView saveBtn = authButton("Simpan Client ID", false);
        saveBtn.setOnClickListener(v -> {
            auth.setClientId(clientField.getText().toString());
            toast(auth.clientId().isEmpty()
                    ? "Client ID dikosongkan."
                    : "Client ID tersimpan. Sekarang ketuk Login dengan Google.");
        });
        authBody.addView(saveBtn);
    }

    private void startGoogleLogin(TextView status) {
        if (auth.clientId().isEmpty()) {
            status.setText("Web Client ID Google belum diisi. "
                    + "Ikuti langkah di Pengaturan Login Google di bawah, "
                    + "tempel Client ID-nya, simpan, lalu ketuk tombol ini lagi.");
            toast("Isi Web Client ID dulu di bawah ya.");
            return;
        }
        String url = auth.googleAuthUrl();
        if (url.isEmpty()) {
            status.setText("Gagal menyiapkan login Google.");
            return;
        }
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url)));
            toast("Selesaikan login Google di browser, nanti balik sendiri ke aplikasi.");
        } catch (Exception e) {
            status.setText("Tidak ada browser buat membuka login Google.");
        }
    }

    private void handleAuthIntent(Intent intent) {
        if (intent == null || intent.getData() == null) return;
        android.net.Uri data = intent.getData();
        if (!"ridomusic".equals(data.getScheme()) || !"auth".equals(data.getHost())) return;
        String fragment = data.getFragment();
        if (fragment == null || fragment.isEmpty()) return;
        Map<String, String> params = new HashMap<>();
        for (String pair : fragment.split("&")) {
            int eq = pair.indexOf('=');
            if (eq > 0) {
                params.put(pair.substring(0, eq),
                        android.net.Uri.decode(pair.substring(eq + 1)));
            }
        }
        String idToken = params.get("id_token");
        String state = params.get("state");
        if (idToken == null || idToken.isEmpty()) {
            toast("Login Google tidak mengembalikan token, coba lagi.");
            return;
        }
        if (!auth.checkGoogleState(state)) {
            toast("Login Google ditolak: state tidak cocok, coba lagi dari aplikasi.");
            return;
        }
        toast("Memverifikasi akun Google…");
        auth.google(idToken, new Auth.Callback() {
            @Override
            public void onOk(String n, String e, String p,
                             List<Track> fav, List<Track> hist) {
                runOnUiThread(() -> {
                    openAuth();
                    afterLogin(n, fav, hist);
                });
            }

            @Override
            public void onError(String message) {
                runOnUiThread(() -> toast(message));
            }
        });
    }

    // ================= util =================

    private ImageView coverView(int sizePx, int radiusDp) {
        ImageView iv = new ImageView(this);
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        iv.setBackground(rounded(SURFACE, radiusDp));
        iv.setClipToOutline(true);
        iv.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
        // Selagi cover asli dimuat atau kalau gagal, tampil logo R di
        // permukaan gelap. Bukan kotak abu kosong seperti v10.
        iv.setImageBitmap(placeholderCover());
        return iv;
    }

    /** Placeholder cover: logo R di tengah permukaan #1A1A1A. */
    private Bitmap placeholderCover() {
        if (placeholderBmp != null) return placeholderBmp;
        int size = dp(240);
        placeholderBmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        android.graphics.Canvas canvas = new android.graphics.Canvas(placeholderBmp);
        canvas.drawColor(SURFACE);
        IconView logo = new IconView(this, IconView.LOGO);
        int logoSize = dp(96);
        logo.measure(View.MeasureSpec.makeMeasureSpec(logoSize, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(logoSize, View.MeasureSpec.EXACTLY));
        logo.layout(0, 0, logoSize, logoSize);
        canvas.save();
        canvas.translate((size - logoSize) / 2f, (size - logoSize) / 2f);
        logo.draw(canvas);
        canvas.restore();
        return placeholderBmp;
    }

    private TextView emptyText(String msg) {
        TextView t = text(msg, 14, MUTED, false);
        t.setPadding(dp(16), dp(16), dp(16), dp(16));
        return t;
    }

    /** Keadaan kosong berilustrasi original dan teks tenang. */
    private View emptyState(String msg, String artFile) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        box.setPadding(dp(32), dp(36), dp(32), dp(32));
        ImageView art = artworkView(artFile, 20);
        art.setContentDescription("Ilustrasi keadaan kosong");
        box.addView(art, new LinearLayout.LayoutParams(dp(240), dp(180)));
        TextView t = text(msg, 15, MUTED, false);
        t.setGravity(Gravity.CENTER);
        t.setLineSpacing(0, 1.3f);
        t.setPadding(0, dp(20), 0, 0);
        box.addView(t);
        animateIn(box, 0);
        return box;
    }

    private View emptyState(String msg, int iconType) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        box.setPadding(dp(32), dp(48), dp(32), dp(32));
        IconView icon = new IconView(this, iconType);
        icon.setColor(FAINT);
        icon.setClickable(false);
        box.addView(icon, new LinearLayout.LayoutParams(dp(40), dp(40)));
        TextView t = text(msg, 15, MUTED, false);
        t.setGravity(Gravity.CENTER);
        t.setLineSpacing(0, 1.3f);
        t.setPadding(0, dp(16), 0, 0);
        box.addView(t);
        return box;
    }

    private View errorRow(String message, View.OnClickListener retry) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(12), dp(16), dp(12));
        TextView msg = text(message, 14, DANGER, false);
        row.addView(msg, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView btn = text("Coba lagi", 14, TEXT, true);
        btn.setPadding(dp(16), dp(8), dp(16), dp(8));
        btn.setBackground(rounded(SURFACE2, 8));
        btn.setOnClickListener(retry);
        row.addView(btn);
        return row;
    }

    private TextView text(String s, int sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setTypeface(bold ? Assets.bold(this) : Assets.regular(this));
        return t;
    }

    private GradientDrawable rounded(int color, int radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radiusDp));
        return d;
    }

    /** Permukaan dengan garis rambut tipis, pengganti bayangan/glow. */
    private GradientDrawable roundedStroke(int color, int radiusDp) {
        GradientDrawable d = rounded(color, radiusDp);
        d.setStroke(Math.max(1, dp(1) / 2), HAIRLINE);
        return d;
    }

    private GradientDrawable circle(int color) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        d.setColor(color);
        return d;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private String fmt(int ms) {
        int totalSec = Math.max(0, ms / 1000);
        return String.format(Locale.US, "%d:%02d", totalSec / 60, totalSec % 60);
    }

    private void toast(String msg) {
        if (snackView == null || rootView == null) return;
        ticker.removeCallbacks(snackDismiss);
        snackView.setText(msg);
        snackView.setVisibility(View.VISIBLE);
        snackView.setAlpha(0f);
        snackView.setTranslationY(-dp(12));
        rootView.bringChildToFront(snackView);
        snackView.animate().alpha(1f).translationY(0f).setDuration(220)
                .setInterpolator(EASE).start();
        ticker.postDelayed(snackDismiss, 2600);
    }

    private void hideKeyboard(View v) {
        // Kuat: lepas fokus dulu, sembunyikan lewat token jendela
        // aktivitas, dan lewat WindowInsetsController di Android 11+.
        // Cara lama (token EditText saja) terbukti di HP user keyboard
        // tetap terbuka sesudah hasil pencarian muncul, menutupi lagu.
        if (v != null) v.clearFocus();
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        android.os.IBinder token = null;
        if (rootView != null) token = rootView.getWindowToken();
        if (token == null && v != null) token = v.getWindowToken();
        if (imm != null && token != null) {
            imm.hideSoftInputFromWindow(token, 0);
        }
        if (Build.VERSION.SDK_INT >= 30 && rootView != null) {
            android.view.WindowInsetsController controller =
                    rootView.getWindowInsetsController();
            if (controller != null) {
                controller.hide(android.view.WindowInsets.Type.ime());
            }
        }
        setKeyboardVisible(false);
    }

    private void showKeyboard(View v) {
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) imm.showSoftInput(v, InputMethodManager.SHOW_IMPLICIT);
    }
}
