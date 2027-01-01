package ma.passat.mib;

import android.Manifest;
import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.drawable.GradientDrawable;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.appwidget.AppWidgetHost;
import android.appwidget.AppWidgetHostView;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProviderInfo;
import android.media.AudioManager;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.SystemClock;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import static ma.passat.mib.Ui.*;

public class MainActivity extends Activity {
    static final int PAGE = 12;
    private SharedPreferences prefs;
    private int accent;           // as chosen; ACCENT is the one that follows the mode
    private Runnable sign;        // sun or moon on the button
    private android.animation.ValueAnimator toDay;

    private TextView clock, date, temp, mediaTime, weatherTemp, weatherDesc, weatherCity, mediaTitle, mediaArtist, mediaEnd;
    private ImageView tempIcon, weatherIcon, mediaArt, playIcon, netIcon;
    private View mediaBar, mediaFill, mediaKnob;
    private ConnectivityManager.NetworkCallback netCb;
    private AppWidgetHost host;
    private AppWidgetManager awm;
    private String widgetSlot;
    private int widgetId = -1;
    static final int WIDGETS = 1024;   // number of our widget host
    private static final int REQ_BIND = 11, REQ_CONF = 12;
    private static final String[][] TILE_NAMES = {{"nav", "Navigation"}, {"speed", "Boussole"}, {"weather", "Météo"}, {"media", "Musique"}};
    private FrameLayout drawer;
    private GridLayout drawerGrid;
    private LinearLayout drawerDots;
    private int page;

    private AudioManager audio;
    private LocationManager loc;
    private MediaSessionManager msm;
    private MediaController controller;   // Android app playing (CarPlay, Spotify…)
    private boolean wantPlaying;          // state asked by the last tap, shown at once
    private long wantUntil;               // … until the player confirms it, 6 s at most
    private Tw.Now cur;                   // what the tile and the top-bar player show, stock source or Android app
    private final Handler ui = new Handler(Looper.getMainLooper());
    private Tw tw;
    private NavWindow nav;
    private Sheet carSheet, drawerSheet, barSheet;  // null: pages and menu are drawn in this window, and the nav window has to be hidden
    private boolean volumeOpen, volumeFrozen;   // the top bar shows the volume; the picture covers the panel of the unit
    private HomePager carPager;
    private boolean touching;             // a finger is on the pages: nothing may bring the map over them
    boolean topResumed, paused;   // read by NavWindow
    private boolean wasStopped;
    private TextView weatherHi, weatherLo;
    private View weatherRange;
    private TextView bigClock, bigDate, p2Temp, p2Desc, p2City, p2Hi, p2Lo, p2Wind, p2Hum;
    private ImageView p2Icon;
    private View[] homePages;
    private View homePager;
    private static final int TILES = 0, CAR = 1, MONITOR = 2;
    private int homePage = CAR;   // the first page seen at each start (choice of the user)
    private Monitor monitor;
    private Performance perf;             // slides up over the pages, whichever they are
    private boolean perfOn;
    private Performance wide;             // the same page on the whole screen, bars covered: two taps
    private FrameLayout wideBox;
    private Sheet wideSheet;
    private boolean full;
    private android.animation.ValueAnimator perfAway;   // on its way back to the page with the car
    private View perfLit;                 // light behind its button
    static float geoid;                   // metres between the altitude of the GPS and the one above the sea, here
    private View mapTileView;
    private LinearLayout mediaTileView;
    private View radioBox;         // the music tile while the radio plays: logo, name, frequency, station buttons
    private ImageView radioLogo;
    private TextView radioName, radioFreq, radioShow;   // name, frequency, programme on air
    private int radioWide = RADIO_TEXT;                  // width left for them: more when the programme is shown
    private boolean mediaOwn;      // the player takes the colour of the source and of the station (preference media_own), else the colour chosen
    private int tileTint;          // colour painted behind the music tile (cover or station), 0 = none yet
    private Bitmap tintOf;
    private int tint;
    private TextView waitText;     // "Ouverture de…", only until the map has been shown once
    private View navArea;          // part of the map tile the nav window covers
    private long navLaunchAt;      // when it was launched: a stop right after = the unit opened it full screen
    private boolean launchingNav;
    private boolean navPaused;     // the window did not fit the tile: wait for a tap before trying again
    private String coverPath;     // file whose embedded cover is in coverArt
    private Bitmap coverArt;
    private long nextWeather;     // elapsedRealtime before which the weather is not asked again

    // ---------------------------------------------------------------- lifecycle

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = Apps.prefs(this);
        audio = getSystemService(AudioManager.class);
        loc = getSystemService(LocationManager.class);
        msm = getSystemService(MediaSessionManager.class);
        awm = AppWidgetManager.getInstance(this);
        host = new AppWidgetHost(this, WIDGETS);
        nav = new NavWindow(this);
        keyOff = KeyOff.of(this);
        tw = new Tw(this, new Tw.Listener() {
            @Override public void onCar() { if (bye != null) bye.invalidate(); showCar(); followVolume(); popups.follow(); }
            @Override public void onMedia() { if (tw.source != pickedSource || tw.phone != pickedPhone || tw.goneAt != pickedGone) refreshController(); showMedia(); }
            @Override public void onReverse(boolean on) { MainActivity.this.onReverse(on); }
            @Override public void onIgnition(boolean on) { MainActivity.this.onIgnition(on); }
            @Override public void onEngine(boolean on) { MainActivity.this.onEngine(on); }
            @Override public void onVolume(int level, boolean muted, int max) { if (away()) popups.volume(level, muted, max); else MainActivity.this.onVolume(level, muted, max); }
            @Override public void onCabin(int about) { if (bye != null) bye.invalidate(); popups.car(about); }
            @Override public void onWord(int kind, byte[] said) { if (bye != null) back.heard(kind, SystemClock.elapsedRealtime()); keyOff.heard(kind, said); }
        });
        popups = new Popups(this, tw);
        tw.open();
        deleteFile("map.jpg");   // picture of the tile kept by 2.8 to 3.1
        rebuild();
        IntentFilter f = new IntentFilter(Intent.ACTION_TIME_TICK);
        f.addAction(Intent.ACTION_TIME_CHANGED);
        registerReceiver(tick, f);
        IntentFilter dark = new IntentFilter(Intent.ACTION_SCREEN_OFF);
        dark.addAction(Intent.ACTION_SCREEN_ON);
        dark.addAction("com.unisound.intent.action.DO_WAKEUP");
        if (android.os.Build.VERSION.SDK_INT >= 33) registerReceiver(asleep, dark, Context.RECEIVER_EXPORTED); else registerReceiver(asleep, dark);
        IntentFilter pf = new IntentFilter(Intent.ACTION_PACKAGE_ADDED);
        pf.addAction(Intent.ACTION_PACKAGE_REMOVED);
        pf.addAction(Intent.ACTION_PACKAGE_CHANGED);
        pf.addDataScheme("package");
        registerReceiver(packages, pf);
        Updater.watchNetwork(getApplicationContext());
        if (prefs.getBoolean("volume_due", false) || prefs.contains("volume_boot") && prefs.getInt("volume_boot", 0) != boots()) startVolume();
        else if (!prefs.contains("volume_boot")) prefs.edit().putInt("volume_boot", boots()).apply();   // just updated, maybe while driving
        startSoon();
        // Service or boot start, then Home: Android makes a second copy of this screen. Two copies fight over the map: keep the newest.
        if (home != null && home != this) home.finishAndRemoveTask();
        home = this;
        HomeService.changed = () -> ui.post(() -> { goodbyeOver(); popups.close(); rebuild(); popups.refresh(); });
        netCb = new ConnectivityManager.NetworkCallback() {
            @Override public void onAvailable(Network n) { ui.post(() -> { updateIndicators(); nextWeather = 0; refreshWeather(); }); }
            @Override public void onCapabilitiesChanged(Network n, NetworkCapabilities c) { ui.post(MainActivity.this::updateIndicators); }
            @Override public void onLost(Network n) { ui.post(MainActivity.this::updateIndicators); }
        };
        try { getSystemService(ConnectivityManager.class).registerDefaultNetworkCallback(netCb); } catch (Exception ignored) { }
        // music files: only to read the cover inside the file the stock Music app is playing
        String audioFiles = android.os.Build.VERSION.SDK_INT >= 33 ? "android.permission.READ_MEDIA_AUDIO" : Manifest.permission.READ_EXTERNAL_STORAGE;
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED
                || checkSelfPermission(audioFiles) != PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION, audioFiles}, 1);
    }

    /** API 29+: false while the nav window (or anything else) is in front of the home screen. */
    @Override public void onTopResumedActivityChanged(boolean top) {
        topResumed = top;
        navFocus();
        // A tap on the home screen brings it over the window on stock Android: put the map back.
        ui.removeCallbacks(replaceNav);
        if (top && nav != null && nav.shown) ui.postDelayed(replaceNav, 700);
    }

    private final android.graphics.Rect navPlaced = new android.graphics.Rect();

    void navReady() { if (waitText != null) waitText.setText(""); if (nav.shown) prefs.edit().remove("nav_fails").apply(); }

    /**
     * While the map is in its tile, taps on the home screen must not take the focus from it: the unit would bring its own bar
     * back at each tap. Given back as soon as the map is gone, else the keys would go nowhere.
     */
    void navFocus() {
        int f = android.view.WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE;
        if (nav != null && nav.shown && !topResumed) getWindow().addFlags(f); else getWindow().clearFlags(f);
    }

    private long touchedAt;
    private final Runnable replaceNav = () -> {
        if (navHeld() || touching || paused || !topResumed || !nav.shown) return;
        nav.shown = false;
        showNav(false);
    };

    private Popups popups;         // our windows for the doors, the air conditioning, the parking sensors and the volume in the other apps
    /** Another app is in front, or our own settings. */
    /** Not in sight: over the app of the start Android has us paused, but the pages and the buttons are there and must answer. */
    private boolean gone() { return paused && passing == null; }
    boolean away() { return paused && passing == null && !mapPaused(); }   // the app of the start opens under our own windows: nothing moves
    /** On some units, showing the map in its tile pauses this screen for a moment. */
    private boolean mapPaused() { return nav.shown && SystemClock.elapsedRealtime() - navLaunchAt < 2000; }

    /**
     * A screen of another app has just shown. Right after the map was sent to its tile, onPause cannot tell it from the map: our pages stayed over
     * a call or CarPlay until Android stopped us, and took the touches. Only a real screen counts: the unit's volume panel says its name too.
     */
    static void came(String pkg, String screen) {
        MainActivity a = home;
        if (a == null || !a.paused || a.passing != null || !a.mapPaused() || pkg.equals(a.navPackage())) return;
        try { a.getPackageManager().getActivityInfo(new ComponentName(pkg, screen), 0); } catch (Exception e) { return; }
        a.navLaunchAt = 0;
        a.nav.left();   // its orders still waiting would put the map over that app
        a.hideSheets();
        a.popups.moved();
    }

    private boolean overOthers;   // allowed to show over the other apps when the screen was built

    @Override protected void onResume() {
        super.onResume();
        paused = false;
        resumedAt = SystemClock.elapsedRealtime();
        handed = false;
        int left = popups.volumeLeft();
        if (left > 100 && volumeSheet != null && tw.level >= 0) {   // back with the unit's panel still open: ours of the home screen takes over
            panelUntil = resumedAt + left;
            freeze();
            showVolume(tw.level, tw.muted, tw.levels, left);
            volumeBar.animate().cancel();
            volumeBar.setAlpha(1);
            ui.postDelayed(() -> popups.moved(), 120);   // the other one goes once this one is there
        } else popups.moved();
        boolean back = away;
        away = false;
        if (!back && footOn && passing == null && !shrinking) { ui.removeCallbacks(settled); ui.postDelayed(settled, 300); }   // the other app never came
        // While guiding, Maps shrinks itself into a floating picture as soon as something covers it. Moving it before that has settled leaves it small for good (seen at 1.5 s).
        if (wasStopped && navShrinks()) { navHeldUntil = SystemClock.elapsedRealtime() + 3500; ui.postDelayed(notShrunk, 600); }
        wasStopped = false;
        ui.removeCallbacks(hideSheets);
        if (barSheet != null) barSheet.show(true);
        if (!back || homePage != TILES || perfOn || passing != null) wakeStill();
        if (volumeSheet != null) { hold(volumeFrozen); if (volumeOpen) volumeSheet.show(true); shootSoon(1000); }
        if (carSheet != null && homePage != TILES) { place(homePage); carSheet.show(true); }
        monitor.run(homePage == MONITOR && !perfUp());
        if (perfOn) { runPerf(true); if (carSheet != null) carSheet.show(true); }
        // Our windows show at once, this screen only 0.45 s later (filmed over CarPlay): what lies on it, bar and tiles, is copied over the app that leaves.
        if (back && carSheet != null && passing == null) {
            coverFoot();
            if (homePage == TILES && !perfOn) veil(true);
            ui.removeCallbacks(settled);
            ui.postDelayed(settled, 900);
        }
        ui.postDelayed(reserve, 1000);
        tw.home();
        if (prefs.getBoolean("dirty", false)) { prefs.edit().putBoolean("dirty", false).apply(); Apps.invalidate(); if (!prefs.contains("w_temp")) nextWeather = 0; rebuild(); }
        else if (resized() || overOthers != Settings.canDrawOverlays(this)) rebuild();   // permission given or taken back meanwhile: other windows
        else if (prefs.getBoolean("day", false) != day) setDay(!day);   // changed in the settings
        matchNight();
        applyImmersive();
        updateClock();
        startLocation();
        bindMedia();
        showCachedWeather();
        updateIndicators();
        if (startDue) { ui.removeCallbacks(startApp); ui.postDelayed(startApp, Math.max(3000, startAt - SystemClock.elapsedRealtime())); }
        Updater.autoCheck(this);
        ui.removeCallbacks(mediaTicker);
        ui.post(mediaTicker);
        showUpdateNotes();
        askPermissionsOnce();
        if (prefs.getInt("nav_fails", 0) >= 2) navFailed();   // twice in a row: once can be anything that opened at the same moment
        ui.removeCallbacks(showNavRunnable);
        ui.postDelayed(showNavRunnable, homePager.getWidth() > 0 ? 60 : 350);   // after the first layout: the window goes exactly over the tile
    }

    private final long createdAt = SystemClock.elapsedRealtime();
    private float drawnScale;

    /** Right after the ignition Android has not counted its own bars yet and announces a taller screen: everything would stay too big. */
    private boolean resized() { Ui.init(this); return Ui.scale != drawnScale; }

    private final Runnable refit = () -> { if (!paused && resized()) rebuild(); };

    @Override public void onConfigurationChanged(android.content.res.Configuration c) {
        super.onConfigurationChanged(c);
        ui.removeCallbacks(refit);
        ui.postDelayed(refit, 300);   // several come in a row while starting
    }

    /** After an over-the-air update, tell the driver what changed (once per version). */
    private void showUpdateNotes() {
        String cur = Updater.currentVersion(this), seen = prefs.getString("seen_version", "");
        if (cur.equals(seen)) return;
        prefs.edit().putString("seen_version", cur).apply();
        if (seen.isEmpty()) return; // first install: nothing to announce
        String notes = prefs.getString("update_notes", "");
        new Ui.Dlg(this, "Launcher mis à jour en version " + cur).message(notes.isEmpty() ? "Nouvelle version installée." : notes).mainKey("OK", null).show();
    }

    @Override protected void onStart() {
        super.onStart();
        try { host.startListening(); } catch (Exception ignored) { }
    }

    @Override protected void onStop() {
        super.onStop();
        wasStopped = true;
        navHeldUntil = 0;
        hideSheets();
        Ui.closeDialogs();   // they may be drawn above everything: never leave one over another app
        if (HomeService.lastApp != null && !SettingsActivity.front && HomeService.lastApp.equals(navPackage())) nav.wasFull = true;   // whoever opened it
        // Home hidden less than 2 s after the nav was sent to its tile: the unit opened it full screen instead.
        // Not when a second copy of this screen, our settings or another app (radio, reversing camera, call) is what covered us: the map is fine.
        if (home == this && !SettingsActivity.front && !otherAppCame() && nav.shown && navLaunchAt > 0 && SystemClock.elapsedRealtime() - navLaunchAt < 2000)
            prefs.edit().putInt("nav_fails", prefs.getInt("nav_fails", 0) + 1).apply();
        nav.shown = false;
        navLaunchAt = 0;
        try { host.stopListening(); } catch (Exception ignored) { }
    }

    /** It was not guiding: the map comes back at once, not after the wait. */
    private final Runnable notShrunk = this::notShrunk;

    private void notShrunk() {
        if (paused || !navHeld() || !MediaListener.on || MediaListener.guiding.contains(navPackage()) || HomeService.floating()) return;
        navHeldUntil = 0;
        ui.removeCallbacks(showNavRunnable);
        ui.post(showNavRunnable);
    }

    /** Can the nav app turn itself into a floating picture? Not when the driver switched "picture in picture" off for it. */
    private boolean navShrinks() {
        Apps.AppInfo a = Apps.slot(this, "nav");
        if (a == null) return false;
        try {
            android.content.pm.ActivityInfo i = getPackageManager().getActivityInfo(a.cn, 0);
            return (i.flags & 0x400000) != 0   // ActivityInfo.FLAG_SUPPORTS_PICTURE_IN_PICTURE, hidden
                    && getSystemService(android.app.AppOpsManager.class).checkOpNoThrow(android.app.AppOpsManager.OPSTR_PICTURE_IN_PICTURE,
                            i.applicationInfo.uid, i.packageName) != android.app.AppOpsManager.MODE_IGNORED;
        } catch (Exception e) { return false; }
    }

    /** The last app opened is not the nav app. Without the accessibility service we cannot know: false. */
    private boolean otherAppCame() {
        Apps.AppInfo a = Apps.slot(this, "nav");
        return HomeService.running && HomeService.lastApp != null && a != null && !HomeService.lastApp.equals(a.cn.getPackageName());
    }

    @Override protected void onPause() {
        super.onPause();
        paused = true;
        popups.moved();
        if (passing == null) { monitor.run(false); runPerf(false); }   // still in sight over the app of the start
        // another app is opening (but on some units showing the map itself pauses this screen)
        if (!mapPaused()) {
            ui.postDelayed(hideSheets, 300);
            if (carSheet != null && passing == null && !tw.reversing) coverFoot();   // the app comes over the real bar at once: seen under our page until all left (film of 1 January 2027)
        }
        else ui.postDelayed(() -> popups.moved(), 2000);   // it was an app after all
        try { loc.removeUpdates(locListener); loc.removeNmeaListener(nmea); } catch (Exception ignored) { }
        savePlace();
        ui.removeCallbacks(mediaTicker);
        saveReport();
    }

    @Override protected void onDestroy() {
        unregisterReceiver(tick);
        unregisterReceiver(asleep);
        unregisterReceiver(packages);
        ui.removeCallbacks(pictures);
        passed();
        goodbyeOver();
        popups.close();
        removeSheets(false);
        try { msm.removeOnActiveSessionsChangedListener(sessionsCb); } catch (Exception ignored) { }
        for (MediaController c : watched) c.unregisterCallback(mediaCb);
        if (home == this) {
            Ui.dialogBar = null; home = null; HomeService.changed = null; }
        tw.close();
        try { getSystemService(ConnectivityManager.class).unregisterNetworkCallback(netCb); } catch (Exception ignored) { }
        super.onDestroy();
    }

    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        if (i.getBooleanExtra("hide_nav", false)) return;   // we brought ourselves over the nav window
        barBack();   // Home closes the panel too: our bar at once
        if (SystemClock.elapsedRealtime() - createdAt > 60_000) { Ui.closeDialogs(); performance(false); }   // not while starting: the unit asks for Home by itself, the news of an update must stay
        dropDrawer(); // Home pressed: menu closed, the map goes back in its tile (onResume)
        nav.shown = false;
        navHeldUntil = 0;
        ui.removeCallbacks(showNavRunnable);
        ui.postDelayed(showNavRunnable, 350);
    }

    @Override public void onBackPressed() { if (menuOpen()) closeDrawer(); else if (full) wide.grow(0, true); else performance(false); }

    /** Every launch from the home screen covers the nav window, except the nav window itself. */
    @Override public void startActivityForResult(Intent intent, int code, Bundle options) {
        if (!launchingNav) { if (!opening) passed(); nav.shown = false; navLaunchAt = 0; navFocus(); holdNav(); ui.postDelayed(leftHome, 400); }
        super.startActivityForResult(intent, code, options);
    }

    @Override public void onWindowFocusChanged(boolean f) {
        super.onWindowFocusChanged(f);
        if (f) applyImmersive();
        if (f && !nav.shown) { ui.removeCallbacks(showNavRunnable); ui.postDelayed(showNavRunnable, 150); }   // dialog closed, back home…
    }

    @Override public void onRequestPermissionsResult(int c, String[] p, int[] r) { startLocation(); }

    private final BroadcastReceiver tick = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            updateClock();
            showCachedWeather();   // it may have become too old
            updateIndicators();
            refreshWeather();
        }
    };

    private final BroadcastReceiver packages = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            if (i.getData() != null && Pack.APP.equals(i.getData().getSchemeSpecificPart()) && Intent.ACTION_PACKAGE_ADDED.equals(i.getAction())) { ui.removeCallbacks(pictures); ui.postDelayed(pictures, 800); return; }
            Apps.invalidate();
            ui.removeCallbacks(appsChanged);
            ui.postDelayed(appsChanged, 800);   // an update sends several of these in a row
        }
    };

    /** The pictures of the car have just been installed: the pages in 3D at once, without starting again. */
    private final Runnable pictures = () -> {
        Cockpit.again(); Garage.again(); Breeze.again();
        new Thread(() -> { try { Garage.load(getApplicationContext()); } catch (Throwable ignored) { } }).start();
        popups.close();
        rebuild();
        popups.refresh();
    };

    private String shownApps = "";   // apps and widgets the screen was built with

    /** The screen is only built again when an app it shows came, went or changed its name: most installs and updates change nothing on it. */
    private final Runnable appsChanged = () -> {
        if (!usedApps().equals(shownApps)) rebuild();
        else if (drawer != null && drawer.getVisibility() == View.VISIBLE) fillDrawer();
    };

    private String usedApps() {
        StringBuilder s = new StringBuilder();
        for (String id : Apps.DEFAULTS.keySet()) { Apps.AppInfo a = Apps.slot(this, id); s.append(a == null ? "" : a.key() + a.label).append('|'); }
        for (String[] t : TILE_NAMES) { int id = prefs.getInt("widget_" + t[0], -1); s.append(id != -1 && awm.getAppWidgetInfo(id) != null); }
        return s.toString();
    }

    private void applyImmersive() {
        View d = getWindow().getDecorView();
        getWindow().setNavigationBarColor(0);   // a forced bottom bar lies over our icons: no black strip behind it
        if (android.os.Build.VERSION.SDK_INT >= 29) getWindow().setNavigationBarContrastEnforced(false);
        // Asking to hide a bar that Android forces makes it shrink the whole home screen each time: with our own bar on top, do not ask.
        int hideBar = barSheet != null ? 0 : View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION;
        d.setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | hideBar
                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
    }

    // ---------------------------------------------------------------- layout

    private static final int LIP = Popup.LIP;   // the shadow under the map window, down to the first icon

    private Runnable barRoom = () -> { };

    private final Runnable hideSheets = this::hideSheets;
    /** Windows waiting beside the screen, made once the home screen is there: each new one blocks us until the unit has given it its surface. */
    private final Runnable reserve = this::reserve;

    private void reserve() {
        if (paused) return;
        if (carSheet != null && homePage == 0 && !covered() && !touching && homePages[1].getTranslationX() >= homePager.getWidth()) carSheet.standBy();
        if (volumeSheet != null && !volumeOpen) volumeSheet.standBy();
        if (carSheet != null) prepareFoot();
    }
    /** Units that pause the home screen as soon as the map is in its tile: no second pause when an app opens. */
    private final Runnable leftHome = () -> { if (paused) hideSheets(); };

    private static MainActivity home;
    /** Already on the screen: calling it again would count as the Home key, which closes the menu and Performance. */
    static boolean inFront() { return home != null && !home.paused; }

    /** What was learnt about the GPS window and the radio link, erased from the diagnostic. */
    static void forget() { if (home != null) { home.nav.forget(); home.tw.retry(); } }

    /** Link to the unit, for the trial of the diagnostic; null when the home screen is gone. */
    static Tw link() { MainActivity m = home; return m == null || m.isDestroyed() ? null : m.tw; }

    /** An app opens, wherever it was asked from (tile, bar, steering wheel). */
    static void left() { if (home != null) { home.passed(); home.nav.left(); home.veil(false); } }

    /** Back closes the menu, then the performance page. */
    static boolean backTaken(boolean up) {
        MainActivity a = home;
        if (a == null || a.paused || a.drawerSheet == null || a.drawer == null) return false;
        boolean menu = a.drawer.getVisibility() == View.VISIBLE;
        if (!menu && !a.perfOn) return false;
        if (up) { if (menu) a.closeDrawer(); else if (a.full) a.wide.grow(0, true); else a.performance(false); }
        return true;
    }

    boolean camera;                                           // its picture is on screen
    private static final int CAMERA_MS = 950;                 // from the message to the first picture (video of 26 December 2026): the unit's window is see-through until then

    /** Our bar and pages lie above the camera's picture. They stay until it is there, else the tiles showed for a second. Never later: the picture comes first. */
    private void onReverse(boolean on) {
        ui.removeCallbacks(cameraSeen);
        if (!on) { if (camera) camera(false); else { hold(volumeFrozen); popups.refresh(); } return; }   // out before the picture: nothing had moved
        if (!gone() && homePage == 0 && !covered() && still != null && still.ready() && still.age() < 4000) hold(true);   // the unit draws its little car over the map half a second before the picture: the last one of the map hides it until then
        int more = 0;
        try { more = Math.max(0, Math.min(3000, Settings.System.getInt(getContentResolver(), "REVERSE_DELAY", 0))); } catch (Exception ignored) { }   // the unit's own delay
        ui.postDelayed(cameraSeen, SystemClock.elapsedRealtime() - born < 10_000 ? 0 : CAMERA_MS + more);   // just started: it may have been there for long
    }

    private final long born = SystemClock.elapsedRealtime();
    private final Runnable cameraSeen = () -> camera(true);

    /** They come back with the same state. */
    private void camera(boolean on) {
        camera = on;
        if (on) { goodbyeOver(); Turn.stop(); }
        popups.reversing();
        if (on) { dropDrawer(); Ui.closeDialogs(); dropOld(); }
        if (on && barSheet != null && !gone() && !full) coverFoot();   // coming out, the unit's black window stays longer over the real one
        if (footSheet != null) footSheet.cover(on);
        if (!on) ui.postDelayed(settled, 1200);
        if (volumeSheet != null) { volumeSheet.cover(on); stillSheet.cover(on); if (on) { still.stepBack(); hold(volumeFrozen); } else shootSoon(1500); }
        if (barSheet != null) barSheet.cover(on);
        monitor.run(!on && homePage == MONITOR && !perfUp() && !gone());
        runPerf(!on && perfOn && !gone());   // nothing to draw behind the camera
        if (wideSheet != null) wideSheet.cover(on);
        if (carSheet != null) carSheet.cover(on);   // the menu is closed, and only a finger on this screen opens it
    }

    // ---------------------------------------------------------------- key off: goodbye, as on the recent Volkswagens

    private Sheet byeSheet;
    private Goodbye bye;
    private boolean gone;                                     // key off
    private KeyOff keyOff;
    private boolean byeSaid;                                  // goodbye already said for this stop

    /** The screen goes dark or comes back: whatever is left of the goodbye would be the first thing seen at the next start (film of 27 December 2026). */
    private final BroadcastReceiver asleep = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) { goodbyeOver(); }
    };

    /** The unit only says that the key is off when its screen is already dark: the goodbye comes with the end of the engine. */
    private void onEngine(boolean on) {
        if (on) { byeSaid = byeShown = false; goodbyeOver("moteur relancé"); popups.refresh(); keyOff.back(); return; }
        if (gone) return;
        keyOff.engine(tw.drive.on(SystemClock.elapsedRealtime()) ? tw.drive.rpm(SystemClock.elapsedRealtime()) : Float.NaN);
        goodbye();
    }

    boolean leaving() { return bye != null; }

    /** The engine is off and the goodbye has been said: the doors are told on its page, never in a window of their own (asked on 31 December 2026). */
    boolean stopped() {
        long now = SystemClock.elapsedRealtime();
        return byeShown && !(tw.drive.on(now) && tw.drive.rpm(now) >= 400);   // it turns: every warning is back, even if its start was missed
    }
    private boolean byeShown;
    private static final int BYE_VOLUME = 10;

    private void goodbye() {
        if (byeSaid) return;
        byeSaid = true;
        Turn.stop();
        int look = Goodbye.look(this);
        boolean service = HomeService.running, high = away();
        if (look == Goodbye.OFF || camera || tw.reversing || isDestroyed() || !service && !Settings.canDrawOverlays(this)) return;
        android.graphics.Rect r = new android.graphics.Rect();
        if (high || homePager == null || homePager.getWidth() == 0) {
            high = true;
            android.util.DisplayMetrics m = new android.util.DisplayMetrics();
            getWindowManager().getDefaultDisplay().getRealMetrics(m);
            r.set(0, 0, m.widthPixels, m.heightPixels);
        } else {
            int[] at = new int[2];
            homePager.getLocationOnScreen(at);
            r.set(at[0], at[1], at[0] + homePager.getWidth(), at[1] + homePager.getHeight());
        }
        small();
        Ui.closeDialogs();
        bye = new Goodbye(this, tw, look, high);
        bye.style = prefs.getInt("mon_style", Monitor.PLAIN);
        bye.tile = prefs.getInt("mon_tile", Monitor.NEON);
        bye.setBackground(ground(high ? 0 : px(88)));
        bye.setContentDescription("Au revoir");
        bye.linked = () -> phoneLinked() || cur != null && isPhone(cur.pkg);
        bye.setOnTouchListener((v, e) -> { if (e.getActionMasked() == MotionEvent.ACTION_DOWN || e.getActionMasked() == MotionEvent.ACTION_OUTSIDE) ui.post(goodbyeOver); return true; });
        byeSheet = new Sheet(this, bye, service);
        byeSheet.place(r);
        byeSheet.show(true);
        byeShown = true;
        if (getSystemService(android.media.AudioManager.class).getMode() == android.media.AudioManager.MODE_NORMAL) tw.startAt(BYE_VOLUME);   // not in the middle of a call
        popups.refresh();   // the door one opens to leave says nothing new: no window over it
        byeSlept = slept();
        back.shown(SystemClock.elapsedRealtime());
        ui.postDelayed(byeWatch, 300);
        keyOff.shown();
    }

    /**
     * Key on, or first run since the unit started: the volume of the start (asked on 1 January 2027). Set at the stop already, but the unit may bring its own back, or have been
     * stopped before we could. Looked at again 1.5 s later whatever happened, then 5 and 12 s later (our link with the unit can be slow after a boot) unless someone has touched it.
     */
    private void startVolume() {
        prefs.edit().putBoolean("volume_due", false).putInt("volume_boot", boots()).apply();
        long from = SystemClock.elapsedRealtime();
        tw.startSaid = "";
        for (int wait : new int[]{0, 1500, 5000, 12000}) ui.postDelayed(() -> {
            if (isDestroyed() || wait > 1500 && tw.volumeTouched > from) return;
            boolean call = getSystemService(android.media.AudioManager.class).getMode() != android.media.AudioManager.MODE_NORMAL;
            tw.startSaid += (tw.startSaid.isEmpty() ? "" : ", ") + (call ? "appel" : tw.level >= 0 ? tw.level : tw.volume);
            if (!call) tw.startAt(BYE_VOLUME);
        }, wait);
    }
    private int boots() { return Settings.Global.getInt(getContentResolver(), Settings.Global.BOOT_COUNT, 0); }

    private long byeSlept;
    private final KeyBack back = new KeyBack();
    private static long slept() { return SystemClock.elapsedRealtime() - SystemClock.uptimeMillis(); }

    /**
     * It stays as long as the panel is lit (asked on 31 December 2026: a silence of 8 s used to close it before), and is put away in the dark: see KeyBack.
     */
    private final Runnable byeWatch = this::byeWatch;
    private void byeWatch() {
        ui.removeCallbacks(byeWatch);
        if (bye == null) return;
        String why = slept() - byeSlept > 1000 ? "le poste a dormi" : back.over(SystemClock.elapsedRealtime());
        if (why != null) { goodbyeOver(why); return; }
        ui.postDelayed(byeWatch, 300);
    }

    private final Runnable goodbyeOver = this::goodbyeOver;
    private void goodbyeOver() { goodbyeOver("doigt, contact ou écran"); }
    private void goodbyeOver(String why) {
        ui.removeCallbacks(goodbyeOver);
        ui.removeCallbacks(byeWatch);
        if (bye == null) return;
        byeSheet.remove();
        byeSheet = null;
        bye = null;
        keyOff.closed(why);
        if (stillSheet != null) shootSoon(500);   // no picture of the map with the goodbye on it (seen in a film of the simulator, 31 December 2026)
        popups.refresh();
    }

    /** Key off: what is not saved is lost, the unit may close every app in its sleep. Key on: the map may be gone, everything is checked. */
    private void onIgnition(boolean on) {
        if (!on) {
            prefs.edit().putBoolean("volume_due", true).commit();   // the unit may stop us in a moment
            savePlace();
            if (!gone) { gone = true; keyOff.off(); }   // said twice when the unit goes from standby to sleep
            // the screen is dark, or about to be: left there, it was the first thing seen at the next start (films of 27 and 30 December 2026)
            ui.postDelayed(goodbyeOver, getSystemService(android.os.PowerManager.class).isInteractive() ? 900 : 0);
            saveReport();
            return;
        }
        gone = byeSaid = byeShown = false;
        startVolume();
        goodbyeOver("contact dit par le poste");
        keyOff.back();
        popups.started();
        HomeService.wake();
        startSoon();
        asked = null;
        matchNight();
        updateClock();
        nextWeather = 0;
        refreshWeather();
        if (paused) return;   // coming back to this screen does the rest
        nav.shown = false;
        navHeldUntil = 0;
        ui.removeCallbacks(showNavRunnable);
        ui.postDelayed(showNavRunnable, 1500);
    }

    void hideSheets() {
        ui.removeCallbacks(hideSheets);
        if (passing != null) return;   // they hide the app of the start
        int left = panelLeft();
        if (left > 100 && !handed && popups.volume(tw.level, tw.muted, tw.levels, left)) {   // ours goes once the one of the apps is there: the unit's own panel is still open under it
            handed = true;
            ui.postDelayed(hideSheets, 90);
            return;
        }
        handed = false;
        away = true;
        entered = false;
        ui.removeCallbacks(reserve);
        veil(false);
        dropOld();
        volumeGone();
        Turn.stop();
        // Kept drawn beside the screen: coming back, they are only moved, all in the same picture. Made again one by one, the app still showed between them (film of 31 December 2026).
        prepareFoot();
        // the three that show leave one right after the other, nothing in between: the bottom went first and the app was seen under the page
        if (carSheet != null) carSheet.standBy();
        if (barSheet != null) barSheet.standBy();
        bareFoot();
        if (volumeSheet != null) {
            volumeSheet.show(false);
            if (carSheet != null && homePage == TILES && !perfOn) { still.veil = c -> drawTiles(c, homePages[0]); still.asleep = true; still.setAlpha(1); still.invalidate(); stillSheet.standBy(); }
            else stillSheet.show(false);
        }
        if (carSheet != null) drawerSheet.show(false);
        dropPerformance();   // the map is not our business any more: nothing else is settled
    }

    private android.view.ViewTreeObserver.OnGlobalLayoutListener placeSheets;
    private final List<Sheet> leaving = new java.util.ArrayList<>();   // bar and car page of the previous screen, until the new ones are drawn over them
    private final Runnable oldGone = this::dropOld;

    private void dropOld() {
        ui.removeCallbacks(oldGone);
        for (Sheet s : leaving) s.remove();
        leaving.clear();
    }

    /** keep: the bar and the car page stay a moment, else the tiles show up while the screen is rebuilt. */
    private void removeSheets(boolean keep) {
        ui.removeCallbacks(hideSheets);
        if (passing == null) removeFoot();
        dropOld();
        volumeGone();
        Turn.stop();
        if (volumeSheet != null) { volumeSheet.remove(); stillSheet.remove(); ui.removeCallbacks(shoot); still.clear(); }
        // the window outlives each screen: what is not taken off it keeps every old screen in memory
        if (placeSheets != null) getWindow().getDecorView().getViewTreeObserver().removeOnGlobalLayoutListener(placeSheets);
        placeSheets = null;
        if (drawerSheet != null) drawerSheet.remove();
        reopen = full && keep;
        if (full) { full = false; wide.run(false); }
        for (Sheet s : new Sheet[]{carSheet, barSheet, wideSheet}) if (s != null) { if (keep) leaving.add(s); else s.remove(); }
        wideSheet = null;
        if (keep) ui.postDelayed(oldGone, 700);
        carSheet = drawerSheet = barSheet = volumeSheet = stillSheet = null;
    }

    /** The button: under a picture of the screen (see Turn); the old way when there can be none. */
    private View dayKey;

    private void switchDay() {
        if (Turn.on()) return;   // on its way already: someone in a hurry
        boolean on = !day;
        Paper.ahead(on);
        Stage.ahead(this, on);
        boolean calm = !camera && !tw.reversing && !volumeFrozen && !volumeOpen && !touching && still != null && still.veil == null && (toDay == null || !toDay.isRunning());
        if (!calm) { setDay(on); return; }
        boolean asked = askNight(on);   // the map needs a second: asked at the tap
        android.graphics.Rect map = nav.shown && homePage == 0 && !covered() ? navRect() : null;
        int[] at = new int[2];
        android.graphics.Rect button = null;
        if (dayKey != null && dayKey.isShown()) { dayKey.getLocationOnScreen(at); button = new android.graphics.Rect(at[0], at[1], at[0] + dayKey.getWidth(), at[1] + dayKey.getHeight()); }
        Turn.run(on, asked ? map : null, button, light > .5f ? dayAccent() : accent, () -> {
            prefs.edit().putBoolean("day", on).apply();
            day = on;
            if (toDay != null) toDay.cancel();
            Ui.recolourSeen(on ? 1 : 0);
            warmSoon();
            stillOld = false;
            if (stillSheet != null) { hold(false); still.clear(); shootSoon(1500); }
            sign.run();
        });
        if (!Turn.on()) Ui.restSoon();   // done without a picture
    }

    /** Day or night, in one go: every colour slides to its other value, on the spot. */
    private void setDay(boolean on) {
        prefs.edit().putBoolean("day", on).apply();
        day = on;
        if (toDay != null) toDay.cancel();
        toDay = android.animation.ValueAnimator.ofFloat(light, on ? 1 : 0);
        // the map follows by itself about 0.55 s later (filmed in the car, Waze): nobody waits for it, the button answers at once
        boolean map = matchNight() && nav.shown && homePage == 0 && !covered();
        toDay.setDuration(200);
        Turn.unseen();
        View aside = carSheet != null && homePage == 0 && !covered() ? carPager : null;   // ready beside the screen: coloured once, at the end
        toDay.addUpdateListener(a -> {
            float at = (float) a.getAnimatedValue();
            recolour(at, at == (on ? 1 : 0) ? null : aside);
            if (still != null && still.veil != null) still.invalidate();   // the tiles seen while the map comes back are painted there
            if (at == (on ? 1 : 0) && stillOld && volumeFrozen) still.row(this::drawRow);   // once: each painting costs a frame
        });
        // the picture has the old colours: thrown away, or, with the unit's panel under it, its tiles are painted again and the map waits for the end
        stillOld = stillSheet != null && volumeFrozen && still.ready();
        if (stillSheet != null && !stillOld) { hold(false); still.clear(); shootSoon(map ? 750 : 350); }
        toDay.start();
        warmSoon();
        sign.run();
    }

    private boolean stillOld;

    /** After day or night: the gauges of « Performance » in their new colours are painted while nothing goes on, not when the page opens. */
    private final Runnable warmDials = () -> { if (isDestroyed() || perf == null) return; perf.warm(); if (this.wideReady) wide.warm(); };
    private void warmSoon() { ui.removeCallbacks(warmDials); ui.postDelayed(warmDials, 1800); }

    /** The upper tiles as they are now, where the picture has them. */
    private void drawRow(Canvas c) { drawTiles(c, tilesRow); }

    private void drawTiles(Canvas c, View v) {
        int[] p = new int[2];
        View root = (View) homePages[0].getRootView().findViewById(android.R.id.content);
        root = ((ViewGroup) root).getChildAt(0);
        root.getBackground().draw(c);
        v.getLocationOnScreen(p);
        c.translate(p[0], p[1]);
        v.draw(c);
    }

    private Boolean asked;   // day or night last asked from the unit

    /** Maps and Waze follow Android's own day and night: it is made to follow ours. Asked once, the unit may refuse. True when asked now. */
    private boolean matchNight() { return askNight(day); }

    private boolean askNight(boolean day) {
        if (!prefs.getBoolean("gps_night", true)) { asked = null; return false; }
        if (asked != null && asked == day) return false;
        asked = day;
        if (androidNight() != day) return false;
        Tw.night(this, !day);
        return true;
    }

    private boolean androidNight() {
        return (getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES;
    }

    /** Background of the screen and of the car page, whose top is y. */
    private android.graphics.drawable.Drawable ground(int y) { return new Duo(night(y), sky(y), false); }

    private android.graphics.drawable.Drawable night(int y) {
        android.util.DisplayMetrics m = getResources().getDisplayMetrics();
        return prefs.getBoolean("bg_black", false) ? new android.graphics.drawable.ColorDrawable(0xFF000000) : new Paper(m.widthPixels, m.heightPixels, y, accent, false, Paper.known(prefs.getInt("ground", Paper.FIRST)));
    }

    private android.graphics.drawable.Drawable sky(int y) {
        android.util.DisplayMetrics m = getResources().getDisplayMetrics();
        return new Paper(m.widthPixels, m.heightPixels, y, dayAccent(), true, Paper.known(prefs.getInt("ground", Paper.FIRST)));
    }

    private void rebuild() {
        if (isFinishing() || isDestroyed()) return;   // a copy being replaced (see onCreate) would empty the colour list of the new one
        removeSheets(!paused && !tw.reversing);
        Ui.init(this);
        drawnScale = Ui.scale;
        accent = prefs.getInt("accent", 0xFF2ED0EE);
        if (toDay != null) toDay.cancel();
        theme(prefs.getBoolean("day", false), accent);
        Apps.fourPlaces(this); Apps.neon(this);
        shownApps = usedApps();
        appsLeft = prefs.getBoolean("apps_left", false);
        miniOn = prefs.getBoolean("mini_on", true);
        StockRadio.name(this);
        Ui.look(prefs.getInt("tile_look", Ui.NEON));
        mediaOwn = prefs.getBoolean("media_own", false);
        FrameLayout root = new FrameLayout(this);
        // Full screen: nothing is reserved. Only while Android really keeps its bar on, the home screen makes room for it.
        root.setOnApplyWindowInsetsListener((v, in) -> {
            if (android.os.Build.VERSION.SDK_INT < 30 || barSheet != null) return in;
            int type = android.view.WindowInsets.Type.statusBars();
            int top = in.isVisible(type) ? in.getInsets(type).top : 0;
            v.removeCallbacks(barRoom);
            barRoom = () -> { if (v.getPaddingTop() != top) v.setPadding(0, top, 0, 0); };
            v.postDelayed(barRoom, top == 0 ? 0 : 1500);   // a bar that only passes by moves nothing
            return in;
        });
        root.setBackground(ground(0));
        LinearLayout content = col(this);
        View top = topBar();
        boolean over = HomeService.running && navWindowOn() && Apps.slot(this, "nav") != null;
        content.addView(over ? new PullBar(this, true) : top, new LinearLayout.LayoutParams(-1, px(88)));   // taller: easier to hit while driving
        if (over) {
            barSheet = new Sheet(this, top, true);
            barSheet.place(new android.graphics.Rect(0, 0, getResources().getDisplayMetrics().widthPixels, px(88)));
            barSheet.cover(camera);
            barSheet.show(!paused);
        }
        if (HomeService.running) volumeBar();
        FrameLayout middle = new FrameLayout(this);
        boolean allowed = overOthers = Settings.canDrawOverlays(this);
        // shortcut: without "over other apps" the service's windows do the job, but they also cover dialogs; the permission is the better way
        boolean sheets = navWindowOn() && Apps.slot(this, "nav") != null && (allowed || HomeService.running);
        View pager = home(sheets), bottom = foot = bottomBar();
        middle.addView(pager, new FrameLayout.LayoutParams(-1, -1));
        View menu = drawer();
        // Margins inside the pages, not around them: the car page then covers the shadow Android draws around the map window, visible by day.
        for (View v : new View[]{homePages[0], homePages[1], menu}) v.setPadding(px(28), px(8), px(24), px(8));   // as far from one bar as from the other
        if (!sheets) middle.addView(menu, new FrameLayout.LayoutParams(-1, -1));
        else {
            // the map must not show through
            homePages[CAR].setBackground(ground(px(88)));
            homePages[CAR].setLayerType(View.LAYER_TYPE_HARDWARE, null);   // its lights, car and texts are one picture while it slides: nothing to paint again
            monitor.setBackground(ground(px(88)));
            perf.setBackground(ground(px(88)));
            carPager = new HomePager(this);
            FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(-1, -1);
            cp.bottomMargin = px(LIP);
            carPager.addView(homePages[CAR], cp);
            carPager.addView(dim, new FrameLayout.LayoutParams(cp));
            carPager.addView(monitor, new FrameLayout.LayoutParams(cp));
            carPager.addView(perf, new FrameLayout.LayoutParams(cp));
            FrameLayout lip = new FrameLayout(this), edge = new FrameLayout(this);   // top of the bottom bar, once more: the shadow of the map window falls on the real one
            barLook(edge, Gravity.TOP);
            FrameLayout.LayoutParams ep = new FrameLayout.LayoutParams(-1, px(88));
            ep.bottomMargin = px(LIP - 88);
            lip.addView(edge, ep);
            lip.setOnTouchListener((v, e) -> {   // its touches are for the bar
                MotionEvent m = MotionEvent.obtain(e);
                boolean taken = bottom.dispatchTouchEvent(m);
                m.recycle();
                return taken;
            });
            carPager.addView(lip, new FrameLayout.LayoutParams(-1, px(LIP), Gravity.BOTTOM));
            Sheet car = carSheet = new Sheet(this, carPager, !allowed), apps = drawerSheet = new Sheet(this, menu, !allowed);
            car.cover(camera);
            boolean[] placed = new boolean[1];
            placeSheets = () -> {
                if (pager.getWidth() == 0) return;
                int[] at = new int[2];
                pager.getLocationOnScreen(at);
                android.graphics.Rect area = new android.graphics.Rect(at[0], at[1], at[0] + pager.getWidth(), at[1] + pager.getHeight());
                if (stillSheet != null) stillSheet.place(area);
                car.place(new android.graphics.Rect(area.left, area.top, area.right, area.bottom + px(LIP)));
                apps.place(area);   // last: the menu lies above the car page
                if (!placed[0]) { placed[0] = true; Ui.raiseDialogs(); }
            };
            getWindow().getDecorView().getViewTreeObserver().addOnGlobalLayoutListener(placeSheets);
        }
        content.addView(middle, new LinearLayout.LayoutParams(-1, 0, 1));
        content.addView(bottom, new LinearLayout.LayoutParams(-1, px(88)));
        root.addView(content);
        root.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);   // fingers only, see Sheet
        setContentView(root);
        applyImmersive();
        Ui.dialogTop = barSheet != null ? px(88) : 0;
        Ui.dialogBar = barSheet != null ? top : null;
        updateClock();
        showCachedWeather();
        bindMedia();
        updateIndicators();
        showCar();
    }

    /** Bar button bound to a slot: tap opens the app, long press chooses another one. */
    private View slot(String id, float glyph, float w) {
        Apps.AppInfo a = Apps.slot(this, id);
        FrameLayout f = new FrameLayout(this);
        f.setLayoutParams(new LinearLayout.LayoutParams(px(w), -1));   // full bar height: the whole strip is the button
        if (a != null && id.startsWith("bot") && prefs.getBoolean("foot_metal", true)) {   // same metal as the launcher's own buttons on the right
            ImageView g = new ImageView(this);
            g.setImageDrawable(Ui.metal(this, a, 52));
            g.setScaleType(ImageView.ScaleType.CENTER);
            f.addView(g, new FrameLayout.LayoutParams(px(52 * 1.4f), px(52 * 1.4f), Gravity.CENTER));
        } else f.addView(slotGlyph(this, a, glyph), new FrameLayout.LayoutParams(px(glyph), px(glyph), Gravity.CENTER));
        f.setContentDescription(a == null ? "Emplacement vide" : a.label);
        f.setOnClickListener(v -> { if (!open(Apps.slot(this, id))) chooseFor(id); });
        f.setOnLongClickListener(v -> { chooseFor(id); return true; });
        press(f, 12);
        return f;
    }

    private String navPackage() {
        Apps.AppInfo n = Apps.slot(this, "nav");
        return n == null ? null : n.cn.getPackageName();
    }

    /** Opens an app; the nav app already in its tile grows to the whole screen, same route. */
    private boolean open(Apps.AppInfo a) {
        if (Apps.isPage(this, a, Apps.PERFORMANCE)) { if (perfOn) closeDrawer(); else performance(true); return true; }
        if (Apps.isPage(this, a, Apps.CAR)) { if (homePage == MONITOR) closeDrawer(); else carStatus(); return true; }
        if (Apps.isOwn(this, a)) { dropDrawer(); openSettings(); return true; }
        if (a != null && a.cn.getPackageName().equals(navPackage()) && nav.full(navPackage())) return true;
        return Apps.launch(this, a);
    }

    /** Key of the steering wheel: same as the icon of that app here, so the nav app grows from its tile instead of coming as a small window over another app. */
    static boolean reversing() { MainActivity m = home; return m != null && !m.isDestroyed() && m.tw.reversing; }

    static void openFromKey(Context c, Apps.AppInfo a) {
        MainActivity m = home;
        String pkg = a.cn.getPackageName();
        if (m == null || m.isDestroyed() || !pkg.equals(m.navPackage()) || !m.nav.full(pkg)) { Apps.launch(c, a); return; }
        // its number was only guessed and it was closed since: open it the ordinary way
        m.ui.postDelayed(() -> { if (m.paused && !Boolean.TRUE.equals(HomeService.sees(pkg))) Apps.launch(c, a); }, 1500);
    }

    private void chooseFor(String id) {
        pickApp(this, "Choisir l'appli", id, a -> {
            Apps.setSlot(this, id, a);
            toast(this, a == null ? "Emplacement vidé" : "Ouvrira désormais : " + a.label);
            rebuild();
        });
    }

    private View topBar() {
        FrameLayout bar = new PullBar(this, false);
        barLook(bar, Gravity.BOTTOM);
        LinearLayout all = row(this), r = row(this);   // r: clock, icons, date; the player lies over it and they swap during the swipe
        all.setPadding(px(appsLeft ? 24 : 10), 0, px(appsLeft ? 10 : 24), 0);   // player on the left: its cover as far from the end of the bar as from its top and bottom
        r.setPadding(px(appsLeft ? 0 : 18), 0, px(appsLeft ? 18 : 0), 0);
        all.setClipToPadding(false);   // the shadow of the cover spreads outside its box
        all.setClipChildren(false);
        boolean alone = (prefs.getInt("top_info", 0) & 3) == 0;   // neither date nor temperature: clock and Wi-Fi a little larger
        clock = text(this, "", alone ? 40 : 34, INK, true);
        clock.setTypeface(montserrat(700));
        clock.setOnLongClickListener(v -> { openSettings(); return true; });
        r.addView(clock);
        r.addView(gap(this, alone ? 16 : 14));
        netIcon = icon(this, R.drawable.ms_wifi, OFFLINE, alone ? 32 : 26);
        netIcon.setContentDescription("Connexion Internet");
        r.addView(netIcon);
        infoSep = separator(this);
        ((LinearLayout.LayoutParams) infoSep.getLayoutParams()).setMargins(px(16), 0, 0, 0);
        r.addView(infoSep);
        // | 12°C |   Jeudi 17 Décembre   |  the temperature centred between its two lines, the date in the space left
        topTemp = text(this, "", 28, INK, true);   // same font as the clock, a little smaller
        topTemp.setTypeface(montserrat(700));
        topTemp.setPadding(px(18), 0, px(18), 0);
        r.addView(topTemp, new LinearLayout.LayoutParams(-2, -2));
        topSep = separator(this);
        ((LinearLayout.LayoutParams) topSep.getLayoutParams()).setMargins(0, 0, 0, 0);
        r.addView(topSep);
        date = text(this, "", 28, INK, true);
        date.setTypeface(montserrat(700));
        FrameLayout dateBox = new FrameLayout(this);
        dateBox.addView(date, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));   // wrap: re-measured every time the text changes
        LinearLayout.LayoutParams dp = new LinearLayout.LayoutParams(0, -1, 1);
        dp.leftMargin = px(6);   // as much as the next line keeps on the other side
        r.addView(dateBox, dp);
        dateBox.addOnLayoutChangeListener((v, l, tp, rt, b, ol, ot, or, ob) -> { if (rt - l != or - ol) v.post(this::updateClock); });   // the date is shortened to fit
        topInfo = r;
        FrameLayout left = new FrameLayout(this);
        left.setClipChildren(false);
        left.addView(r, new FrameLayout.LayoutParams(-1, -1));
        left.addView(miniPlayer(), new FrameLayout.LayoutParams(-1, -1));
        all.addView(left, new LinearLayout.LayoutParams(0, -1, 1));
        all.addView(separator(this));
        LinearLayout four = row(this);
        for (int i = 0; i < 4; i++) four.addView(slot("top" + i, 48, 76));
        all.addView(four, new LinearLayout.LayoutParams(-2, -1));
        all.addView(separator(this));
        all.addView(statusButton());
        all.addView(separator(this));
        ViewGroup mode = (ViewGroup) barIcon(R.drawable.ms_sunny_f, 50, "", v -> switchDay());
        android.graphics.drawable.Drawable sun = Ui.metal(this, R.drawable.ms_sunny_f, 50), moon = Ui.metal(this, R.drawable.ms_dark_mode_f, 50);
        dayKey = mode;
        sign = () -> {
            ((ImageView) mode.getChildAt(0)).setImageDrawable(day ? moon : sun);
            mode.setContentDescription(day ? "Passer en mode nuit" : "Passer en mode jour");
        };
        sign.run();
        all.addView(mode, new LinearLayout.LayoutParams(px(76), -1));
        all.addView(separator(this));
        all.addView(gridButton());
        if (appsLeft) { mirror(all); mirror(r); }
        bar.addView(all, new FrameLayout.LayoutParams(-1, -1));
        topAt(perfOn ? 1 : homePage);   // set before the first frame: no flash when the screen is rebuilt
        return bar;
    }

    private android.graphics.Typeface montserrat(int weight) { return Ui.montserrat(this, weight); }

    private boolean appsLeft, miniOn;                 // top bar: the buttons on the left as on the original screen; the player is shown

    /** Same things from right to left, with their margins. */
    private static void mirror(LinearLayout l) {
        List<View> all = new java.util.ArrayList<>();
        for (int i = l.getChildCount() - 1; i >= 0; i--) all.add(l.getChildAt(i));
        l.removeAllViews();
        for (View v : all) {
            ViewGroup.MarginLayoutParams m = (ViewGroup.MarginLayoutParams) v.getLayoutParams();
            m.setMargins(m.rightMargin, m.topMargin, m.leftMargin, m.bottomMargin);
            l.addView(v, m);
        }
    }

    private View statusLit;
    private int beforeStatus = CAR;

    /** Always there, as on the original screen: opens Conduite / État at once, and goes back with a second press. */
    private View statusButton() {
        FrameLayout f = (FrameLayout) barIcon(R.drawable.mib_car, 44, "Statut de la voiture", v -> carStatus());
        f.setLayoutParams(new LinearLayout.LayoutParams(px(76), -1));
        statusLit = new View(this);
        statusLit.setBackground(new Duo(box(veil(accent, 0x33), 16, 0, 0), box(veil(dayAccent(), 0x29), 16, 0, 0), true));
        f.addView(statusLit, 0, new FrameLayout.LayoutParams(px(72), px(60), Gravity.CENTER));
        statusLight();
        return f;
    }

    private void statusLight() { if (statusLit != null) statusLit.setAlpha(homePage == MONITOR && !perfOn ? 1 : 0); }

    private void carStatus() {
        closeDrawer();
        small();
        stayPerformance();
        if (homePage == MONITOR) { showHomePage(beforeStatus, true); return; }
        beforeStatus = homePage;
        perfOn = false;   // it takes its place: never one on the other
        if (perfLit != null) perfLit.setAlpha(0);
        showHomePage(MONITOR, true);
    }

    private View gridButton() {
        GridLayout g = new GridLayout(this);
        g.setColumnCount(4);
        for (int i = 0; i < 8; i++) {
            View d = new View(this);
            d.setBackground(box(ACCENT, 1.5f, 0, 0));
            GridLayout.LayoutParams p = new GridLayout.LayoutParams();
            p.width = px(11); p.height = px(11);
            p.setMargins(px(1.5f), px(1.5f), px(1.5f), px(1.5f));
            g.addView(d, p);
        }
        FrameLayout f = new FrameLayout(this);
        f.addView(g, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
        f.setLayoutParams(new LinearLayout.LayoutParams(px(80), -1));
        f.setContentDescription("Toutes les applis");
        f.setOnClickListener(v -> { if (menuOpen()) closeDrawer(); else openDrawer(); });
        f.setOnLongClickListener(v -> { openSettings(); return true; });
        press(f, 12);
        return f;
    }

    /** The bars are the same picture as the pages, darker towards the edge of the screen (see Paper). */
    private void barLook(FrameLayout bar, int side) {
        boolean top = side == Gravity.TOP;
        bar.setBackground(ground(top ? getResources().getDisplayMetrics().heightPixels - px(88) : 0));
    }

    /** Empty bottom bar, ready to be drawn by the windows that lie over the map. */
    View foot() {
        FrameLayout f = new FrameLayout(this);
        barLook(f, Gravity.TOP);
        int w = getResources().getDisplayMetrics().widthPixels;
        f.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(px(88), View.MeasureSpec.EXACTLY));
        f.layout(0, 0, w, px(88));
        return f;
    }

    private View bottomBar() {
        FrameLayout bar = new FrameLayout(this) {
            /** Android drops a press when the window loses the focus: not one made on the copy, while an app goes by behind it. */
            @Override public void dispatchWindowFocusChanged(boolean f) { if (f || !footHeld) super.dispatchWindowFocusChanged(f); }
        };
        barLook(bar, Gravity.TOP);

        // Every button takes the full height of the bar: easy to hit while driving.
        LinearLayout r = row(this);
        r.setPadding(px(16), 0, px(20), 0);
        for (int i = 0; i < 4; i++) r.addView(slot("bot" + i, 48, 92));   // the driver's shortcuts on the left, the launcher's own buttons on the right
        r.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1));
        r.addView(separator(this));
        ViewGroup dials = (ViewGroup) barIcon(R.drawable.mo_perf, 52, "Performance", v -> performance(!perfOn));
        dials.setForeground(null);   // its light answers at once: a ripple had the whole bar drawn again on each picture of the page coming up
        perfLit = new View(this);
        perfLit.setBackground(new Duo(box(veil(accent, 0x33), 16, 0, 0), box(veil(dayAccent(), 0x29), 16, 0, 0), true));
        perfLit.setAlpha(perfOn ? 1 : 0);
        dials.addView(perfLit, 0, new FrameLayout.LayoutParams(px(76), px(54), Gravity.CENTER));   // below the strip of the car page that lies on the bar
        r.addView(dials);
        r.addView(barIcon(R.drawable.ms_volume_up_f, 56, "Volume", v -> volumeKey()));
        r.addView(barIcon(R.drawable.ms_view_carousel_f, 56, "Changer d'affichage d'accueil", v -> nextPage()));
        r.addView(separator(this));
        tempIcon = icon(this, R.drawable.ms_thermometer, ORANGE, 34);
        LinearLayout out = row(this);   // as wide as "-12°": the buttons do not move when the figure changes
        out.setGravity(Gravity.CENTER_VERTICAL | Gravity.END);
        out.setMinimumWidth(px(116));
        out.addView(tempIcon);
        temp = text(this, "--°", 42, INK, true);
        temp.setTypeface(montserrat(700));
        temp.setPadding(px(6), 0, 0, 0);
        out.addView(temp);
        r.addView(out, new LinearLayout.LayoutParams(-2, -1));
        showOutside();
        bar.addView(r, new FrameLayout.LayoutParams(-1, -1));

        FrameLayout home = new FrameLayout(this);   // on its own, at the exact centre of the screen
        View sq = new View(this);
        sq.setBackground(box(0, 10, ACCENT, 4));
        home.addView(sq, new FrameLayout.LayoutParams(px(52), px(52), Gravity.CENTER));
        home.setContentDescription("Accueil / menu des applis");
        home.setOnClickListener(v -> { if (menuOpen()) closeDrawer(); else openDrawer(); });
        home.setOnLongClickListener(v -> { openSettings(); return true; });
        press(home, 12);
        bar.addView(home, new FrameLayout.LayoutParams(px(130), -1, Gravity.CENTER_HORIZONTAL));
        return bar;
    }

    private View barIcon(int res, float size, String desc, View.OnClickListener l) {
        FrameLayout f = new FrameLayout(this);
        ImageView v = new ImageView(this);   // raised metal, never the colour of the theme
        v.setImageDrawable(Ui.metal(this, res, size));
        v.setScaleType(ImageView.ScaleType.CENTER);
        f.addView(v, new FrameLayout.LayoutParams(px(size * 1.4f), px(size * 1.4f), Gravity.CENTER));
        f.setContentDescription(desc);
        f.setOnClickListener(l);
        f.setLayoutParams(new LinearLayout.LayoutParams(px(92), -1));
        press(f, 12);
        return f;
    }

    // ---------------------------------------------------------------- home tiles

    /** Two home pages side by side: map and tiles, then the clock / weather / car page. Over them, « Conduite / État » (from the top) and the performance page (from the bottom). */
    private View home(boolean sheets) {
        HomePager pager = new HomePager(this);
        if (monitor != null) monitor.run(false);
        monitor = prefs.getInt("car_page", 0) == 0 && Cockpit.film(this) != null ? new Cockpit(this, tw.drive) : new Monitor(this, tw.drive);
        monitor.style = prefs.getInt("mon_style", Monitor.PLAIN);
        monitor.tile = prefs.getInt("mon_tile", Monitor.NEON);
        monitor.onState = tw::askState;
        monitor.onService = this::service;
        monitor.onTrip = this::trip;
        monitor.prepare();
        homePages = new View[]{homeTiles(), homeCar(), monitor};
        int at = perfOn && perf != null ? perf.page() : 0;   // the home screen drawn again under it: same page
        if (perf != null) perf.run(false);
        perf = new Performance(this, tw.drive);
        perf.at(at);
        perf.look = prefs.getInt("mon_dial", Dials.METAL);
        perf.style = monitor.style;
        perf.tile = monitor.tile;
        perf.order(prefs.getString("perf_gauges", Performance.ORDER));
        perf.host = new Performance.Host() {
            @Override public boolean open() { return perfOn; }
            @Override public void homeAt(float q) { MainActivity.this.homeAt(q); }
            @Override public void home() { if (perfOn) { homePage = CAR; dropPerformance(); pagesSettled.run(); } }
            @Override public void gauges(String order) { prefs.edit().putString("perf_gauges", order).apply(); }
            @Override public void full() { if (full) wide.swell(); else MainActivity.this.full(true); }
            @Override public void small() { MainActivity.this.small(); }
        };
        wide = new Performance(this, tw.drive);
        wide.look = perf.look;
        wide.style = perf.style;
        wide.tile = perf.tile;
        wide.host = perf.host;
        wideReady = false;
        if (Float.isNaN(heading) && prefs.contains("heading")) Performance.heading(prefs.getFloat("heading", 0));   // the last one, as on the compass tile
        monitor.setVisibility(homePage == MONITOR ? View.VISIBLE : View.INVISIBLE);
        perf.setVisibility(perfOn ? View.VISIBLE : View.INVISIBLE);   // laid out from the start: its gauges are painted ahead
        pager.addView(homePages[0], new FrameLayout.LayoutParams(-1, -1));
        dim = new View(this);
        dim.setBackgroundColor(0xFF000000);
        dim.setVisibility(View.INVISIBLE);
        if (!sheets) for (View v : new View[]{homePages[CAR], dim, monitor}) pager.addView(v, new FrameLayout.LayoutParams(-1, -1));
        if (!sheets) { perf.setBackground(ground(px(88))); pager.addView(perf, new FrameLayout.LayoutParams(-1, -1)); }
        homePager = pager;
        pager.post(() -> { showHomePage(homePage, false); if (perfOn && !paused) { if (carSheet != null) carSheet.show(true); runPerf(!tw.reversing); if (reopen) full(false); } reopen = false; });
        ui.removeCallbacks(readyWide);
        ui.postDelayed(readyWide, 6000);
        return pager;
    }

    private boolean wideReady, reopen;
    private final Runnable readyWide = this::readyWide;

    /** Its backgrounds and its gauges, painted while nothing else goes on. */
    private void readyWide() {
        if (wideReady || homePager == null || homePager.getHeight() == 0 || isDestroyed()) return;
        wideReady = true;
        Stage.ahead(this, !day);
        Stage.ahead(this, day);
        android.util.DisplayMetrics m = new android.util.DisplayMetrics();
        getWindowManager().getDefaultDisplay().getRealMetrics(m);
        int[] at = new int[2];
        homePager.getLocationOnScreen(at);
        int look = Paper.known(prefs.getInt("ground", Paper.FIRST));
        android.graphics.drawable.Drawable dark = prefs.getBoolean("bg_black", false) ? new android.graphics.drawable.ColorDrawable(0xFF000000) : new Paper(m.widthPixels, m.heightPixels, false, look);
        wide.whole(m.widthPixels, m.heightPixels, at[1], m.heightPixels - at[1] - homePager.getHeight(), (Ui.Duo) ground(0), new Duo(dark, new Paper(m.widthPixels, m.heightPixels, true, look), false));
        wide.warm();
        ui.removeCallbacks(rehearse);
        ui.postDelayed(rehearse, 1500);
    }

    /** The car page and « Performance » drawn once out of sight, when nothing moves. */
    private final Runnable rehearse = new Runnable() {
        @Override public void run() {
            if (isDestroyed() || rehearsed || monitor == null || perf == null) return;
            if (paused || touching || Turn.on() || tw.reversing || covered() || volumeOpen || popups.open()) { ui.postDelayed(this, 2000); return; }
            rehearsed = true;
            Ui.rehearse(monitor);
            ui.postDelayed(() -> { if (!isDestroyed() && !covered() && !touching) Ui.rehearse(perf); }, 700);
        }
    };
    private static boolean rehearsed;                        // once for the whole program

    /** The performance page over the whole screen, from where it is. */
    private void full(boolean slowly) {
        if (full || !perfOn || camera || volumeSheet == null || tw.reversing || gone() || perfAway != null || perf.getTranslationY() != 0 || perf.getTranslationX() != 0) return;
        readyWide();
        if (!wideReady) return;
        full = true;
        if (wide.getParent() != null) ((ViewGroup) wide.getParent()).removeView(wide);
        wide.setTranslationX(0);
        wide.take(perf);
        wide.grow(0, false);
        wide.grow(1, slowly);
        wideBox = new FrameLayout(this);
        wideBox.addView(wide, new FrameLayout.LayoutParams(-1, -1));
        android.util.DisplayMetrics m = new android.util.DisplayMetrics();
        getWindowManager().getDefaultDisplay().getRealMetrics(m);
        wideSheet = new Sheet(this, wideBox, true);
        wideSheet.place(new android.graphics.Rect(0, 0, m.widthPixels, m.heightPixels));
        wideSheet.show(true);
        runPerf(!paused || passing != null);
        volumeMoves();
        popups.moved();
    }

    /** The performance page has the whole screen: the volume and what the car says go in one band at the bottom, in the place of its tiles. */
    boolean whole() { return full; }

    boolean volumeLow;                    // other windows came after that of the volume: over them again before it shows

    /** At the top, or in the band. */
    private void volumePlace() {
        ui.removeCallbacks(volumeMove);
        volumeLate = false;
        if (volumeSheet == null) return;
        int left = panelLeft();
        boolean frozen = volumeFrozen;
        volumeGone();
        android.util.DisplayMetrics m = new android.util.DisplayMetrics();
        getWindowManager().getDefaultDisplay().getRealMetrics(m);
        float k = Math.min(m.widthPixels / 1280f, m.heightPixels / 720f), x = (m.widthPixels - 1280 * k) / 2, y = (m.heightPixels - 720 * k) / 2;
        volumeBar.round(full ? Popup.BAND_R * k : 0);
        volumeSheet.place(full ? new android.graphics.Rect(Math.round(x + (Popup.BAND_X - 3) * k), Math.round(y + (Popup.BAND_Y - 3) * k), Math.round(x + (1283 - Popup.BAND_X) * k), Math.round(y + (Popup.BAND_Y + Popup.BAND_H + 3) * k))   // 3 more: the red line of an open door showed around it
               
                : new android.graphics.Rect(0, 0, getResources().getDisplayMetrics().widthPixels, px(88)));
        if (full) volumeLow = true;
        if (left < 100 || gone() || camera || paused) return;
        if (frozen) freeze();
        showVolume(tw.level, tw.muted, tw.levels, left);   // it goes on in its new place: the unit's own panel is still open under it
    }

    private boolean volumeLate;                              // its window still has the size of the other screen
    private final Runnable volumeMove = this::volumePlace;
    /** Closed, its window takes its new size once the page has finished growing: in the same picture it made the page start late. */
    private void volumeMoves() {
        if (volumeOpen || volumeFrozen || panelLeft() >= 100) { volumePlace(); return; }
        volumeLate = true;
        ui.removeCallbacks(volumeMove);
        ui.postDelayed(volumeMove, 700);
    }

    /** The page and its bars again. The page is drawn before the large one goes. */
    private void small() {
        if (!full) return;
        boolean goesOn = perfOn && !gone() && !tw.reversing;
        full = false;
        wide.run(false);
        perf.take(wide);
        if (goesOn) perf.run(true);
        Sheet s = wideSheet;
        wideSheet = null;
        wideBox = null;
        if (goesOn) ui.postDelayed(s::remove, 60); else s.remove();
        volumeMoves();
        popups.moved();
    }

    /** Only the one that is seen works. */
    private void runPerf(boolean on) { perf.run(on && !full); if (full) wide.run(on); }

    /** On screen, even if only for a part. */
    private boolean perfUp() { return perf != null && perf.getVisibility() == View.VISIBLE; }

    /** Button of the bottom bar: the page comes up from it over the home page, which stays as it was, or takes the place of « Conduite / État ». Closed, it always gives back the home page. */
    private void performance(boolean on) {
        if (on == perfOn || perf == null || on && (gone() || homePager.getHeight() == 0)) return;
        closeDrawer();
        small();
        stayPerformance();
        if (on) Paper.ahead(day);   // the picture of the whole screen as well: a double tap may follow
        perfOn = on;
        perfLit.setAlpha(on ? 1 : 0);   // at once: a fade would have a second window drawn sixty times a second
        showHomePage(under(homePage), true);
    }

    /** A page may already be on its way, or under a finger: it settles by itself at its end, not halfway. */
    private final Runnable afterPerf = new Runnable() {
        @Override public void run() {
            ui.removeCallbacks(this);
            if (touching) ui.postDelayed(this, 200);
            else if (homePages[CAR].getTranslationX() == pageAt(CAR, -under(homePage) * homePager.getWidth()) && (homePage == MONITOR ? monitor.getTranslationY() == 0 : !statusUp())
                    && (perfOn ? perf.getTranslationY() == 0 && perf.getTranslationX() == 0 : !perfUp())) pagesSettled.run();
        }
    };

    /** Button of the bottom bar: from one home page to the other. « Conduite » and « État » only open with their own button. */
    private void nextPage() {
        closeDrawer();
        if (!perfOn) { showHomePage(homePage == CAR ? TILES : CAR, true); return; }
        if (perfAway != null || homePager.getWidth() == 0) return;
        perf.animate().cancel();   // still coming up
        perf.setTranslationY(0);
        perfAway = android.animation.ValueAnimator.ofFloat(0, 1);   // the same way as with the finger
        perfAway.setDuration(280).setInterpolator(new android.view.animation.DecelerateInterpolator(1.5f));
        perfAway.addUpdateListener(v -> homeAt((float) v.getAnimatedValue()));
        perfAway.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(android.animation.Animator v) { if (perfAway == v) { perfAway = null; perf.host.home(); } }
        });
        perfAway.start();
    }

    private void stayPerformance() {
        android.animation.ValueAnimator v = perfAway;
        perfAway = null;
        if (v != null) v.cancel();
    }

    /** At once: another app opens, or the finger has brought the home page back. */
    private void dropPerformance() {
        stayPerformance();
        if (!perfUp()) return;
        perfOn = false;
        small();
        statusLight();
        perf.animate().cancel();
        perfLit.setAlpha(0);
        place(homePage);
        perf.run(false);
        perf.setVisibility(View.INVISIBLE);
        perf.setTranslationX(0);
        topAt(homePage);
    }

    /** From the performance page, the finger brings back the page with the car: 0 = not at all, 1 = there. */
    private void homeAt(float q) {
        if (!perfOn) return;
        float w = homePager.getWidth();
        if (q > 0) {
            for (View v : homePages) v.animate().cancel();
            homePages[TILES].setTranslationX(pageAt(TILES, -w));
            homePages[CAR].setTranslationX((q - 1) * w);
            monitor.setVisibility(View.INVISIBLE);
            dim.setVisibility(View.INVISIBLE);
        }
        perf.setTranslationX(q * w);
        if (full) wide.setTranslationX(q * wideBox.getWidth());
        perfLit.setAlpha(1 - q);
        topAt(1);
    }

    /** Page seen, or lying under « Conduite / État ». */
    private int under(int page) { return page == MONITOR ? beforeStatus : page; }

    /** « Conduite / État » on screen, even if only for a part. */
    private boolean statusUp() { return monitor != null && monitor.getVisibility() == View.VISIBLE; }

    /** Something lies over the home page: performance or « Conduite / État ». */
    private boolean covered() { return perfUp() || statusUp(); }

    /** Everything where it belongs, without a movement. */
    private void place(int page) {
        for (int i = TILES; i <= CAR; i++) homePages[i].setTranslationX(pageAt(i, -under(page) * homePager.getWidth()));
        monitor.setTranslationY(0);
        monitor.setVisibility(page == MONITOR ? View.VISIBLE : View.INVISIBLE);
        dim.setVisibility(View.INVISIBLE);
    }

    private View dim;   // the home page fades to dark as something comes over it

    /**
     * Tiles and car lie side by side. Over them, one at a time, « Conduite / État » comes down from the top bar and the performance page up from the bottom one.
     * From one to the other they move as one piece, edge against edge; what leaves always goes back where it came from.
     */
    private void showHomePage(int target, boolean animate) {
        ui.removeCallbacks(showNavRunnable);
        boolean status = target == MONITOR, sUp = statusUp(), pUp = perfUp();
        boolean sRests = sUp && monitor.getTranslationY() == 0, pRests = pUp && perf.getTranslationY() == 0;
        boolean sRides = animate && (status ? !sRests : sUp), pRides = animate && (perfOn ? !pRests : pUp), swap = sRides && pRides;
        homePage = target;
        statusLight();
        monitor.setEnabled(status);   // on its way up, it lets the finger through
        if (carSheet != null && !gone() && (animate || target != TILES)) carSheet.show(true);
        else if (carSheet == null && animate && (status || perfOn)) hideNav();
        for (View v : homePages) { v.animate().cancel(); v.animate().setUpdateListener(null).withEndAction(null); }
        ui.removeCallbacks(pagesSettled);
        if (sRides) monitor.run(monitor.lively() && !gone() && !tw.reversing);   // a car that waits for the page to land looks frozen; the old page is one picture to move
        else monitor.run(status && !gone() && !tw.reversing);
        if (!animate) { place(target); ui.post(pagesSettled); return; }
        float h = monitor.getHeight(), far = swap ? h : h + px(8);
        if (sRests || pRests) for (int i = TILES; i <= CAR; i++) homePages[i].setTranslationX(pageAt(i, -under(target) * homePager.getWidth()));   // hidden: already the right page
        for (int i = TILES; i <= CAR; i++) homePages[i].animate().translationX(pageAt(i, -under(target) * homePager.getWidth())).setDuration(220).setInterpolator(new android.view.animation.DecelerateInterpolator());
        // the top bar moves on the same frames as the page
        if (!sRides && !pRides) { homePages[CAR].animate().setUpdateListener(v -> topFollowsPages()).withEndAction(pagesSettled); return; }
        if (sRides && !sUp) { monitor.setTranslationY(-far); monitor.setVisibility(View.VISIBLE); monitor.rise(); }
        if (sRides) ride(monitor, status, -far, swap, this::statusMoved);
        if (!pRides) return;
        perf.animate().cancel();
        perf.run(false);
        perf.setTranslationX(0);
        if (!pUp) { perf.setTranslationY(far); perf.setVisibility(View.VISIBLE); perf.rise(); perf.first(); }
        if (perfOn) perf.now();
        ride(perf, perfOn, far, swap, this::perfMoved);
    }

    /** Comes quickly and lands softly; leaves, or changes place with the other one, softly at both ends. */
    private void ride(View v, boolean in, float away, boolean swap, Runnable end) {
        android.view.ViewPropertyAnimator a = v.animate().translationY(in ? 0 : away).setDuration(swap ? 480 : in ? 420 : 400)
                .setInterpolator(in && !swap ? new android.view.animation.DecelerateInterpolator(1.5f) : new android.view.animation.PathInterpolator(.4f, 0, .2f, 1))
                .setUpdateListener(x -> { topFollowsPages(); dimFollows(); }).withEndAction(end);
        if (v != monitor || !monitor.lively()) a.withLayer();   // one picture to move; a page that goes on moving would be painted twice
        a.start();
    }

    /** How much of the home page lies under one of them, or both: 0 to 1. */
    private float coveredBy() {
        float h = Math.max(1, monitor.getHeight());
        return Math.min(1, (statusUp() ? Math.max(0, 1 + monitor.getTranslationY() / h) : 0) + (perfUp() ? Math.max(0, 1 - perf.getTranslationY() / h) : 0));
    }

    private void dimFollows() {
        float p = coveredBy();
        dim.setAlpha(p * (.6f - .25f * light));
        dim.setVisibility(p > 0 ? View.VISIBLE : View.INVISIBLE);
    }

    private void statusMoved() {
        if (homePage == MONITOR) monitor.run(!gone() && !perfUp() && !tw.reversing);
        else { monitor.run(false); monitor.setVisibility(View.INVISIBLE); }
        dimFollows();
        afterPerf.run();
    }

    private void perfMoved() {
        if (perfOn) runPerf(!gone() && !tw.reversing);
        else perf.setVisibility(View.INVISIBLE);
        if (homePage == MONITOR && monitor.getTranslationY() == 0) monitor.run(!gone() && !perfUp() && !tw.reversing);   // whichever of the two ends last
        dimFollows();
        afterPerf.run();
    }

    /** Place of a page when the pair is shifted by "at". With sheets, the map page stays put and the car page slides over it. */
    private float pageAt(int i, float at) { return i == 0 && carSheet != null ? 0 : at + i * homePager.getWidth(); }

    private final Runnable pagesSettled = () -> {
        Flow.stop();
        topAt(perfOn ? 1 : homePage);
        monitor.run(homePage == MONITOR && !gone() && !perfUp() && !tw.reversing);
        if (volumeFrozen) hold(true); else shootSoon(350);
        if (carSheet != null) {
            if (homePage == 0 && !paused && !covered()) carSheet.standBy();
            if (!nav.shown) showNav(false);
        } else if (homePage != 0 || covered()) hideNav();
        else showNav(false);
    };

    /**
     * Watches every gesture on the home screen, before the tiles see it: a clear horizontal swipe
     * changes page even when a tile or an Android widget keeps the touch for itself.
     */
    private class HomePager extends FrameLayout {
        private float downX, downY, base;   // base: where the pages were when the finger took them
        private boolean swiped, over, tabs, locked;   // locked: « Conduite » and « État » are left with a button, the finger does not move them; over: the finger is on the performance page; tabs: it goes from « Conduite » to « État » or back
        private float tabX;
        private int finger;
        private android.view.VelocityTracker vt;
        private final int slop = ViewConfiguration.get(MainActivity.this).getScaledTouchSlop() * 2;
        HomePager(Context c) { super(c); }
        private void claim(MotionEvent e) {
            float dx = e.getX() - downX, dy = e.getY() - downY;
            if (Math.abs(dx) <= slop || Math.abs(dx) <= 1.5f * Math.abs(dy)) return;
            swiped = true;
            tabs = homePage == MONITOR && monitor.getTranslationY() == 0 && monitor.take(dx);
            if (tabs) {
                tabX = Math.abs(dx) < px(40) ? e.getX() : downX;   // without a jump; a quick one has already gone far
                stopTap(e);
                return;
            }
            locked = homePage == MONITOR;
            if (locked) { stopTap(e); return; }
            ui.removeCallbacks(pagesSettled);
            homePages[TILES].animate().cancel(); homePages[CAR].animate().cancel();   // a new swipe takes over the one still sliding, from where it is; « Conduite / État » goes on leaving
            base = homePages[1].getTranslationX() - homePager.getWidth();
            Flow.start();
            if (carSheet != null) carSheet.show(true);
            stopTap(e);
        }
        private void stopTap(MotionEvent e) {
            MotionEvent cancel = MotionEvent.obtain(e);
            cancel.setAction(MotionEvent.ACTION_CANCEL);
            super.dispatchTouchEvent(cancel);
            cancel.recycle();
        }
        // As soon as the finger clearly goes sideways the home screen owns the gesture: the tile under it
        // gets a cancel (no tap, no long-press menu), and the page is chosen on release, so slow swipes work too.
        @Override public boolean dispatchTouchEvent(MotionEvent e) {
            boolean first = e.getActionMasked() == MotionEvent.ACTION_DOWN;
            touchedAt = SystemClock.elapsedRealtime();
            if (first) over = perfOn && perfUp();   // on its way down, it lets the finger through
            if (over && !first) {   // that page reads its own gestures
                if (e.getActionMasked() == MotionEvent.ACTION_UP || e.getActionMasked() == MotionEvent.ACTION_CANCEL) touching = false;
                return super.dispatchTouchEvent(e);
            }
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    downX = e.getX(); downY = e.getY(); swiped = tabs = locked = false; finger = e.getPointerId(0);
                    touching = true;
                    Turn.stop();   // the pages may move: no picture may stay over them
                    barBack();   // the pages get the finger: no panel is in front
                    if (tw.reversing) { tw.reversing = false; onReverse(false); }   // nor the camera: its end was missed
                    if (vt != null) vt.recycle();
                    vt = android.view.VelocityTracker.obtain();
                    break;
                case MotionEvent.ACTION_MOVE:
                    if (e.findPointerIndex(finger) != 0) break;   // the first finger left: the page stays where it is
                    float dx = e.getX() - downX;
                    if (!swiped) claim(e);
                    if (tabs) monitor.drag((e.getX() - tabX) / getWidth());
                    else if (swiped && !locked) {
                        float at = Math.max(-CAR * getWidth(), Math.min(0, base + dx));   // page follows the finger, never past the tiles nor the car
                        for (int i = TILES; i <= CAR; i++) homePages[i].setTranslationX(pageAt(i, at));
                        topFollowsPages();
                    }
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    touching = false;
                    if (!swiped && e.getActionMasked() == MotionEvent.ACTION_UP) claim(e);   // flick too quick to send any move: not a tap
                    if (swiped && !locked) {
                        float d = e.getX() - downX, v = 0;
                        if (vt != null) { vt.addMovement(e); vt.computeCurrentVelocity(1000); v = vt.getXVelocity(); }
                        boolean fling = Math.abs(v) > 350 && Math.signum(v) == Math.signum(d);
                        if (tabs) { boolean up = e.getActionMasked() == MotionEvent.ACTION_UP && e.getPointerId(0) == finger; if (up) monitor.drag((e.getX() - tabX) / getWidth()); monitor.drop(up && fling ? d < 0 ? 1 : -1 : 0); break; }
                        if (e.getPointerId(0) != finger || e.getActionMasked() == MotionEvent.ACTION_CANCEL) { d = homePage - (1 - homePages[1].getTranslationX() / getWidth()); d = d > .5f ? getWidth() : d < -.5f ? -getWidth() : 0; v = 0; }   // the nearest page
                        int target = homePage + (d < -getWidth() / 10f || fling && d < 0 ? 1 : d > getWidth() / 10f || fling && d > 0 ? -1 : 0);
                        showHomePage(Math.max(0, Math.min(CAR, target)), true);
                    }
                    break;
            }
            if (vt != null) vt.addMovement(e);
            boolean handled = swiped || super.dispatchTouchEvent(e);
            // Always keep the gesture: on empty parts of the car page nobody takes the touch-down,
            // and Android would then stop sending the move events here (the swipe "sometimes" failed).
            return handled || e.getActionMasked() == MotionEvent.ACTION_DOWN;
        }
        @Override protected void onSizeChanged(int w, int h, int ow, int oh) { super.onSizeChanged(w, h, ow, oh); if (this == homePager) post(() -> { if (!touching) showHomePage(homePage, false); }); }
    }

    /** Page 2: big clock, date, weather and the car, like the MIB4 vehicle screen. */
    private View homeCar() {
        FrameLayout f = new FrameLayout(this);
        // Night only: glow of the colour chosen behind the car, on that of the page.
        View glow = new View(this) {
            @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
                GradientDrawable g = new GradientDrawable();
                g.setGradientType(GradientDrawable.RADIAL_GRADIENT);
                g.setColors(new int[]{Ui.glow(Ui.air(accent), .10f), Ui.glow(Ui.air(accent), .045f), Ui.air(accent) & 0xFFFFFF});
                g.setGradientCenter(0.72f, 0.68f);
                g.setGradientRadius(Math.max(w, h) * 0.62f);
                setBackground(g);
            }
        };
        FrameLayout.LayoutParams gp = new FrameLayout.LayoutParams(-1, -1);
        gp.setMargins(px(-28), px(-6), px(-24), px(-10));   // over the margins of the page too: no edge
        f.setClipToPadding(false);
        f.addView(glow, gp);
        boolean black = prefs.getBoolean("bg_black", false);
        live(glow, o -> ((View) o).setAlpha(black ? 0 : 1 - light));
        ImageView car = new ImageView(this);
        car.setImageResource(R.drawable.cc_car);
        ((android.graphics.drawable.BitmapDrawable) car.getDrawable()).setMipMap(true);   // shown smaller than it is: smooth rims
        car.setAdjustViewBounds(true);
        car.setContentDescription("Volkswagen Passat CC");
        // Car, with the optional title centred over it (same box = same centre, like the mockup).
        LinearLayout carBox = col(this);
        carBox.setGravity(Gravity.CENTER_HORIZONTAL);
        String title = prefs.getString("car_title", Ui.TITLE).trim();
        boolean withTitle = prefs.getBoolean("car_title_on", true) && !title.isEmpty();
        if (withTitle) {
            TextView tt = new TextView(this);
            tt.setText(title);
            ink(tt, INK);
            tt.setTypeface(Ui.sarabun(this, 500));
            tt.setIncludeFontPadding(false);
            tt.setLetterSpacing(0.02f);
            tt.setMaxLines(1);
            tt.setGravity(Gravity.CENTER);
            tt.setPadding(px(122), 0, 0, 0);   // centred over the roof, which is right of the middle of the car
            // 54 px when it fits; longer texts ("Have a good drive") shrink to stay on one line over the car
            tt.setAutoSizeTextTypeUniformWithConfiguration(px(28), px(54), 1, android.util.TypedValue.COMPLEX_UNIT_PX);
            LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-1, px(72));
            tp.topMargin = px(18);
            carBox.addView(tt, tp);
        }
        LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(-1, -2);
        ip.topMargin = withTitle ? px(70) : 0;
        carBox.addView(car, ip);
        FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(px(700), -2, Gravity.END | Gravity.CENTER_VERTICAL);
        cp.topMargin = withTitle ? px(-3) : px(110);
        cp.rightMargin = px(42);   // as far from the date and weather as from the edge of the screen
        for (boolean over : new boolean[]{false, true}) {   // light, shadow and reflection under the car; its headlights over it
            View v = new View(this) {
                @Override protected void onDraw(Canvas c) {
                    if (car.getWidth() == 0) return;
                    float k = car.getWidth() / (float) Stage.CAR;
                    c.translate(carBox.getLeft() + car.getLeft() - getLeft(), carBox.getTop() + car.getTop() - getTop());
                    c.scale(k, k);
                    if (over) Stage.lamps(c, light); else Stage.behind(MainActivity.this, c, accent, dayAccent(), light);
                }
            };
            car.addOnLayoutChangeListener((o, l, t, r, b, ol, ot, or, ob) -> v.invalidate());
            live(v, o -> ((View) o).invalidate());
            FrameLayout.LayoutParams vp = new FrameLayout.LayoutParams(-1, -1);
            vp.setMargins(px(-28), px(-6), px(-24), px(-10));
            f.addView(v, vp);
            if (!over) f.addView(carBox, cp);
        }
        LinearLayout c = col(this);
        c.setGravity(Gravity.CENTER_VERTICAL);
        c.setPadding(px(20), 0, 0, 0);
        bigClock = text(this, "", 150, INK, false);
        bigClock.setTypeface(Ui.sarabun(this, 600));
        bigClock.setLetterSpacing(-0.02f);
        bigClock.setIncludeFontPadding(false);
        bigClock.setGravity(Gravity.CENTER_HORIZONTAL);   // clock and date share the same centre, whatever their widths
        c.setClipToPadding(false);
        bigClock.setEllipsize(null);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(px(440), -2);   // "00:00" is wider than the date: room on both sides
        bp.setMargins(px(-20), px(-8), px(-20), px(-6));   // this font has taller lines: same places as before
        c.addView(bigClock, bp);
        bigDate = text(this, "", 26, SOFT, false);
        bigDate.setTypeface(Ui.sarabun(this, 600));
        inkBold(bigDate, SOFT, .02f);
        bigDate.setSingleLine(true);   // updateClock makes it as wide as the clock
        bigDate.setGravity(Gravity.CENTER_HORIZONTAL);
        c.addView(bigDate, new LinearLayout.LayoutParams(px(400), -2));
        View rule = new View(this);
        rule.setBackground(new Duo(new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, new int[]{accent, veil(accent, 0)}),
                new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, new int[]{0xFF1F3542, 0x001F3542}), true));
        live(rule, o -> ((View) o).setScaleY(.6f + .4f * light));
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(px(400), px(2.5f));
        rp.setMargins(0, px(10), 0, px(10));
        c.addView(rule, rp);
        LinearLayout w = row(this);
        w.setGravity(Gravity.CENTER_VERTICAL);
        p2Icon = icon(this, R.drawable.ms_cloud_f, FOG, 54);
        w.addView(p2Icon);
        p2Temp = text(this, "–", 57, INK, false);   // everything here in the font of the clock and the date
        p2Temp.setTypeface(Ui.sarabun(this, 700));
        p2Temp.setPadding(px(10), 0, px(16), 0);
        p2Temp.setTranslationY(px(-4));   // its figures sit low in their line: level with the icon
        w.addView(p2Temp);
        LinearLayout wd = col(this);
        p2Desc = text(this, "", 24, INK, false);
        p2Desc.setTypeface(Ui.sarabun(this, 600));
        inkBold(p2Desc, INK, .02f);
        p2Desc.setSingleLine(false);   // a single-line text is cut instead of shrinking
        p2Desc.setMaxLines(1);
        p2Desc.setEllipsize(null);
        p2Desc.setAutoSizeTextTypeUniformWithConfiguration(px(14), px(24), 1, android.util.TypedValue.COMPLEX_UNIT_PX);
        p2City = text(this, "", 19, SOFT, false);
        p2City.setTypeface(Ui.sarabun(this, 500));
        inkBold(p2City, SOFT, .035f);
        wd.addView(p2Desc, new LinearLayout.LayoutParams(-1, px(33)));
        wd.addView(p2City);
        w.addView(wd, new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout.LayoutParams wp = new LinearLayout.LayoutParams(px(450), -2);
        wp.setMargins(0, px(-3), 0, px(-5));
        c.addView(w, wp);   // room for "Partiellement nuageux" on one line, never into the car
        LinearLayout st = row(this);
        st.setGravity(Gravity.CENTER_VERTICAL);
        st.setPadding(0, px(9), 0, 0);
        p2Hi = stat(st, R.drawable.arrow_up_bold, CAR_HI);
        st.addView(new View(this), weight(1));   // spread out to end under the clock and the date
        p2Lo = stat(st, R.drawable.arrow_down_bold, CAR_LO);
        st.addView(new View(this), weight(1));
        statSep(st);
        st.addView(new View(this), weight(1));   // same room on both sides of each line
        p2Wind = stat(st, R.drawable.ms_air_f, CAR_LO);
        st.addView(new View(this), weight(1));
        statSep(st);
        st.addView(new View(this), weight(1));
        p2Hum = stat(st, R.drawable.ms_humidity_percentage_f, CAR_LO);
        c.addView(st, new LinearLayout.LayoutParams(px(400), -2));
        f.addView(c, new FrameLayout.LayoutParams(px(560), -1, Gravity.START));
        // only the weather lines open the weather app; the car, the clock and empty space do nothing
        View.OnClickListener openWeather = v -> { if (!open(Apps.slot(this, "weather"))) chooseFor("weather"); };
        w.setOnClickListener(openWeather);
        st.setOnClickListener(openWeather);
        press(w, 12);
        press(st, 12);
        return f;
    }

    private TextView stat(LinearLayout parent, int icon, int color) {
        parent.addView(icon(this, icon, color, 21));
        TextView t = text(this, "–", 24, INK, false);
        t.setTypeface(Ui.sarabun(this, 600));
        t.setTranslationY(px(-1.5f));
        inkBold(t, INK, .02f);
        t.setPadding(px(4), 0, 0, 0);
        parent.addView(t);
        return t;
    }

    private void statSep(LinearLayout parent) {
        View v = new View(this);
        v.setBackground(box(STAT, 0, 0, 0));
        live(v, o -> ((View) o).setScaleX(.4f + .6f * light));
        parent.addView(v, new LinearLayout.LayoutParams(px(2.5f), px(22)));
    }

    private View homeTiles() {
        LinearLayout r = row(this);
        r.setGravity(Gravity.TOP);
        r.addView(widgetOr("nav", mapTile()), new LinearLayout.LayoutParams(px(760), -1));
        r.addView(gap(this, 16));
        LinearLayout right = col(this);
        LinearLayout top = row(this);
        top.addView(widgetOr("weather", weatherTile()), weight(1));
        top.addView(gap(this, 14));
        top.addView(widgetOr("speed", speedTile()), weight(1));
        View player = widgetOr("media", mediaTile());
        mediaTop = prefs.getBoolean("media_top", false);   // the player above weather and compass: same sizes, only the order changes
        tilesRow = mediaTop ? player : top;
        if (mediaTop) right.addView(player, new LinearLayout.LayoutParams(-1, px(290)));
        else right.addView(top, new LinearLayout.LayoutParams(-1, 0, 1));
        right.addView(gap(this, 14));
        if (mediaTop) right.addView(top, new LinearLayout.LayoutParams(-1, 0, 1));
        else right.addView(player, new LinearLayout.LayoutParams(-1, px(290)));
        r.addView(right, new LinearLayout.LayoutParams(0, -1, 1));
        return r;
    }

    private View mapTile() {
        FrameLayout f = new FrameLayout(this);
        f.setBackground(navWindowOn() ? box(MAP_BOX, 10, 0, 0) : box(0xFF152A34, 0xFFDFE9E4, 10));
        f.setClipToOutline(true);
        mapTileView = f;
        Apps.AppInfo nav = Apps.slot(this, "nav");
        String name = nav == null ? "la navigation" : nav.label;
        if (navWindowOn()) {
            // Window mode: the nav app itself (live map) covers the whole tile. Full screen: its icon in the apps menu.
            FrameLayout area = new FrameLayout(this);
            TextView wait = text(this, nav == null ? "Appui long : choisir l'appli GPS" : "Ouverture de " + name + "…", 22, WAIT, false);
            LinearLayout loading = col(this);   // seen only while the live map is not there: never a picture of the screen
            loading.setGravity(Gravity.CENTER);
            if (nav != null) {
                ImageView logo = new ImageView(this);
                logo.setImageDrawable(nav.fresh());
                loading.addView(logo, lp(120, 120));
                loading.addView(gap(this, 18));
            }
            loading.addView(wait, new LinearLayout.LayoutParams(-2, -2));
            area.addView(loading, new FrameLayout.LayoutParams(-1, -1));
            area.setOnClickListener(v -> { if (Apps.slot(this, "nav") == null) chooseFor("nav"); else showNav(true); });
            area.setOnLongClickListener(v -> { tileMenu("nav"); return true; });
            navArea = area;
            waitText = wait;
            f.addView(area, new FrameLayout.LayoutParams(-1, -1));
            return f;
        }
        navArea = null;
        MapPreview map = new MapPreview(this);
        map.setOnClickListener(v -> { if (!open(Apps.slot(this, "nav"))) chooseFor("nav"); });
        map.setOnLongClickListener(v -> { tileMenu("nav"); return true; });
        f.addView(map, new FrameLayout.LayoutParams(-1, -1));
        LinearLayout cards = row(this);
        cards.addView(destCard("home", "Domicile", R.drawable.ms_home_f), weight(1));
        cards.addView(gap(this, 14));
        cards.addView(destCard("work", "Travail", R.drawable.ms_work_f), weight(1));
        FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(-1, px(90), Gravity.TOP);
        cp.setMargins(px(24), px(20), px(24), 0);
        f.addView(cards, cp);

        LinearLayout pill = row(this);
        pill.setBackground(box(0xFF0B151C, 0xFFF7F7F8, 28));
        pill.setElevation(px(3));
        pill.setPadding(px(22), 0, px(22), 0);
        pill.addView(icon(this, R.drawable.ms_navigation_f, ACCENT, 26));
        TextView t = text(this, "Ouvrir " + name, 20, INK, false);
        t.setTypeface(montserrat(700));
        t.setPadding(px(12), 0, 0, 0);
        pill.addView(t);
        pill.setOnClickListener(v -> { if (!open(Apps.slot(this, "nav"))) chooseFor("nav"); });
        pill.setOnLongClickListener(v -> { tileMenu("nav"); return true; });
        press(pill, 28);
        FrameLayout.LayoutParams pp = new FrameLayout.LayoutParams(-2, px(56), Gravity.BOTTOM | Gravity.START);
        pp.setMargins(px(24), 0, 0, px(24));
        f.addView(pill, pp);

        FrameLayout search = roundButton(this, R.drawable.ms_search, INK, 0, 0, 64, "Rechercher une adresse");
        search.setBackground(box(0xFF0B151C, 0xFFF7F7F8, 32));
        search.setOnClickListener(v -> askAddress("Rechercher une destination", "", this::navigateTo));
        FrameLayout.LayoutParams sp = new FrameLayout.LayoutParams(px(64), px(64), Gravity.BOTTOM | Gravity.END);
        sp.setMargins(0, 0, px(24), px(24));
        f.addView(search, sp);
        return f;
    }

    private View destCard(String key, String title, int ic) {
        LinearLayout c = row(this);
        c.setBackground(box(0xFF0B151C, 0xFFF7F7F8, 14));
        c.setElevation(px(3));
        c.setPadding(px(18), 0, px(14), 0);
        FrameLayout circ = new FrameLayout(this);
        circ.setBackground(circle(ACCENT, 0, 0));
        ImageView sign = icon(this, ic, WHITE, 30);
        live(sign, o -> ((ImageView) o).setColorFilter(blend(0xFF04222B, WHITE)));
        circ.addView(sign, new FrameLayout.LayoutParams(px(30), px(30), Gravity.CENTER));
        c.addView(circ, lp(52, 52));
        LinearLayout tx = col(this);
        tx.setPadding(px(16), 0, 0, 0);
        TextView place = text(this, title, 22, INK, false);
        place.setTypeface(montserrat(700));
        tx.addView(place);
        String addr = prefs.getString("addr_" + key, "");
        TextView where = text(this, addr.isEmpty() ? "Définir l'adresse" : addr, 18, SOFT, false);
        where.setTypeface(montserrat(600));
        where.setPadding(0, px(4), 0, 0);
        tx.addView(where);
        c.addView(tx, new LinearLayout.LayoutParams(0, -2, 1));
        c.setOnClickListener(v -> {
            String a = prefs.getString("addr_" + key, "");
            if (a.isEmpty()) editAddress(key, title); else navigateTo(a);
        });
        c.setOnLongClickListener(v -> { editAddress(key, title); return true; });
        press(c, 14);
        return c;
    }

    private void editAddress(String key, String title) {
        askAddress("Adresse " + title, prefs.getString("addr_" + key, ""), s -> {
            prefs.edit().putString("addr_" + key, s).apply();
            rebuild();
        });
    }

    interface Text { void on(String s); }

    private void askAddress(String title, String current, Text cb) {
        Ui.Dlg d = new Ui.Dlg(this, title);
        d.field(current, "Adresse ou nom du lieu", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_POSTAL_ADDRESS)
                .key("Annuler", null).mainKey("OK", () -> cb.on(d.typed())).show();
    }

    private void navigateTo(String address) {
        if (address.isEmpty()) return;
        Apps.AppInfo nav = Apps.slot(this, "nav");
        String pkg = nav == null ? null : nav.cn.getPackageName();
        String q = URLEncoder.encode(address);
        Uri uri = "com.google.android.apps.maps".equals(pkg) ? Uri.parse("google.navigation:q=" + q)
                : "com.waze".equals(pkg) ? Uri.parse("https://waze.com/ul?q=" + q + "&navigate=yes")
                : Uri.parse("geo:0,0?q=" + q);
        Intent i = new Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        if (pkg != null) i.setPackage(pkg);
        android.graphics.Rect r = navWindowOn() && freeformSupported() ? navRect() : null;
        if (r != null && pkg != null && getPackageManager().resolveActivity(i, 0) != null) {
            navLaunchAt = SystemClock.elapsedRealtime();
            this.nav.show(pkg, i, r, true);
            return;
        }
        try { startActivity(i); } catch (Exception e) {
            try { startActivity(i.setPackage(null)); } catch (Exception e2) { toast(this, "Aucune appli de navigation trouvée"); }
        }
    }

    private LinearLayout tileBox(String slotId) {
        LinearLayout t = col(this);
        tile(t);
        t.setPadding(px(18), px(16), px(18), px(16));
        t.setOnClickListener(v -> { if (!open(slotId.equals("media") ? playingApp() : Apps.slot(this, slotId))) chooseFor(slotId); });
        t.setOnLongClickListener(v -> { tileMenu(slotId); return true; });
        press(t, 14);
        return t;
    }

    /** App of the source shown in the music tile, else the app chosen for the tile. */
    private Apps.AppInfo playingApp() {
        if (cur != null && cur.pkg.equals(Tw.PKG_RADIO)) return Apps.slot(this, "radio");
        if (cur != null && cur.pkg.equals(Tw.PKG_BT)) return Apps.slot(this, "bt");
        if (cur != null) for (Apps.AppInfo x : Apps.all(this)) if (x.cn.getPackageName().equals(cur.pkg)) return x;
        return Apps.slot(this, "media");
    }

    /** Compass tile: large rotating rose under a fixed marker; heading and altitude side by side below. */
    private View speedTile() {
        LinearLayout t = tileBox("speed");
        t.setClipToPadding(false);   // the line at the bottom goes over the side margins
        t.addView(tileHeader(text(this, "Boussole", 20, 0xFFD8DADD, false), "speed"));
        compass = new CompassView(this, montserrat(800));
        live(compass, o -> ((View) o).invalidate());
        LinearLayout.LayoutParams dial = new LinearLayout.LayoutParams(-1, 0, 1);
        dial.setMargins(0, px(7), 0, px(5));   // clear of the title and of the line below
        t.addView(compass, dial);
        LinearLayout line = row(this);   // two equal halves: the rule stays under the middle of the dial
        line.setGravity(Gravity.CENTER_VERTICAL);
        compassText = text(this, "– · –°", 24, INK, true);
        shrinks(compassText, 24);
        compassText.setGravity(Gravity.CENTER);
        line.addView(compassText, new LinearLayout.LayoutParams(0, -1, 1));
        line.addView(separator(this));
        LinearLayout alt = row(this);   // a mountain stands for the word "Altitude"
        alt.setGravity(Gravity.CENTER_VERTICAL);   // against the rule: room for four figures
        alt.addView(icon(this, R.drawable.altitude, ACCENT, 26));
        altText = text(this, altText == null ? "–" : altText.getText().toString(), 24, ACCENT, true);   // kept when the screen is rebuilt
        shrinks(altText, 24);
        altText.setGravity(Gravity.CENTER_VERTICAL);
        altText.setPadding(px(3), 0, 0, 0);
        alt.addView(altText, new LinearLayout.LayoutParams(0, -1, 1));
        line.addView(alt, new LinearLayout.LayoutParams(0, -1, 1));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, px(30));
        lp.setMargins(-px(12), 0, -px(12), 0);
        t.addView(line, lp);
        if (!Float.isNaN(heading) || prefs.contains("heading")) showHeading(Float.isNaN(heading) ? prefs.getFloat("heading", 0) : heading, false);
        return t;
    }

    /** One line of the bottom of a tile: too long for its place, it gets smaller instead of being cut. */
    private static void shrinks(TextView v, float max) {
        v.setTypeface(narrow());
        v.setSingleLine(false);   // a single-line text is cut instead of shrinking
        v.setMaxLines(1);
        v.setEllipsize(null);
        v.setAutoSizeTextTypeUniformWithConfiguration(px(13), px(max), 1, android.util.TypedValue.COMPLEX_UNIT_PX);
    }

    /** Face of the line at the bottom of the tiles: narrow and bold, not the one of the titles. */
    static android.graphics.Typeface narrow() { return android.graphics.Typeface.create("sans-serif-condensed", android.graphics.Typeface.BOLD); }

    private CompassView compass;
    private TextView compassText, altText;
    private static final String[] POINTS = {"N", "NE", "E", "SE", "S", "SO", "O", "NO"};

    private void showHeading(float deg, boolean animate) {
        if (compass == null) return;
        compass.setHeading(deg, animate);
        put(compassText, POINTS[Math.round(((deg % 360) + 360) % 360 / 45f) % 8] + " · " + Math.round(((deg % 360) + 360) % 360) + "°");
    }

    /** The same text again would lay the screen out for nothing, at each position. */
    private static void put(TextView v, String s) { if (!s.contentEquals(v.getText())) v.setText(s); }

    /** Dial drawn in code: ring, ticks every 10°, N/E/S/O letters turning with the heading, fixed marker on top. */
    static class CompassView extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float heading, shown;
        private android.animation.ValueAnimator anim;
        private final android.graphics.Typeface face;
        CompassView(Context c, android.graphics.Typeface face) { super(c); this.face = face; }
        void setHeading(float deg, boolean animate) {
            if (animate && Math.abs(((deg - heading) % 360 + 540) % 360 - 180) < 1) return;   // a position comes every second: same heading, nothing to redraw
            heading = deg;
            if (anim != null) anim.cancel();
            float from = shown, delta = ((deg - shown) % 360 + 540) % 360 - 180;   // shortest way round
            if (!animate) { shown = deg; invalidate(); return; }
            anim = android.animation.ValueAnimator.ofFloat(0, 1);
            anim.setDuration(600);
            anim.setInterpolator(new android.view.animation.DecelerateInterpolator());
            anim.addUpdateListener(a -> { shown = from + delta * (float) a.getAnimatedValue(); invalidate(); });
            anim.start();
        }
        @Override protected void onDraw(Canvas c) {
            float cx = getWidth() / 2f, cy = getHeight() / 2f, r = Math.min(cx, cy) - 4;
            if (r <= 10) return;
            p.setStyle(Paint.Style.FILL);   // deep blue glass, darker at the edge; frosted white by day
            p.setShader(new android.graphics.RadialGradient(cx, cy, r, col(GLASS), col(GLASS_EDGE), android.graphics.Shader.TileMode.CLAMP));
            c.drawCircle(cx, cy, r, p);
            p.setStyle(Paint.Style.STROKE);   // metal ring lit from above, like the edge of the tile
            p.setStrokeWidth(r * 0.045f);
            p.setShader(new android.graphics.LinearGradient(cx, cy - r, cx, cy + r, col(RING), col(RING_LOW), android.graphics.Shader.TileMode.CLAMP));
            c.drawCircle(cx, cy, r, p);
            p.setShader(null);
            c.save();
            c.rotate(-shown, cx, cy);   // the rose turns, the marker stays: heading always reads at the top
            for (int a = 0; a < 360; a += 10) {
                boolean major = a % 90 == 0, mid = a % 30 == 0;
                p.setColor(col(major ? INK : mid ? TICK : TICK_SMALL));
                p.setStrokeWidth(major ? r * 0.05f : r * 0.025f);
                float in = r * (major ? 0.84f : mid ? 0.86f : 0.88f);
                double rad = Math.toRadians(a);
                c.drawLine(cx + (float) Math.sin(rad) * in, cy - (float) Math.cos(rad) * in,
                        cx + (float) Math.sin(rad) * r * 0.95f, cy - (float) Math.cos(rad) * r * 0.95f, p);
            }
            p.setStyle(Paint.Style.FILL);
            p.setTextAlign(Paint.Align.CENTER);
            p.setTypeface(face);
            p.setTextSize(r * 0.21f);
            String[] l = {"N", "E", "S", "O"};
            for (int i = 0; i < 4; i++) {
                double rad = Math.toRadians(i * 90);
                float x = cx + (float) Math.sin(rad) * r * 0.67f, y = cy - (float) Math.cos(rad) * r * 0.67f + r * 0.075f;
                p.setColor(col(i == 0 ? NORTH : INK));
                c.save();
                c.rotate(i * 90, x, y - r * 0.075f);   // letters face outward, like a real rose
                c.drawText(l[i], x, y, p);
                c.restore();
            }
            c.restore();
            emblem(c, cx, cy, r * 0.33f);   // stays upright, the rose turns around it
            // fixed marker at the top
            Path m = new Path();
            m.moveTo(cx, cy - r * 1.0f + r * 0.02f);
            m.lineTo(cx - r * 0.09f, cy - r * 0.80f);
            m.lineTo(cx + r * 0.09f, cy - r * 0.80f);
            m.close();
            p.setColor(col(ACCENT));
            c.drawPath(m, p);
        }

        private static final int[] CHROME = {0xFFFFFFFF, 0xFF9FB0BA, 0xFFF4F8FA, 0xFF7C8E99}, CHROME_DAY = {0xFF8496A1, 0xFF2B3A44, 0xFF7D8F9A, 0xFF1C2830};

        /** Ring, V above, W below, in chrome; asked for by the owner of the car. */
        private void emblem(Canvas c, float cx, float cy, float r) {
            int[] chrome = new int[4];
            for (int i = 0; i < 4; i++) chrome[i] = blend(CHROME[i], CHROME_DAY[i]);
            p.setShader(new android.graphics.LinearGradient(cx, cy - r, cx, cy + r, chrome, null, android.graphics.Shader.TileMode.CLAMP));
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(r * .075f);
            c.drawCircle(cx, cy, r * .9625f, p);
            Path in = new Path();
            in.addCircle(cx, cy, r * .95f, Path.Direction.CW);
            c.save();
            c.clipPath(in);
            p.setStrokeWidth(r * .135f);
            Path l = new Path();
            l.moveTo(cx - r * .47f, cy - r * .95f); l.lineTo(cx, cy - r * .10f); l.lineTo(cx + r * .47f, cy - r * .95f);
            l.moveTo(cx - r * .92f, cy - r * .50f); l.lineTo(cx - r * .42f, cy + r * .66f); l.lineTo(cx, cy + r * .13f);
            l.lineTo(cx + r * .42f, cy + r * .66f); l.lineTo(cx + r * .92f, cy - r * .50f);
            p.setStrokeJoin(Paint.Join.BEVEL);
            c.drawPath(l, p);
            c.restore();
            p.setShader(null);
            p.setStyle(Paint.Style.FILL);
        }
    }

    /** Highest or lowest temperature: thick arrow and figure in their colour. */
    private TextView extreme(LinearLayout parent, int icon, int color) {
        LinearLayout c = row(this);
        c.setGravity(Gravity.CENTER);
        c.addView(icon(this, icon, color, 21));
        TextView v = text(this, "", 24, color, true);
        v.setTypeface(montserrat(700));
        v.setPadding(px(4), 0, 0, 0);
        c.addView(v);
        parent.addView(c, new LinearLayout.LayoutParams(-2, -2));
        return v;
    }

    private View weatherTile() {
        LinearLayout t = tileBox("weather");
        weatherCity = text(this, "Météo", 20, 0xFFD8DADD, false);   // fixed title; the town is on the car page
        t.addView(tileHeader(weatherCity, "weather"));
        LinearLayout mid = new LinearLayout(this) {   // spread over the whole height: the words end on the line of the compass heading
            @Override protected void onMeasure(int w, int h) {
                weatherDesc.setVisibility(MeasureSpec.getSize(h) < px(150) ? GONE : VISIBLE);   // the unit's own bar takes room: no words cut in two
                super.onMeasure(w, h);
            }
        };
        mid.setOrientation(LinearLayout.VERTICAL);
        mid.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout r = row(this);
        r.setGravity(Gravity.CENTER);
        weatherIcon = icon(this, R.drawable.ms_cloud_f, FOG, 64);
        r.addView(weatherIcon);
        weatherTemp = text(this, "--°", 60, INK, true);
        weatherTemp.setTypeface(montserrat(700));
        weatherTemp.setPadding(px(10), 0, 0, 0);
        r.addView(weatherTemp, new LinearLayout.LayoutParams(-2, -2));
        // a quarter of the free room above the figures, the rest around the range: level with the middle of the dial, they were too far from the title
        mid.addView(new View(this), new LinearLayout.LayoutParams(1, 0, 1));
        LinearLayout.LayoutParams now = new LinearLayout.LayoutParams(-2, px(64));   // the figures, without the empty room of the font: the words at the bottom need it
        now.bottomMargin = px(9);
        mid.addView(r, now);
        LinearLayout range = row(this);   // highest and lowest side by side
        range.setGravity(Gravity.CENTER);
        weatherHi = extreme(range, R.drawable.arrow_up_bold, HI);
        range.addView(gap(this, 12));
        weatherLo = extreme(range, R.drawable.arrow_down_bold, LO);
        range.setVisibility(View.INVISIBLE);   // never GONE: its room keeps the figures in place
        weatherRange = range;
        LinearLayout.LayoutParams under = new LinearLayout.LayoutParams(-2, 0, 3);
        under.bottomMargin = px(5);
        mid.addView(range, under);
        weatherDesc = text(this, "En attente de position", 22, INK, false);
        shrinks(weatherDesc, 22);
        weatherDesc.setGravity(Gravity.CENTER);
        mid.addView(weatherDesc, new LinearLayout.LayoutParams(-1, px(30)));
        t.addView(mid, new LinearLayout.LayoutParams(-1, 0, 1));
        return t;
    }

    private View mediaTile() {
        LinearLayout t = tileBox("media");
        t.setPadding(px(TILE_LEFT), px(16), px(TILE_RIGHT), px(tileStyle == Ui.RAISED || mediaOwn && tileStyle == Ui.NEON ? 22 : 16));   // clear of the thickness at the bottom
        mediaTileView = t;
        tileTint = 0;
        t.setOutlineProvider(new android.view.ViewOutlineProvider() {
            @Override public void getOutline(View v, android.graphics.Outline o) { o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), px(14)); }
        });
        t.setClipToOutline(true);
        t.addView(musicBox(), new LinearLayout.LayoutParams(-1, 0, 1));
        radioBox = radioBox();
        radioBox.setVisibility(View.GONE);
        t.addView(radioBox, new LinearLayout.LayoutParams(-1, 0, 1));
        return t;
    }

    /** Cover with round corners, also where it is painted into a picture (Still): the outline only clips on the screen, it spread over the title. */
    private static final class Cover extends ImageView {
        private final float round;
        private final android.graphics.Path edge = new android.graphics.Path();
        Cover(Context c, float round) { super(c); this.round = px(round); }
        @Override protected void onDraw(Canvas c) {
            if (c.isHardwareAccelerated()) { super.onDraw(c); return; }
            edge.rewind();
            edge.addRoundRect(0, 0, getWidth(), getHeight(), round, round, android.graphics.Path.Direction.CW);
            c.save();
            c.clipPath(edge);
            super.onDraw(c);
            c.restore();
        }
    }

    /** Music: same layout as the radio, with the cover on the left, the progress line and a pause button. */
    private View musicBox() {
        LinearLayout all = col(this), r = row(this);
        for (LinearLayout l : new LinearLayout[]{all, r}) { l.setClipChildren(false); l.setClipToPadding(false); }   // the shadow of the cover spreads outside it
        r.setGravity(Gravity.CENTER_VERTICAL);
        mediaArt = new Cover(this, 18);
        mediaArt.setScaleType(ImageView.ScaleType.CENTER_CROP);
        mediaArt.setBackground(box(CARD, 18, 0, 0));
        mediaArt.setClipToOutline(true);
        r.addView(mediaArt, lp(COVER, COVER));
        LinearLayout words = col(this);
        words.setGravity(Gravity.CENTER);
        mediaTitle = text(this, "Aucune lecture", 30, OVER, true);
        mediaTitle.setTypeface(montserrat(800));
        mediaArtist = text(this, "", 20, OVER2, false);
        mediaArtist.setTypeface(montserrat(500));
        inkBold(mediaArtist, OVER2, .02f);
        for (TextView v : new TextView[]{mediaTitle, mediaArtist}) { v.setSingleLine(false); v.setGravity(Gravity.CENTER); }
        mediaTitle.setMaxLines(3);
        mediaArtist.setMaxLines(2);
        mediaArtist.setPadding(0, px(4), 0, 0);
        words.addView(mediaTitle, new LinearLayout.LayoutParams(-1, -2));
        words.addView(mediaArtist, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout.LayoutParams xp = new LinearLayout.LayoutParams(0, -2, 1);
        xp.leftMargin = px(RADIO_GAP);
        xp.rightMargin = px(SONG_EDGE);
        r.addView(words, xp);
        all.addView(r, new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout prog = row(this);
        FrameLayout bar = new FrameLayout(this);
        View track = new View(this);
        track.setBackground(box(TRACK, 3, 0, 0));
        bar.addView(track, new FrameLayout.LayoutParams(-1, px(8), Gravity.CENTER_VERTICAL));
        mediaFill = new View(this);
        mediaFill.setBackground(box(WHITE, 3, 0, 0));
        bar.addView(mediaFill, new FrameLayout.LayoutParams(0, px(8), Gravity.CENTER_VERTICAL));
        mediaKnob = new View(this);
        mediaKnob.setBackground(Ui.circle(WHITE, 0, 0));
        bar.addView(mediaKnob, new FrameLayout.LayoutParams(px(18), px(18), Gravity.CENTER_VERTICAL));
        bar.setOnTouchListener((v, e) -> {
            if (e.getActionMasked() == MotionEvent.ACTION_UP) seek(e.getX() / Math.max(1, v.getWidth()));
            return true;
        });
        mediaBar = bar;
        bar.addOnLayoutChangeListener((v, l, t, rr, b, ol, ot, or, ob) -> { if (rr - l != or - ol) v.post(this::updateProgress); });   // its length is only known now
        mediaTime = text(this, "", 21, OVER, false);
        mediaEnd = text(this, "", 21, OVER, false);
        mediaTime.setTypeface(montserrat(700));
        mediaEnd.setTypeface(montserrat(700));
        for (TextView v : new TextView[]{mediaTime, mediaEnd}) { v.setMinWidth(px(58)); v.setGravity(Gravity.CENTER); }
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(0, -1, 1);
        bp.leftMargin = bp.rightMargin = px(10);
        prog.addView(mediaTime);
        prog.addView(mediaBar, bp);
        prog.addView(mediaEnd);
        prog.setVisibility(View.GONE);   // unknown length: the rest takes its place
        LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(-1, px(36));   // higher than the line: easy to hit
        gp.topMargin = px(6);
        all.addView(prog, gp);
        LinearLayout ctl = row(this);
        ctl.setGravity(Gravity.CENTER);
        View prev = roundButton(this, R.drawable.ms_skip_previous_f, OVER, ROUND, 0, 62, "Précédent");
        prev.setOnClickListener(v -> media(KeyEvent.KEYCODE_MEDIA_PREVIOUS));
        FrameLayout play = roundButton(this, R.drawable.ms_play_arrow_f, 0xFF06242D, WHITE, 0, 72, "Lecture / pause");
        playIcon = (ImageView) play.getChildAt(0);
        play.setOnClickListener(v -> media(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE));
        View next = roundButton(this, R.drawable.ms_skip_next_f, OVER, ROUND, 0, 62, "Suivant");
        next.setOnClickListener(v -> media(KeyEvent.KEYCODE_MEDIA_NEXT));
        ctl.addView(prev); ctl.addView(gap(this, 34)); ctl.addView(play); ctl.addView(gap(this, 34)); ctl.addView(next);
        LinearLayout.LayoutParams kp = new LinearLayout.LayoutParams(-1, -2);
        kp.topMargin = px(4);
        all.addView(ctl, kp);
        return all;
    }

    /** Finger on the progress line. Only players that accept it: neither the unit's own apps nor CarPlay do. */
    private void seek(float part) {
        PlaybackState s = controller == null ? null : controller.getPlaybackState();
        if (cur == null || cur.dur <= 0 || s == null || !controller.getPackageName().equals(cur.pkg) || (s.getActions() & PlaybackState.ACTION_SEEK_TO) == 0) return;
        controller.getTransportControls().seekTo((long) (cur.dur * Math.max(0, Math.min(1, part))));
    }

    /** Radio: the logo as high as the tile on the left; name, frequency and station buttons centred in the space on its right. */
    private View radioBox() {
        LinearLayout r = row(this);
        r.setClipChildren(false);   // the shadow of the logo spreads outside it
        r.setClipToPadding(false);
        radioLogo = new ImageView(this);
        radioLogo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        radioLogo.setClipToOutline(true);
        LinearLayout.LayoutParams gp = lp(216, 216);
        gp.gravity = Gravity.CENTER_VERTICAL;
        r.addView(radioLogo, gp);
        radioWide = RADIO_TEXT;
        LinearLayout tx = col(this);
        tx.setGravity(Gravity.CENTER_HORIZONTAL);
        radioName = text(this, "", 34, OVER, true);
        radioName.setTypeface(montserrat(800));
        radioName.setSingleLine(false);
        radioName.setGravity(Gravity.CENTER);
        radioFreq = text(this, "", 24, OVER2, false);
        radioFreq.setTypeface(montserrat(500));
        radioFreq.setSingleLine(false);
        inkBold(radioFreq, OVER2, .02f);
        radioFreq.setGravity(Gravity.CENTER);
        LinearLayout words = col(this);
        words.setGravity(Gravity.CENTER);
        words.addView(radioName, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(-1, -2);
        fp.topMargin = px(4);
        words.addView(radioFreq, fp);
        radioShow = text(this, "", 26, OVER, true);
        radioShow.setTypeface(montserrat(800));
        radioShow.setSingleLine(false);
        radioShow.setGravity(Gravity.CENTER);
        radioShow.setEllipsize(android.text.TextUtils.TruncateAt.END);
        radioShow.setVisibility(View.GONE);
        LinearLayout.LayoutParams op = new LinearLayout.LayoutParams(-1, -2);
        op.topMargin = px(6);
        words.addView(radioShow, op);
        tx.addView(words, new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout ctl = row(this);
        ctl.setGravity(Gravity.CENTER);
        View prev = roundButton(this, R.drawable.ms_skip_previous_f, OVER, ROUND, 0, 66, "Station précédente");
        prev.setOnClickListener(v -> media(KeyEvent.KEYCODE_MEDIA_PREVIOUS));
        View next = roundButton(this, R.drawable.ms_skip_next_f, OVER, ROUND, 0, 66, "Station suivante");
        next.setOnClickListener(v -> media(KeyEvent.KEYCODE_MEDIA_NEXT));
        ctl.addView(prev); ctl.addView(gap(this, 34)); ctl.addView(next);
        tx.addView(ctl);
        LinearLayout.LayoutParams xp = new LinearLayout.LayoutParams(0, -1, 1);
        xp.leftMargin = px(RADIO_GAP);
        r.addView(tx, xp);
        return r;
    }

    private static final int TILE_LEFT = 20, TILE_RIGHT = 12, RADIO_GAP = 16, RADIO_TEXT = 452 - TILE_LEFT - TILE_RIGHT - 216 - RADIO_GAP;   // width left for the name
    private static final int COVER = 136, MUSIC_TEXT = 452 - TILE_LEFT - TILE_RIGHT - COVER - RADIO_GAP;

    private void showRadio() {
        boolean on = radio();
        for (int i = 0; i < mediaTileView.getChildCount(); i++) {   // one box for the radio, one for the music
            View v = mediaTileView.getChildAt(i);
            v.setVisibility(on == (v == radioBox) ? View.VISIBLE : View.GONE);
        }
        if (!on) return;
        String name = cur.title == null ? "RADIO" : cur.title;
        boolean show = cur.show != null;
        int side = show ? 164 : 216, wide = RADIO_TEXT + 216 - side;   // the programme needs room: smaller logo while there is one
        if (!name.contentEquals(radioName.getText()) || wide != radioWide) {
            radioWide = wide;
            radioFreq.setTag(null);
            ViewGroup.LayoutParams lp = radioLogo.getLayoutParams();
            lp.width = lp.height = px(side);
            radioLogo.setLayoutParams(lp);
            radioName.setText(name);
            int size = show ? 30 : 38;
            for (; size > 18; size--) {   // largest size without cutting a word, on three lines at most
                android.text.TextPaint p = new android.text.TextPaint(radioName.getPaint());
                p.setTextSize(px(size));
                boolean fits = android.text.StaticLayout.Builder.obtain(name, 0, name.length(), p, px(wide)).build().getLineCount() <= (show ? 2 : 3);
                for (String w : name.split(" ")) fits &= p.measureText(w) <= px(wide);
                if (fits) break;
            }
            radioName.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, px(size));
        }
        fit(radioFreq, cur.artist == null ? "" : cur.artist, show ? 21 : 24, 16, show ? 1 : 2);
        radioFreq.setVisibility(cur.artist == null || cur.artist.isEmpty() ? View.GONE : View.VISIBLE);
        if (show) fit(radioShow, cur.show, 27, 17, 3);
        radioShow.setVisibility(show ? View.VISIBLE : View.GONE);
        logoCard(radioLogo, cur.art, 18, 46);
        paintTile(stationColor(cur.art));
    }

    /** The colour chosen; or, with the option media_own, colour of the cover or of the station behind the whole tile; no outline: the colour is enough to make it stand out. */
    private void paintTile(int color) {
        if (!mediaOwn) color = accent;
        if (color == tileTint) return;
        tileTint = color;
        if (!mediaOwn) {   // the colour chosen, whatever plays
            Ui.matched(mediaTileView);
            mediaFill.setBackground(box(accent, dayAccent(), 3));
            for (View v : new View[]{mediaKnob, (View) playIcon.getParent()}) {
                GradientDrawable d = v == mediaKnob ? box(accent, dayAccent(), 0) : box(WHITE, dayAccent(), 0);
                d.setShape(GradientDrawable.OVAL);
                v.setBackground(d);
            }
            live(playIcon, o -> ((ImageView) o).setColorFilter(blend(0xFF04141B, WHITE)));
            return;
        }
        playIcon.setColorFilter(shade(color, .34f));
        mediaFill.setBackground(box(WHITE, deep(color), 3));
        GradientDrawable knob = box(WHITE, deep(color), 0);
        knob.setShape(GradientDrawable.OVAL);
        mediaKnob.setBackground(knob);
        if (tileStyle == Ui.RAISED || tileStyle == Ui.NEON) { mediaTileView.setBackground(new Duo(Ui.raised(color, false), Ui.raised(color, true), false)); return; }
        // by day the same colour, but see-through: the pale background of the screen shows behind it
        mediaTileView.setBackground(new Duo(
                tilePaint(new int[]{shade(color, .62f), shade(color, .30f), shade(color, .12f)}, veil(color, 0xB0)),
                tilePaint(new int[]{veil(color, 0x80), veil(color, 0x59), veil(color, 0x40)}, veil(color, 0x4D)), true));
    }

    private static android.graphics.drawable.Drawable tilePaint(int[] run, int halo) {
        GradientDrawable base = new GradientDrawable(GradientDrawable.Orientation.TL_BR, run);
        base.setCornerRadius(px(14));
        GradientDrawable glow = new GradientDrawable();   // light behind the logo, which makes it stand out
        glow.setGradientType(GradientDrawable.RADIAL_GRADIENT);
        glow.setGradientCenter(.27f, .5f);
        glow.setGradientRadius(px(250));
        glow.setColors(new int[]{halo, veil(halo, 0)});
        glow.setCornerRadius(px(14));
        return new android.graphics.drawable.LayerDrawable(new android.graphics.drawable.Drawable[]{base, glow});
    }

    /** Station logo, cut out with its own shadow; or the radio glyph on a card when the station is not known. */
    private void logoCard(ImageView v, Bitmap logo, float radius, float pad) {
        Object now = logo == null ? "none" : logo;
        if (v.getTag() == now) return;   // called every second
        v.setTag(now);
        v.setBackground(logo != null ? null : box(CARD, radius, 0, 0));
        if (logo != null) {
            v.clearColorFilter();
            v.setPadding(0, 0, 0, 0);
            v.setImageDrawable(new Duo(new android.graphics.drawable.BitmapDrawable(getResources(), logo),
                    new android.graphics.drawable.BitmapDrawable(getResources(), dayLogo(logo, deep(stationColor(cur.art), .24f))), true));
        } else { v.setImageResource(R.drawable.ms_radio_f); tint(v, mediaOwn && v == radioLogo ? 0xFFFF8A1E : ACCENT); v.setPadding(px(pad), px(pad), px(pad), px(pad)); }
    }

    private static int veil(int c, int alpha) { return c & 0x00FFFFFF | alpha << 24; }

    /** The colour, dark enough to be read on its own veil. */
    private static int deep(int c) { return deep(c, .42f); }

    private static int deep(int c, float most) {
        float[] hsv = new float[3];
        Color.colorToHSV(c, hsv);
        hsv[2] = Math.min(hsv[2], most);
        return Color.HSVToColor(hsv);
    }

    private final java.util.Map<Bitmap, Bitmap> dayLogos = new java.util.WeakHashMap<>();

    /**
     * The logo for the pale background of the day mode: without the soft shadow drawn in the picture, whose square edge would show,
     * and with its free white letters in a dark colour. White surrounded by a colour of the logo stays white: the two cases are far
     * apart (over 90 % of the outline on empty space, or under 50 %, measured on all our logos).
     */
    private Bitmap dayLogo(Bitmap logo, int ink) {
        Bitmap done = dayLogos.get(logo);
        if (done != null) return done;
        int w = logo.getWidth(), h = logo.getHeight(), n = w * h;
        int[] p = new int[n], heap = new int[n];
        logo.getPixels(p, 0, w, 0, 0, w, h);
        byte[] kind = new byte[n];   // 0 empty or shadow, 1 colour, 2 white, 3 white already seen
        for (int k = 0; k < n; k++) {
            int c = p[k], a = c >>> 24, r = Color.red(c), g = Color.green(c), b = Color.blue(c);
            int lo = Math.min(r, Math.min(g, b)), hi = Math.max(r, Math.max(g, b));
            kind[k] = (byte) (a < 153 ? 0 : lo > 165 && hi - lo < 50 ? 2 : 1);
            p[k] = c & 0x00FFFFFF | Math.max(0, Math.min(255, Math.round(2.5f * a - 382))) << 24;
        }
        for (int s = 0; s < n; s++) {
            if (kind[s] != 2) continue;
            int size = 1, empty = 0, colour = 0;
            heap[0] = s;
            kind[s] = 3;
            for (int at = 0; at < size; at++) {   // the whole white patch
                int k = heap[at], x = k % w;
                for (int side = 0; side < 4; side++) {
                    int j = side == 0 ? (x > 0 ? k - 1 : -1) : side == 1 ? (x < w - 1 ? k + 1 : -1) : side == 2 ? k - w : k + w;
                    if (j < 0 || j >= n || kind[j] == 0) empty++;
                    else if (kind[j] == 1) colour++;
                    else if (kind[j] == 2) { kind[j] = 3; heap[size++] = j; }
                }
            }
            if (empty > .8f * (empty + colour)) for (int at = 0; at < size; at++) p[heap[at]] = p[heap[at]] & 0xFF000000 | ink & 0x00FFFFFF;
        }
        done = Bitmap.createBitmap(p, w, h, Bitmap.Config.ARGB_8888);
        dayLogos.put(logo, done);
        return done;
    }

    private static int shade(int c, float k) {
        return 0xFF000000 | (int) (((c >> 16) & 255) * k) << 16 | (int) (((c >> 8) & 255) * k) << 8 | (int) ((c & 255) * k);
    }

    private static final int NEUTRAL = 0xFF5F7488;

    /** Main colour of the logo; a black and white one gives a neutral blue-grey, no logo the radio orange. */
    private int stationColor(Bitmap logo) {
        if (logo == null) return 0xFFB8641A;
        if (cur.tint != 0) return cur.tint;
        if (logo == tintOf) return tint;
        tintOf = logo;
        Bitmap s = Bitmap.createScaledBitmap(logo, 32, 32, true);
        if (s.getConfig() == Bitmap.Config.HARDWARE) s = s.copy(Bitmap.Config.ARGB_8888, false);   // some players send covers whose pixels cannot be read
        float[] hsv = new float[3], weight = new float[12], sat = new float[12], val = new float[12], x = new float[12], y = new float[12];
        for (int i = 0; i < 1024; i++) {
            Color.colorToHSV(s.getPixel(i % 32, i / 32), hsv);
            float w = hsv[1] * hsv[2];
            if (w < .25f) continue;
            int h = Math.round(hsv[0] / 30) % 12;
            weight[h] += w; sat[h] += w * hsv[1]; val[h] += w * hsv[2];
            x[h] += w * Math.cos(Math.toRadians(hsv[0])); y[h] += w * Math.sin(Math.toRadians(hsv[0]));
        }
        int b = 0;
        for (int h = 1; h < 12; h++) if (weight[h] > weight[b]) b = h;
        if (weight[b] < 12) return tint = NEUTRAL;
        float hue = (float) (Math.toDegrees(Math.atan2(y[b], x[b])) + 360) % 360;
        if (hue > 36 && hue < 75) hue = 36;   // darkened yellow turns khaki: amber instead
        return tint = Color.HSVToColor(new float[]{hue, Math.min(.85f, sat[b] / weight[b]), Math.max(.55f, Math.min(.85f, val[b] / weight[b]))});
    }

    // ---------------------------------------------------------------- app drawer

    private View drawer() {
        menuLeaving = false;
        drawer = new FrameLayout(this);
        drawer.setVisibility(View.GONE);
        drawer.setOnClickListener(v -> closeDrawer());
        SwipePanel panel = new SwipePanel(this);
        panel.setBackground(box(PANEL, 6, 0, 0));
        live(panel, o -> ((View) o).setElevation(px(20) - px(12) * light));
        drawer.setClipToPadding(false);   // its shadow must not be cut
        panel.setClickable(true);
        LinearLayout c = col(this);
        c.setPadding(px(50), px(24), px(30), px(14));   // no header: closes by tapping outside an app or the bottom button
        drawerGrid = new GridLayout(this);
        drawerGrid.setColumnCount(6);
        drawerGrid.setRowCount(2);
        c.addView(drawerGrid, new LinearLayout.LayoutParams(-1, 0, 1));
        drawerDots = row(this);
        drawerDots.setGravity(Gravity.CENTER);
        c.addView(drawerDots, new LinearLayout.LayoutParams(-1, px(24)));
        panel.addView(c, new FrameLayout.LayoutParams(-1, -1));
        FrameLayout.LayoutParams pp = new FrameLayout.LayoutParams(-1, -1);
        pp.setMargins(px(60), 0, px(60), 0);
        drawer.addView(panel, pp);
        return drawer;
    }

    private View topInfo;
    private TextView topTemp;
    private View infoSep;

    /** What the top bar says beside the clock: 1 the date, 2 the temperature, 3 both, 0 nothing. */
    static int topInfo(SharedPreferences p) { return p.getInt("top_info", 0) & 3; }
    private View topSep;
    private View mini, miniFill, miniBar;
    private View miniPlain, miniRadio;   // usual player, radio player
    private ImageView miniLogo;
    private Ui.Ticker miniName, miniFreq;
    private ImageView miniArt, miniIcon;
    private ViewGroup miniPlay;
    private Ui.Ticker miniTitle, miniArtist;   // artist: only in the integrated style, on its own line
    private TextView miniSrc;

    /** Source of the sound, from the package playing it: label, colour, icon. */
    private static Object[] source(String pkg) {
        String p = pkg == null ? "" : pkg.toLowerCase(Locale.ROOT);
        if (p.contains("zlink") || p.contains("carplay") || p.contains("zjinnova")) return new Object[]{"CarPlay", 0xFF2F7BFF, R.drawable.ms_music_note_f};
        if (p.contains("spotify")) return new Object[]{"Spotify", 0xFF1DB954, R.drawable.ms_music_note_f};
        if (p.contains("radio") || p.contains(".fm")) return new Object[]{"Radio", 0xFFFF8A1E, R.drawable.ms_radio_f};
        if (p.contains(".bt") || p.contains("bluetooth") || p.contains("btmusic")) return new Object[]{"Bluetooth", 0xFF2F7BFF, R.drawable.ms_bluetooth};
        if (p.contains("youtube")) return new Object[]{"YouTube", 0xFFFF3048, R.drawable.ms_music_note_f};
        return new Object[]{"Musique", 0xFFFF3048, R.drawable.ms_music_note_f};
    }

    /** 90 px wide and as high as the bar: the whole area answers, not only the glyph. */
    private View miniButton(int icon, float size, int color, int key, String desc) {
        FrameLayout f = new FrameLayout(this);
        f.addView(icon(this, icon, color, size), new FrameLayout.LayoutParams(px(size), px(size), Gravity.CENTER));
        f.setContentDescription(desc);
        f.setLayoutParams(new LinearLayout.LayoutParams(px(90), -1));
        f.setOnClickListener(v -> media(key));
        press(f, 12);
        return f;
    }

    /**
     * Now playing in the top bar of the car page. Style chosen in the settings:
     * 0 integrated (same theme as the music tile), 1 card, 2 banner in the colour of the source.
     */
    private View miniPlayer() {
        int style = miniStyle = Math.min(2, prefs.getInt("mini_style", 0));
        LinearLayout m = row(this);
        m.setGravity(Gravity.CENTER_VERTICAL);
        miniArt = null; miniIcon = null; miniSrc = null; miniFill = null; miniBar = null;
        if (style == 2) {
            m.addView(miniTag(), lp(-2, 60));
        } else {
            m.setClipChildren(false);
            miniArt = new ImageView(this);
            miniArt.setScaleType(ImageView.ScaleType.CENTER_CROP);
            miniArt.setBackground(box(CARD, 13, 0, 0));
            miniArt.setClipToOutline(true);
            // no Android shadow in this bar: it is lit from where its window was, so it stayed beside the cover after a return from the settings
            m.addView(miniArt, style == 0 ? lp(72, 72) : lp(62, 62));
        }
        LinearLayout tx = col(this);
        tx.setPadding(px(MINI_GAP), 0, px(6), 0);
        tx.setGravity(Gravity.CENTER_HORIZONTAL);
        miniTitle = new Ui.Ticker(this, 30, style == 2 ? 22 : 30, col(OVER), montserrat(800));
        live(miniTitle, o -> ((Ui.Ticker) o).setColor(col(OVER)));
        tx.addView(miniTitle, new LinearLayout.LayoutParams(-1, -2));
        miniArtist = new Ui.Ticker(this, 19, WHITE, montserrat(600));
        live(miniArtist, o -> ((Ui.Ticker) o).setColor(col(SOFT)));
        tx.addView(miniArtist, new LinearLayout.LayoutParams(-1, -2));
        if (style == 0) {
            FrameLayout bar = new FrameLayout(this);
            bar.setBackground(box(TRACK, 2, 0, 0));
            miniFill = new View(this);
            miniFill.setBackground(box(WHITE, 2, 0, 0));
            bar.addView(miniFill, new FrameLayout.LayoutParams(0, -1));
            LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, px(4));
            bp.topMargin = px(5);
            tx.addView(bar, bp);
            miniBar = bar;
        }
        m.addView(tx, new LinearLayout.LayoutParams(0, -2, 1));
        m.addView(miniRound(R.drawable.ms_skip_previous_f, KeyEvent.KEYCODE_MEDIA_PREVIOUS, "Précédent"));
        miniPlay = (ViewGroup) miniButton(R.drawable.ms_play_arrow_f, 64, WHITE, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, "Lecture / pause");
        ImageView glyph = (ImageView) miniPlay.getChildAt(0);
        glyph.setPadding(px(11), px(11), px(11), px(11));
        glyph.setBackground(circle(style == 1 ? ACCENT : WHITE, 0, 0));
        if (style == 1) live(glyph, o -> ((ImageView) o).setColorFilter(blend(0xFF04222B, WHITE)));
        else if (style == 2) glyph.setColorFilter(DARK);
        miniPlay.setLayoutParams(new LinearLayout.LayoutParams(px(80), -1));
        m.addView(miniPlay);
        m.addView(miniRound(R.drawable.ms_skip_next_f, KeyEvent.KEYCODE_MEDIA_NEXT, "Suivant"));
        m.setOnClickListener(v -> { if (!open(playingApp())) chooseFor("media"); });   // tap: open the app that is playing
        miniPlain = m;
        miniRadio = miniRadio();
        paintMini();
        miniRadio.setVisibility(View.GONE);
        FrameLayout both = new FrameLayout(this);
        both.setClipChildren(false);
        for (View v : new View[]{m, miniRadio}) {
            FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(-1, -1);
            if (style == 1) {
                if (tileStyle == Ui.RAISED || tileStyle == Ui.NEON) Ui.matched(v);
                else v.setBackground(new Duo(box(0xFF0B151C, 16, 0xFF1C3A4A, 2), box(0xFFEEF5F9, 16, 0xFF9DBCCD, 2), false));
                v.setPadding(px(7), 0, 0, tileStyle == Ui.RAISED ? px(8) : 0);   // clear of the thickness
                p.setMargins(px(appsLeft ? 8 : 0), px(4), px(appsLeft ? 0 : 8), px(4));
            }
            else p.leftMargin = px(appsLeft ? 10 : 0);   // clear of the line beside it
            both.addView(v, p);
        }
        mini = both;
        both.setVisibility(View.INVISIBLE);   // topAt decides
        updateMini();
        return both;
    }

    private int miniStyle;

    /** The name goes below the logo as soon as the title is a real one; until then the title already says « CarPlay ». */
    private void phoneLogo(ImageView v) {
        boolean named = cur != null && cur.title != null && !cur.title.isEmpty() && !cur.title.equals("CarPlay");
        android.graphics.drawable.Drawable d = v.getDrawable();
        if (d instanceof Ui.PhoneLogo && ((Ui.PhoneLogo) d).named == named) return;
        v.setImageDrawable(new Ui.PhoneLogo(this, named, v == miniArt, v == mediaArt));
        tint(v, Ui.PHONE);
    }

    /** Neither colour nor day / night on this picture any more. */
    private static void bare(ImageView v) { Ui.still(v); v.clearColorFilter(); }

    /** The CarPlay logo stands alone: neither card nor shadow behind it. The card waits in the tag. */
    private void frame(ImageView v, boolean bare) {   // never a shadow of Android on a cover: back from another app it stays beside it for a moment
        if (v.getTag() == null) v.setTag(v.getBackground());
        v.setBackground(bare ? null : (android.graphics.drawable.Drawable) v.getTag());
    }

    /** Name of the source, on its colour. */
    private View miniTag() {
        LinearLayout pill = row(this);
        pill.setPadding(px(14), 0, px(16), 0);
        pill.setBackground(box(ACCENT, 14, 0, 0));
        miniIcon = icon(this, R.drawable.ms_music_note_f, WHITE, 30);
        live(miniIcon, o -> ((ImageView) o).setColorFilter(blend(0xFF04222B, WHITE)));
        pill.addView(miniIcon);
        miniSrc = text(this, "", 21, WHITE, true);
        live(miniSrc, o -> ((TextView) o).setTextColor(blend(0xFF04222B, WHITE)));
        miniSrc.setTypeface(montserrat(800));
        miniSrc.setPadding(px(6), 0, 0, 0);
        pill.addView(miniSrc, new LinearLayout.LayoutParams(-2, -2));
        return pill;
    }

    /** Radio in the top bar, same look as the tile: raised logo, name over frequency, round station buttons. */
    private View miniRadio() {
        ImageView tagIcon = miniIcon;   // those of the usual player
        TextView tagText = miniSrc;
        LinearLayout r = row(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setClipChildren(false);
        miniLogo = new ImageView(this);
        miniLogo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        miniLogo.setClipToOutline(true);
        if (miniStyle == 2) {
            LinearLayout pill = (LinearLayout) miniTag();   // always the radio: written once
            miniIcon.setImageResource(R.drawable.ms_radio_f);
            miniSrc.setText("Radio");
            pill.setBackground(box(ACCENT, 14, 0, 0));
            r.addView(pill, lp(150, 60));
            miniIcon = tagIcon; miniSrc = tagText;
        } else r.addView(miniLogo, lp(70, 70));
        LinearLayout tx = col(this);
        tx.setGravity(Gravity.CENTER);
        tx.setPadding(px(MINI_GAP), 0, 0, 0);
        miniName = new Ui.Ticker(this, 34, 26, col(OVER), montserrat(800));   // long names: smaller, then rolling
        live(miniName, o -> ((Ui.Ticker) o).setColor(col(OVER)));
        tx.addView(miniName, new LinearLayout.LayoutParams(-1, -2));
        miniFreq = new Ui.Ticker(this, 22, 19, col(OVER), montserrat(600));
        live(miniFreq, o -> ((Ui.Ticker) o).setColor(col(OVER)));
        LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(-1, -2);
        tx.addView(miniFreq, fp);
        r.addView(tx, new LinearLayout.LayoutParams(0, -2, 1));
        r.addView(miniRound(R.drawable.ms_skip_previous_f, KeyEvent.KEYCODE_MEDIA_PREVIOUS, "Station précédente"));
        r.addView(miniRound(R.drawable.ms_skip_next_f, KeyEvent.KEYCODE_MEDIA_NEXT, "Station suivante"));
        r.setOnClickListener(v -> { if (!open(playingApp())) chooseFor("media"); });
        return r;
    }

    private static final int MINI_GAP = 18;

    /** Round button in an 80 px area as high as the bar. */
    private View miniRound(int icon, int key, String desc) {
        ViewGroup f = (ViewGroup) miniButton(icon, 52, OVER, key, desc);
        View glyph = f.getChildAt(0);
        glyph.setPadding(px(11), px(11), px(11), px(11));
        glyph.setBackground(circle(ROUND, 0, 0));
        f.setLayoutParams(new LinearLayout.LayoutParams(px(80), -1));
        return f;
    }

    private void showMiniRadio() {
        boolean on = radio();
        miniPlain.setVisibility(on ? View.GONE : View.VISIBLE);
        miniRadio.setVisibility(on ? View.VISIBLE : View.GONE);
        if (!on) return;
        Bitmap logo = trimmed(cur.small);
        int high = px(miniStyle == 1 ? 62 : logo == null || cur.square ? 72 : 80), wide = miniStyle == 2 ? px(150) : logo == null ? high : Math.max(px(72), Math.min(px(150), high * logo.getWidth() / logo.getHeight()));
        if (miniStyle != 2) {   // the banner has no logo
            logoCard(miniLogo, logo, 13, 14);
            ViewGroup.LayoutParams lp = miniLogo.getLayoutParams();   // a wide logo gets a wide card
            if (lp.width != wide || lp.height != high) { lp.width = wide; lp.height = high; miniLogo.setLayoutParams(lp); }
        }
        miniName.setText(cur.title == null ? "RADIO" : cur.title);
        String freq = cur.artist == null ? "" : cur.artist;
        miniFreq.setText(cur.show == null ? freq : freq.isEmpty() ? cur.show : freq + " - " + cur.show);
    }

    /** The player of the top bar takes the light of the bar itself: always the colour chosen. That of the source is for the tile and the volume, with the option. */
    private void paintMini() {
        if (miniStyle != 0) return;
        int soft = 0xFF000000 | mix(accent >> 16) << 16 | mix(accent >> 8) << 8 | mix(accent);
        live(miniFreq, o -> ((Ui.Ticker) o).setColor(blend(soft, DARK)));
        live(miniArtist, o -> ((Ui.Ticker) o).setColor(blend(soft, DARK)));
        miniFill.setBackground(box(accent, dayAccent(), 2));
        ((ImageView) miniPlay.getChildAt(0)).setColorFilter(0xFF04141B);
    }

    /** Colour of the cover, else of the source; a black and white cover gives a blue rather than a grey. */
    private int musicColor() {
        Bitmap art = cur == null ? null : cur.art;
        int c = art == null ? shade((Integer) source(cur == null ? mediaPackage() : cur.pkg)[1], .66f) : stationColor(art);
        return c == NEUTRAL ? 0xFF2A5C8E : c;
    }

    private Bitmap trimOf, trim;

    /** The logo without its transparent margins, which are too much at the size of the bar. */
    private Bitmap trimmed(Bitmap b) {
        if (b == null || b == trimOf) return b == null ? null : trim;
        trimOf = b;
        int w = b.getWidth(), h = b.getHeight(), x0 = w, y0 = h, x1 = 0, y1 = 0;
        int[] px = new int[w * h];
        b.getPixels(px, 0, w, 0, 0, w, h);
        for (int i = 0; i < px.length; i++) {
            int c = px[i];
            if (c >>> 24 < 40) continue;
            x0 = Math.min(x0, i % w); x1 = Math.max(x1, i % w + 1); y0 = Math.min(y0, i / w); y1 = Math.max(y1, i / w + 1);
        }
        int m = w / 80;
        x0 = Math.max(0, x0 - m); y0 = Math.max(0, y0 - m); x1 = Math.min(w, x1 + m); y1 = Math.min(h, y1 + m);
        return trim = x1 > x0 && y1 > y0 ? Bitmap.createBitmap(b, x0, y0, x1 - x0, y1 - y0) : b;
    }

    /** One colour channel, two thirds of the way to white. */
    private static int mix(int c) { return 255 - (255 - (c & 255)) / 3; }

    /** Buttons of the top-bar player act on the source actually playing. */

    /** FM cannot pause: with the radio only the station buttons are shown. */
    private boolean radio() { return cur != null && source(cur.pkg)[0].equals("Radio"); }

    private void updateMini() {
        if (miniTitle == null) return;
        showMiniRadio();
        String title = cur == null ? null : cur.title, artist = cur == null ? null : cur.artist;
        boolean playing = cur != null && cur.playing;
        Object[] src = source(cur == null ? mediaPackage() : cur.pkg);
        boolean phone = cur != null && isPhone(cur.pkg);
        boolean noArtist = title == null || artist == null || artist.isEmpty();
        miniTitle.setText(title == null ? "Aucune lecture" : title);
        miniArtist.setText(noArtist ? "" : artist);
        miniArtist.setVisibility(noArtist ? View.GONE : View.VISIBLE);
        miniPlay.setVisibility(radio() ? View.GONE : View.VISIBLE);
        if (miniIcon != null) {
            miniIcon.setImageResource(phone ? R.drawable.carplay : (Integer) src[2]);
            miniSrc.setText((String) src[0]);
        }
        if (miniArt != null) {
            Bitmap art = cur == null ? null : cur.art;
            frame(miniArt, art == null && phone);
            if (art != null || phone) {
                miniArt.setPadding(0, 0, 0, 0);
                if (art != null) { bare(miniArt); miniArt.setImageBitmap(art); } else phoneLogo(miniArt);
            }
            else { bare(miniArt); miniArt.setImageResource((Integer) src[2]); tint(miniArt, ACCENT); miniArt.setPadding(px(12), px(12), px(12), px(12)); }
        }
        ((ImageView) miniPlay.getChildAt(0)).setImageResource(playing ? R.drawable.ms_pause_f : R.drawable.ms_play_arrow_f);
        updateMiniProgress();
    }

    private void updateMiniProgress() {
        if (miniFill == null) return;
        boolean known = cur != null && cur.dur > 0;
        miniBar.setVisibility(known ? View.VISIBLE : View.GONE);
        if (!known) return;
        ViewGroup.LayoutParams lp = miniFill.getLayoutParams();
        lp.width = (int) (miniBar.getWidth() * (cur.position() / (double) cur.dur));
        miniFill.setLayoutParams(lp);
    }
    /** Top bar during a swipe: 0 = tiles page (clock, date), 1 = car page (player); in between, one fades out, then the other in. */
    private void topAt(float p) {
        if (topInfo == null) return;
        p = Math.min(1, p);   // the monitor keeps the bar of the car page
        if (volumeOpen && p > 0) freeStill();   // both pages move under it; in its own window, the car page slides over it
        topInfo.setAlpha(Math.max(0, 1 - 2 * p));
        topInfo.setVisibility(p < 0.5f ? View.VISIBLE : View.INVISIBLE);
        mini.setAlpha(miniOn ? Math.max(0, 2 * p - 1) : 0);
        mini.setVisibility(miniOn && p > 0.5f ? View.VISIBLE : View.INVISIBLE);
    }

    private void topFollowsPages() {
        float p = 1 - homePages[CAR].getTranslationX() / Math.max(1, homePager.getWidth());
        topAt(Math.max(p, coveredBy()));
    }

    /**
     * Our bar lies over the unit's one (close all, back, home). First finger going down: ours steps aside for a few seconds.
     * Second one: the unit's bar opens its own panel, or the empty strip under ours does it (behind).
     */
    private class PullBar extends FrameLayout {
        private float downX, downY;
        private boolean pulled, shaded;
        private final boolean behind;
        PullBar(Context c, boolean behind) { super(c); this.behind = behind; }
        private boolean pull() {
            long now = SystemClock.elapsedRealtime();
            if (behind) return HomeService.openPanel();
            if (barSheet == null) {   // plain full screen: Android shows its bar by itself at the first pull from the edge
                boolean second = now - pulledAt < 5000;
                pulledAt = now;
                return second && HomeService.openPanel();
            }
            pulling = true;
            panelSeen = false;
            pulledAt = now;
            pullUntil = now + 5000;
            volumeGone();
            barSheet.standBy();
            ui.removeCallbacks(panelWatch);
            ui.postDelayed(panelWatch, 300);
            return true;
        }
        @Override public boolean dispatchTouchEvent(MotionEvent e) {
            int a = e.getActionMasked();
            if (a == MotionEvent.ACTION_DOWN) shaded = !behind && Ui.dialogOpen();
            if (shaded && a != MotionEvent.ACTION_OUTSIDE) { if (a == MotionEvent.ACTION_UP) Ui.fadeDialogs(); return true; }   // darkened with the rest: a tap there closes the window, like anywhere around it
            if (a == MotionEvent.ACTION_OUTSIDE) {   // the unit's bar or panel is being used: a little longer, 20 s at most
                if (pulling) pullUntil = Math.min(pulledAt + 20_000, SystemClock.elapsedRealtime() + 5000);
                return false;
            }
            if (a == MotionEvent.ACTION_DOWN) { downX = e.getRawX(); downY = e.getRawY(); pulled = false; }
            float dy = e.getRawY() - downY;
            if (!pulled && a != MotionEvent.ACTION_DOWN && dy > px(30) && dy > Math.abs(e.getRawX() - downX) && pull()) {
                pulled = true;
                MotionEvent cancel = MotionEvent.obtain(e);
                cancel.setAction(MotionEvent.ACTION_CANCEL);
                super.dispatchTouchEvent(cancel);
                cancel.recycle();
            }
            return pulled || super.dispatchTouchEvent(e) || a == MotionEvent.ACTION_DOWN;
        }
    }

    private long pulledAt = -10_000, pullUntil;
    private boolean pulling, panelSeen;

    private void barBack() {
        ui.removeCallbacks(panelWatch);
        pulling = false;
        if (barSheet != null && !paused) barSheet.show(true);
    }

    private boolean volumeLeaving;
    private Sheet volumeSheet;
    private VolumeBar volumeBar;

    /** The top bar as the volume, ready beside the screen. */
    private void volumeBar() {
        VolumeBar v = volumeBar = new VolumeBar(this, new VolumeBar.Knob() {
            @Override public void level(int l) { freeze(); wanted = l; wantedAt = SystemClock.elapsedRealtime(); ordered(); tw.setVolume(l); }
            @Override public void mute(boolean on) { freeze(); wanted = -1; ordered(); tw.mute(on); }
            @Override public void released() { ui.removeCallbacks(volumeOver); ui.postDelayed(volumeOver, 2650); ordered(); }
        });
        still = new Still(this, px(88), () -> homePager);
        // In the layer of the car page, the menu and our windows, and added first: all of them pass over it, only the panel lies under.
        stillSheet = new Sheet(this, still, !Settings.canDrawOverlays(this));
        android.util.DisplayMetrics dm = getResources().getDisplayMetrics();
        stillSheet.place(new android.graphics.Rect(0, px(88), dm.widthPixels, dm.heightPixels - px(88)));
        stillSheet.cover(camera);
        if (!paused) { stillSheet.standBy(); shootSoon(1200); }
        v.setAlpha(0);   // waits unseen: a window moved in place first shows what it had
        // Not in a PullBar: a quick slide back and forth drifts down a little, was taken for that gesture and uncovered the unit's panel.
        volumeSheet = new Sheet(this, v, true);
        volumeSheet.place(new android.graphics.Rect(0, 0, dm.widthPixels, px(88)));
        volumeSheet.cover(camera);
        if (!paused) volumeSheet.standBy();
    }

    private Sheet stillSheet;
    private Still still;
    private View tilesRow;      // the tiles right under the top bar, where the unit's volume panel opens: weather and compass, or the player
    private boolean mediaTop;
    private String songSeen = "";

    /** The player on top is in the picture shown during the volume: painted again when what it says changes. */
    private void songInPicture() {
        String s = cur == null ? "" : cur.pkg + cur.title + cur.artist + cur.playing + (cur.art != null);
        boolean same = s.equals(songSeen);
        songSeen = s;
        if (same || still == null) return;
        if (!volumeFrozen) { if (!paused && shotTook > 0) shootSoon(400); return; }   // the picture shows the song of before
        if (!mediaTop || !still.ready()) return;
        tilesRow.post(() -> { if (volumeFrozen && still != null && still.ready() && mediaTop) still.row(this::drawRow); });
    }
    private long shotTook, refusedAt;
    private String songShot = "", shotRefused = "";    // what the tiles of the picture say; why there was no newer one

    /** One second between two pictures; three where the unit is slow at it. Refused, it is asked again soon: three seconds more left the last drive on the screen (film of 1 January 2027). */
    private final Runnable shoot = new Runnable() {
        @Override public void run() {
            ui.removeCallbacks(this);
            if (paused || stillSheet == null) return;   // onResume starts it again
            ui.postDelayed(this, shotTook > 100 ? 3000 : 1000);
            Still s = still;
            if (!shootable() || tilesRow == null) { if (!volumeFrozen) again("page"); return; }
            View tile = ((ViewGroup) homePages[0]).getChildAt(0);   // the map, its drawing or a widget
            int[] at0 = new int[2];
            tile.getLocationOnScreen(at0);
            android.graphics.Rect map = new android.graphics.Rect(at0[0], at0[1], at0[0] + tile.getWidth(), at0[1] + tile.getHeight());
            android.graphics.Rect all = new android.graphics.Rect(0, px(88), getResources().getDisplayMetrics().widthPixels, map.bottom);
            int[] p = new int[2];
            tilesRow.getLocationOnScreen(p);
            android.graphics.Rect row = new android.graphics.Rect(map.right, px(88), all.right, p[1] + tilesRow.getHeight() + px(7));
            int head = map.top;
            map.top = px(88);
            android.graphics.Rect clear = volumeLeaving && stillSheet != null ? stillSheet.at : null;   // the old picture has just melted away
            if (covered(all, map, clear)) { again(HomeService.over); return; }
            long at = SystemClock.elapsedRealtime();
            String song = songSeen;
            HomeService.picture(b -> {
                shotTook = SystemClock.elapsedRealtime() - at;
                if (b == null) { if (s == still && !volumeFrozen) again("Android"); return; }
                if (s != still || !shootable() || covered(all, map, clear)) { b.recycle(); if (s == still && !volumeFrozen) again("bougé"); return; }
                refusedAt = 0;
                shotRefused = "";
                songShot = song;
                s.take(b, map, row, head);
                if (volumeLeaving && volumeFrozen) hold(true);
            });
        }
        private void again(String why) {
            if (homePage == 0) shotRefused = why;
            ui.removeCallbacks(this);
            ui.postDelayed(this, 400);
        }
        /** Something of the unit or of another app over the tiles. One that stays, and is no panel, must not keep an old picture for good. */
        private boolean covered(android.graphics.Rect all, android.graphics.Rect map, android.graphics.Rect but) {
            if (!HomeService.systemOver(all, map, but)) return false;
            long now = SystemClock.elapsedRealtime();
            if (refusedAt == 0) refusedAt = now;
            return now - refusedAt < 4000 || HomeService.unitOver(all) != null;
        }
    };

    /** The tiles page, at rest, with nothing of ours over it. */
    private boolean shootable() {
        return !paused && !popups.open() && !leaving() && still.veil == null && homePage == 0 && !covered() && !(touching && SystemClock.elapsedRealtime() - touchedAt < 8000) && (!volumeFrozen || volumeLeaving) && !tw.reversing && !pulling && !Ui.dialogOpen() && !Turn.on() && (toDay == null || !toDay.isRunning())
                && drawer != null && drawer.getVisibility() != View.VISIBLE && homePages[1].getTranslationX() > homePager.getWidth() - 2;
    }

    private void shootSoon(int ms) { ui.removeCallbacks(shoot); ui.postDelayed(shoot, ms); }

    /**
     * The unit's own panel can neither be kept from opening nor hidden (system app): 2.5 s under our windows, right below the unit's
     * bar, 144 dots high with its frame. The car page covers it; on the tiles page, the last picture of the map and tiles does.
     */
    private void hold(boolean on) {
        if (stillSheet == null) return;
        still.animate().cancel();
        if (fading) { fading = false; ui.removeCallbacks(unveil); ui.post(unveil); }   // stopped on its way out, the veil stayed for good and no picture was taken any more
        still.setAlpha(1);
        boolean show = on && still.ready() && (carSheet != null || homePage == 0 && !covered() && !menuOpen() && !Ui.dialogOpen());
        if (still.held != show) { still.held = show; if (still.veil != null) still.invalidate(); }
        if (show || still.veil != null) stillSheet.show(true); else if (!paused) stillSheet.standBy();
    }

    /**
     * Android 13 slides a free window in from the corner each time it comes back to the front, whatever the order says. Meanwhile
     * our own tiles page, painted again with its empty map tile, covers it: the map then appears in its place at once.
     */
    private long resumedAt;     // Android says "top" later than "resumed"

    /** The tiles painted for the way back are not wanted after all. */
    private void wakeStill() {
        if (still == null || !still.asleep) return;
        still.asleep = false;
        still.veil = null;
        still.invalidate();
    }

    boolean veil(boolean on) {
        if (!on && passing != null) return false;   // it hides that app until we are back
        if (!on) bareFoot();
        ui.removeCallbacks(unveil);
        if (stillSheet == null || on && (carSheet == null || passing == null && (homePage != 0 || covered() || paused) || passing == null && !topResumed && SystemClock.elapsedRealtime() - resumedAt > 3000 || tw.reversing)) { if (stillSheet != null && still.asleep) { wakeStill(); hold(volumeFrozen); } return false; }
        if (!on && still.veil == null) return false;
        boolean painted = on && still.veil != null && still.asleep;   // ready beside the screen since the driver left
        still.asleep = false;
        still.veil = on ? c -> drawTiles(c, homePages[0]) : null;
        if (!on) still.pinned = false;
        still.invalidate();
        if (!on) { hold(volumeFrozen); return false; }
        if (painted) hold(volumeFrozen);
        ui.postDelayed(() -> { if (stillSheet != null && !paused) hold(volumeFrozen); }, 32);   // painted first: a window moved at once still shows what it had
        ui.postDelayed(unveil, 720);
        return true;
    }

    private boolean fading;         // the veil is going
    private final Runnable unveil = this::unveil;

    private void unveil() {
        if (shrinking || stillSheet == null || still.veil == null || passing != null) return;
        if (coming()) { ui.postDelayed(unveil, 60); return; }
        if (volumeFrozen) veil(false);
        else { fading = true; still.animate().alpha(0).setDuration(140).withEndAction(() -> { fading = false; veil(false); }).start(); }
    }

    /** A window or the menu opens: without pages in windows of their own, it would lie under the picture. */
    static void freeStill() { if (home != null && home.stillSheet != null && home.carSheet == null && !home.paused) home.stillSheet.standBy(); }

    private void onVolume(int level, boolean muted, int max) {
        if (volumeSheet == null || gone()) return;
        Turn.stop();
        panelUntil = SystemClock.elapsedRealtime() + 2650;
        freeze();
        showVolume(level, muted, max, 2650);
    }

    private long panelUntil;        // the unit's panel may be open until then
    private boolean handed;         // the volume has passed to the window of the other apps

    /** For how long the unit's panel may still lie under our volume. */
    private int panelLeft() { return !volumeOpen || tw.level < 0 ? 0 : (int) (Math.max(panelUntil, ownUntil + 1750) - SystemClock.elapsedRealtime()); }

    private int shotUses, shotOld;
    private String shotWhy = "";     // what had kept the worst one from being renewed
    private int shotAge, shotWorst;  // of the picture shown during the volume, for the diagnostic

    /** Before the unit opens its panel. */
    private void freeze() {
        if (volumeFrozen && !volumeLeaving) return;
        if (volumeLeaving && still != null && still.age() < 30 && still.hasBefore()) { still.stepBack(); songShot = ""; }   // taken as the unit's panel opened: it may be on it
        volumeFrozen = true;
        if (homePage == 0 && !covered() && !popups.open() && still != null && still.ready() && still.veil == null) {   // where it will be seen
            shotAge = (int) still.age();
            shotUses++;
            if (shotAge > 2000) shotOld++;
            if (shotAge > shotWorst) { shotWorst = shotAge; shotWhy = shotRefused; }
            if (mediaTop && !songShot.equals(songSeen)) still.row(this::drawRow, true);   // at least the right song
        }
        hold(true);
    }

    /** Button of the bottom bar: opens the volume; the map stays live until the level changes. A second tap closes it. */
    private void volumeKey() {
        if (volumeSheet == null) { toast(this, "Activez « VW Launcher » : Launcher → Autorisations"); return; }
        if (gone()) return;
        closeDrawer();
        if (volumeOpen && !volumeLeaving) {
            ui.removeCallbacks(volumeOver);
            ui.postDelayed(volumeOver, Math.max(0, panelUntil - SystemClock.elapsedRealtime()));   // never before the unit's panel
        } else if (tw.level >= 0) showVolume(tw.level, tw.muted, tw.levels, 5000);
        else {   // nothing said since the start
            tw.askVolume();
            ui.postDelayed(() -> {
                int l = tw.level >= 0 ? tw.level : tw.volume;
                if (paused || volumeSheet == null || volumeOpen) return;
                if (l >= 0) showVolume(l, tw.muted, tw.levels, 5000);
                else toast(this, "Volume pas encore connu : tournez une fois la molette");
            }, 400);
        }
    }

    private void showVolume(int level, boolean muted, int max, int ms) {
        if (volumeLate) volumePlace();
        if (!volumeOpen) {
            volumeOpen = true;
            if (full && volumeLow) { volumeSheet.raise(); volumeLow = false; }
            volumeSound();
            volumeBar.setAlpha(0);
            volumeSheet.show(true);
        } else if (volumeLeaving) hold(volumeFrozen);
        volumeLeaving = false;
        volumeBar.animate().cancel();   // it may be fading out
        volumeBar.animate().alpha(1).setDuration(140).withEndAction(null).start();
        boolean late = wanted >= 0 && level != wanted && SystemClock.elapsedRealtime() - wantedAt < 2500;   // a step of the slide, said while the unit's panel is open
        if (!volumeBar.held && !late && SystemClock.elapsedRealtime() >= ownUntil) volumeBar.set(level, muted, max);
        ui.removeCallbacks(volumeOver);
        ui.postDelayed(volumeOver, ms);
    }

    private long ownUntil, wantedAt;
    private int wanted = -1;   // last level asked, until the unit has said it

    /** The answers come late: with quick taps, the one to the first tap would put the figure back and lose a step. Ours stays until the unit has settled. */
    private void ordered() {
        ownUntil = SystemClock.elapsedRealtime() + 900;
        ui.removeCallbacks(volumeTruth);
        ui.postDelayed(volumeTruth, 900);
    }

    private final Runnable volumeTruth = this::followVolume;

    /**
     * What the unit said last is what is heard. Read where every answer is kept: it confirms our own orders with a silent message, which does
     * not open its panel. Only the others were noted here, and the figure went back to the one before the slide (seen in the car, 4.0).
     */
    private void followVolume() {
        if (tw.level == wanted) wanted = -1;
        if (wanted >= 0 && SystemClock.elapsedRealtime() - wantedAt < 2500) {   // a slow unit is still going through the steps of the slide: the figure would come back
            ui.removeCallbacks(volumeTruth);
            ui.postDelayed(volumeTruth, 300);
            return;
        }
        if (volumeOpen && !volumeBar.held && SystemClock.elapsedRealtime() >= ownUntil && tw.level >= 0) volumeBar.set(tw.level, tw.muted, tw.levels);
    }

    private final Runnable volumeOver = new Runnable() {
        @Override public void run() {
            if (!volumeOpen) return;
            if (volumeBar.held) { ui.postDelayed(this, 500); return; }
            if (volumeFrozen && !full && SystemClock.elapsedRealtime() < panelUntil + 2500   // a slow unit: its own panel is still under the picture
                    && HomeService.unitOver(new android.graphics.Rect(0, px(88), getResources().getDisplayMetrics().widthPixels, px(220))) != null) { ui.postDelayed(this, 60); return; }
            VolumeBar v = volumeBar;
            volumeLeaving = true;
            renewStill();
            v.animate().alpha(0).setDuration(220).withEndAction(() -> { if (v.held) { volumeLeaving = false; v.setAlpha(1); hold(volumeFrozen); } else if (v == volumeBar) volumeGone(); }).start();
        }
    };

    /**
     * The panel of the unit is closed: the picture steps aside for the time of a new one, then covers the page again until our bar is gone.
     * With one step of the wheel after another, the picture of the first came back each time (up to 15 s old).
     */
    private void renewStill() {
        if (still == null) return;
        still.animate().cancel();
        still.setAlpha(0);
        shootSoon(120);
        Runnable seen = () -> { if (volumeLeaving) shootSoon(34); };   // drawn without it, and on the screen
        if (android.os.Build.VERSION.SDK_INT >= 29 && still.isAttachedToWindow()) still.getViewTreeObserver().registerFrameCommitCallback(() -> ui.post(seen));
    }

    private void volumeGone() {
        if (!volumeOpen) return;
        volumeOpen = volumeLeaving = volumeFrozen = volumeBar.held = false;
        ui.removeCallbacks(volumeOver);
        volumeBar.animate().cancel();
        volumeBar.setAlpha(0);
        hold(false);
        if (stillOld) { still.clear(); stillOld = false; }
        shootSoon(150);
        if (!paused) volumeSheet.standBy();
    }

    /** Over another app nothing looks once a second at what plays (mediaTicker): done when the volume opens. */
    void hear() {
        if (isDestroyed() || mediaTitle == null) return;
        tw.heardByAndroid(audio.isMusicActive());
        if (radio()) listenToRadio(cur);
        showMedia();
    }

    /** Same thing for the volume over another app. */
    void sound(Popup v) {
        v.colour = volumeColor();
        v.sound = v.under = null;   // the same window serves every time: nothing of the last song may stay
        v.logo = null;
        v.logoTint = 0;             // (the one of an icon painted the next cover over)
        if (cur == null) return;
        Object[] src = source(cur.pkg);
        Bitmap b = radio() ? trimmed(cur.small) : square(cur.art);
        String[] song = song((String) src[0]);
        v.sound = song[0];
        v.under = song[1];
        if (b != null) v.logo = new android.graphics.drawable.BitmapDrawable(getResources(), radio() && Ui.day ? dayLogo(b, deep(stationColor(cur.art), .24f)) : b);
        else {
            boolean phone = isPhone(cur.pkg);
            v.logo = phone ? new Ui.PhoneLogo(this, false, false) : getDrawable((Integer) src[2]).mutate();
            v.logoTint = phone ? Ui.PHONE : Ui.INK;
        }
    }

    /** Of the volume, as for the player: the colour chosen, or that of what plays with the option media_own. */
    private int volumeColor() { return !mediaOwn ? accent : cur == null ? 0xFF2A5C8E : radio() ? stationColor(cur.art) : musicColor(); }

    /** The middle of a cover: those of the videos are wide. */
    private static Bitmap square(Bitmap b) {
        if (b == null || b.getWidth() == b.getHeight()) return b;
        int s = Math.min(b.getWidth(), b.getHeight());
        return Bitmap.createBitmap(b, (b.getWidth() - s) / 2, (b.getHeight() - s) / 2, s, s);
    }

    /** Logo and name of what is playing, as in the player of the top bar. */
    private void volumeSound() {
        int colour = mediaOwn ? volumeColor() : Ui.scale(accent, .7f) | 0xFF000000, ink = 0, high = px(66), wide = high;
        String name = "Volume", under = null;
        android.graphics.drawable.Drawable d = null;
        if (cur != null) {
            Object[] src = source(cur.pkg);
            Bitmap b = radio() ? trimmed(cur.small) : square(cur.art);
            String[] song = song((String) src[0]);
            name = song[0];
            under = song[1];
            if (b != null) {
                wide = Math.min(px(140), high * b.getWidth() / b.getHeight());
                d = new android.graphics.drawable.BitmapDrawable(getResources(), b);
                if (radio()) d = new Duo(d, new android.graphics.drawable.BitmapDrawable(getResources(), dayLogo(b, deep(stationColor(cur.art), .24f))), true);
            } else {
                boolean phone = isPhone(cur.pkg);
                d = phone ? new Ui.PhoneLogo(this, false, false) : getDrawable((Integer) src[2]).mutate();
                ink = phone ? Ui.PHONE : OVER;
            }
            int y = (px(88) - high) / 2;
            d.setBounds(px(28), y, px(28) + wide, y + high);
        }
        volumeBar.sound(colour, d, ink, name, under);
    }

    /** What the volume says of what plays: title and artist, else the name of the source. */
    private String[] song(String source) {
        String t = cur.title != null && !cur.title.trim().isEmpty() ? cur.title : source;
        return new String[]{t, cur.artist != null && !cur.artist.trim().isEmpty() ? cur.artist : t.equals(source) ? null : source};
    }

    /** Our bar would cover the top of the panel: it comes back once the panel is closed, or a few seconds after the last touch. */
    private final Runnable panelWatch = new Runnable() {
        @Override public void run() {
            boolean open = HomeService.panelOpen();
            panelSeen |= open;
            if (open || !panelSeen && SystemClock.elapsedRealtime() < pullUntil) { ui.postDelayed(this, 250); return; }
            barBack();
        }
    };

    private void openDrawer() {
        freeStill();
        if (drawerSheet == null) hideNav();
        page = 0;
        menuLeaving = false;
        fillDrawer();
        drawer.setVisibility(View.VISIBLE);
        View panel = drawer.getChildAt(0);
        panel.animate().cancel();
        panel.setAlpha(0f);
        panel.setScaleX(0.97f);
        panel.setScaleY(0.97f);
        panel.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(160).start();
    }

    private boolean menuLeaving;

    private boolean menuOpen() { return drawer.getVisibility() == View.VISIBLE && !menuLeaving; }

    /** Closes the way it opened. */
    private void closeDrawer() {
        if (drawer == null || !menuOpen()) return;
        menuLeaving = true;
        View d = drawer;
        drawer.getChildAt(0).animate().alpha(0f).scaleX(0.97f).scaleY(0.97f).setDuration(140).withEndAction(() -> { if (d == drawer && menuLeaving) dropDrawer(); }).start();
    }

    /** At once: something else takes the screen. */
    private void dropDrawer() {
        if (drawer == null || drawer.getVisibility() != View.VISIBLE) return;
        menuLeaving = false;
        drawer.getChildAt(0).animate().cancel();
        drawer.setVisibility(View.GONE);
        if (nav.shown) return;   // the map never left
        ui.removeCallbacks(showNavRunnable);
        ui.postDelayed(showNavRunnable, 50);
    }

    private void fillDrawer() {
        List<Apps.AppInfo> apps = Apps.ordered(this);
        int total = apps.size();
        int pages = Math.max(1, (total + PAGE - 1) / PAGE);
        page = Math.max(0, Math.min(page, pages - 1));
        drawerGrid.removeAllViews();
        int cellW = (drawerGrid.getWidth() > 0 ? drawerGrid.getWidth() : px(1040)) / 6;
        int cellH = (drawerGrid.getHeight() > 0 ? drawerGrid.getHeight() : px(420)) / 2;
        for (int i = page * PAGE; i < Math.min(total, (page + 1) * PAGE); i++) {
            Apps.AppInfo a = apps.get(i);
            final int index = i;
            LinearLayout cell = col(this);
            cell.setGravity(Gravity.CENTER);
            cell.addView(appIcon(this, a, 112), lp(112, 112));
            TextView l = text(this, a.label, 22, INK, false);
            l.setGravity(Gravity.CENTER);
            l.setPadding(px(4), px(12), px(4), 0);
            l.setMaxWidth(cellW - px(8));
            cell.addView(l, new LinearLayout.LayoutParams(-2, -2));
            cell.setContentDescription(a.label);
            cell.setOnClickListener(v -> { if (!Apps.isOwn(this, a)) dropDrawer(); open(a); });
            cell.setOnLongClickListener(v -> { appMenu(apps, index); return true; });
            press(cell, 12);
            drawerGrid.addView(hitArea(cell), cellParams(cellW, cellH));
        }
        drawerDots.removeAllViews();
        for (int i = 0; i < pages; i++) {
            View d = new View(this);
            d.setBackground(circle(i == page ? INK : DOT, 0, 0));
            LinearLayout.LayoutParams p = lp(9, 9);
            p.setMargins(px(6), 0, px(6), 0);
            final int target = i;
            d.setOnClickListener(v -> { if (target != page) slidePage(target - page); });
            drawerDots.addView(d, p);
        }
        if (drawerGrid.getWidth() == 0) drawerGrid.post(this::fillDrawerIfSized);
    }

    private void slidePage(int dir) {
        int before = page;
        page += dir;
        fillDrawer();
        if (page == before) return; // already on the first or last page
        drawerGrid.setTranslationX(dir * px(160));
        drawerGrid.setAlpha(0f);
        drawerGrid.animate().translationX(0).alpha(1f).setDuration(180).start();
    }

    private GridLayout.LayoutParams cellParams(int w, int h) {
        GridLayout.LayoutParams p = new GridLayout.LayoutParams();
        p.width = w; p.height = h;
        return p;
    }

    /**
     * Only the icon and its name react: the rest of the grid cell is dead space,
     * so a tap there falls through to the panel (which closes the menu) instead of opening an app.
     */
    private View hitArea(View target) {
        FrameLayout f = new FrameLayout(this);
        f.addView(target, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
        return f;
    }

    private void fillDrawerIfSized() { if (drawerGrid.getWidth() > 0) fillDrawer(); }

    private void appMenu(List<Apps.AppInfo> apps, int i) {
        Apps.AppInfo a = apps.get(i);
        Ui.Dlg d = new Ui.Dlg(this, a.label)
                .card(R.drawable.ms_apps_f, "Changer l'ordre", null, () -> startActivity(new Intent(this, SettingsActivity.class).putExtra("section", SettingsActivity.APPS), still()))
                .card(R.drawable.ms_edit_f, "Renommer", null, () -> rename(a));
        if (Apps.canHide(this, a)) d.card(R.drawable.ms_visibility_off_f, "Masquer du menu", null, () -> { Apps.setHidden(this, a.key(), true); fillDrawer(); toast(this, "À retrouver dans Launcher → Applis → Masquées"); });
        if (!Apps.isOwn(this, a)) d.card(R.drawable.ms_info_f, "Infos de l'appli", null, () -> safeStart(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + a.cn.getPackageName()))))
                .card(R.drawable.ms_delete_f, "Désinstaller", null, () -> safeStart(new Intent(Intent.ACTION_DELETE, Uri.parse("package:" + a.cn.getPackageName()))));
        d.show();
    }


    /** Long press on the « Service » tile: what is left before the oil change, or the oil change done. */
    private void service() {
        Service s = tw.drive.service;
        Ui.Dlg d = new Ui.Dlg(this, "Kilomètres avant la vidange");
        d.field(s.known() ? "" + Math.max(0, s.left()) : "", "Par exemple 5430", InputType.TYPE_CLASS_NUMBER)
                .key("Annuler", null).key("Vidange faite", this::serviceDone).mainKey("Enregistrer", () -> {
                    try { s.set(Integer.parseInt(d.typed())); tw.keepService(); } catch (NumberFormatException e) { toast(this, "Aucun kilométrage saisi"); }
                }).show();
    }

    /** « Trajet » touched: back to 0 with the one of the dashboard, or taken over from it. */
    private void trip() {
        Drive d = tw.drive;
        Ui.Dlg w = new Ui.Dlg(this, "Trajet");
        w.corner(0, d.mine() ? "Après 2 h d'arrêt : continue" : "Après 2 h d'arrêt : repart à 0", () -> { d.mine(!d.mine()); tw.keepDrive(); trip(); });
        w.figures(new String[]{"Distance, km", "Consommation, l/100"}, new String[]{figure(d.trip()), figure(d.tripAverage())})
                .key("Annuler", null).key("Remettre à 0", () -> { d.newTrip(); tw.keepDrive(); })
                .mainKey("Enregistrer", () -> {
                    float km = w.figure(0), l = w.figure(1);
                    if (!(km >= 0 && km < 10_000)) { toast(this, "Aucune distance saisie"); return; }
                    // what was not changed is not typed: the exact figures stay behind the rounded ones
                    boolean same = figure(km).equals(figure(d.trip()));
                    d.takeTrip(same ? d.trip() : km, l >= 1 && l <= 30 && !figure(l).equals(figure(d.tripAverage())) ? l : Float.NaN, Float.NaN);
                    tw.keepDrive();
                }).show();
    }
    private static String figure(float f) { return Float.isNaN(f) ? "" : String.format(Locale.FRANCE, "%.1f", f); }

    private void serviceDone() {
        new Ui.Dlg(this, "Vidange faite ?").message("Le compteur repart à 10 000 km.")
                .key("Annuler", null).mainKey("Oui, remettre à 10 000 km", () -> { tw.drive.service.set(Service.EVERY); tw.keepService(); }).show();
    }

    private void rename(Apps.AppInfo a) {
        Ui.Dlg d = new Ui.Dlg(this, "Renommer");
        d.field(a.label, "Nom d'origine", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES)
                .key("Annuler", null).key("Nom d'origine", () -> rename(a, "")).mainKey("OK", () -> rename(a, d.typed())).show();
    }

    private void rename(Apps.AppInfo a, String name) {
        SharedPreferences.Editor ed = prefs.edit();
        if (name.isEmpty()) ed.remove("rename_" + a.key()); else ed.putString("rename_" + a.key(), name);
        ed.apply();
        Apps.invalidate();
        rebuild();
        openDrawer();
    }

    /** Panel that turns horizontal swipes into page changes without stealing taps from the icons. */
    private class SwipePanel extends FrameLayout {
        private float downX;
        private final int slop = ViewConfiguration.get(MainActivity.this).getScaledTouchSlop() * 3;
        SwipePanel(Context c) { super(c); }
        @Override public boolean onInterceptTouchEvent(MotionEvent e) {
            if (e.getAction() == MotionEvent.ACTION_DOWN) downX = e.getX();
            return e.getAction() == MotionEvent.ACTION_MOVE && Math.abs(e.getX() - downX) > slop;
        }
        @Override public boolean onTouchEvent(MotionEvent e) {
            if (e.getAction() == MotionEvent.ACTION_DOWN) downX = e.getX();
            if (e.getAction() == MotionEvent.ACTION_UP) {
                float dx = e.getX() - downX;
                if (dx < -slop) slidePage(1); else if (dx > slop && page > 0) slidePage(-1);
                else if (Math.abs(dx) < slop) closeDrawer();   // tap on an empty spot of the panel
            }
            return true;
        }
    }

    // ---------------------------------------------------------------- clock, volume

    /** "Jeudi 17 Décembre": capital on each word. */
    private static String capitals(String format, Date now) {
        StringBuilder d = new StringBuilder();
        for (String w : new SimpleDateFormat(format, Locale.FRANCE).format(now).split(" "))
            d.append(d.length() == 0 ? "" : " ").append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
        return d.toString();
    }

    private void updateClock() {
        if (clock == null) return;
        showOutside();
        boolean h24 = prefs.getBoolean("h24", true);
        Date now = new Date();
        clock.setText(new SimpleDateFormat(h24 ? "HH:mm" : "h:mm a", Locale.FRANCE).format(now));
        boolean hasT = weatherFresh();
        topTemp.setText(hasT ? Math.round(prefs.getFloat("w_temp", 0)) + "°C" : "");
        int info = topInfo(prefs);
        boolean two = hasT && info == 3;
        topTemp.setVisibility(two ? View.VISIBLE : View.GONE);
        topSep.setVisibility(two ? View.VISIBLE : View.GONE);
        infoSep.setVisibility(info == 0 || info == 2 && !hasT ? View.GONE : View.VISIBLE);
        // "Mercredi 23 Septembre" is too long at this size: short month, then short day too
        float room = ((View) date.getParent()).getWidth() - px(24);
        String s = capitals("EEEE d MMMM", now);
        if (room > 0 && date.getPaint().measureText(s) > room) s = capitals("EEEE d MMM", now);
        if (room > 0 && date.getPaint().measureText(s) > room) s = capitals("EEE d MMM", now);
        date.setText(info == 2 ? topTemp.getText() : info == 0 ? "" : s);   // alone, the temperature takes the place of the date: centred between the two lines
        if (bigClock != null) {
            bigClock.setText(new SimpleDateFormat(h24 ? "HH:mm" : "h:mm", Locale.FRANCE).format(now));
            String full = new SimpleDateFormat("EEEE d MMMM", Locale.FRANCE).format(now);
            full = Character.toUpperCase(full.charAt(0)) + full.substring(1);
            // As wide as the clock (a typical time: the width must not change every minute); short dates ("Lundi 4 mai") stop at 44
            android.graphics.Paint q = new android.graphics.Paint(bigDate.getPaint());   // always measured at the same size: widths are rounded, the date changed a little after the first minute
            q.setTextSize(200);
            float size = 200 * bigClock.getPaint().measureText("20:33") * 1.055f / q.measureText(full);
            bigDate.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, Math.min(px(44), size));
            bigDate.setText(full);
        }
    }

    /** Wi-Fi or network bars in colour = Internet available, grey Wi-Fi = none. */
    private void updateIndicators() {
        if (netIcon == null) return;
        boolean online = false, mobile = false;
        try {
            ConnectivityManager cm = getSystemService(ConnectivityManager.class);
            NetworkCapabilities nc = cm.getNetworkCapabilities(cm.getActiveNetwork());
            online = nc != null && nc.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
            mobile = nc != null && nc.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR);
        } catch (Exception ignored) { }
        netIcon.setImageResource(online && mobile ? R.drawable.ms_signal_cellular_alt : R.drawable.ms_wifi);
        tint(netIcon, online ? ACCENT : OFFLINE);
        netIcon.setContentDescription(online ? "Internet connecté" : "Pas d'Internet");
    }

    private final Runnable mediaTicker = new Runnable() {
        @Override public void run() {
            Tw.Now n = tw.now();   // the stock players do not announce a pause: compare once a second
            if (n != null && cur != null && n.pkg.equals(cur.pkg)) {
                if (n.playing != cur.playing || wantUntil > 0 && SystemClock.elapsedRealtime() > wantUntil) { if (SystemClock.elapsedRealtime() > wantUntil) wantUntil = 0; showMedia(); } else { cur.pos = n.pos; cur.dur = n.dur; cur.at = n.at; }
            }
            if (tw.heardByAndroid(audio.isMusicActive()) || cur != null && (cur.lent && !tw.btFresh() || cur.until > 0 && SystemClock.elapsedRealtime() > cur.until)) showMedia();
            if (radio()) {   // the programme changes without any other sign
                String was = tw.stationName();
                int at = tw.freq;
                listenToRadio(cur);
                if (at != tw.freq || !java.util.Objects.equals(was, tw.stationName()) || !java.util.Objects.equals(cur.show, tw.programme.now(SystemClock.elapsedRealtime()))) showMedia();
            }
            updateProgress();
            android.graphics.Rect tile = nav.shown ? navRect() : null;
            if (tile != null && !navHeld() && !touching && !tile.equals(navPlaced)) { nav.shown = false; showNav(true); }
            ui.postDelayed(this, 1000);
        }
    };

    private static String mmss(long ms) { long s = Math.max(0, ms / 1000); return (s / 60) + ":" + String.format(Locale.ROOT, "%02d", s % 60); }

    private void updateProgress() {
        updateMiniProgress();
        if (mediaBar == null) return;
        View row = (View) mediaBar.getParent();
        if (cur == null || cur.dur <= 0) { row.setVisibility(View.GONE); return; }
        long pos = cur.position(), dur = cur.dur;
        row.setVisibility(View.VISIBLE);
        int w = mediaBar.getWidth();
        ViewGroup.LayoutParams lp = mediaFill.getLayoutParams();
        lp.width = (int) (w * (pos / (double) dur));
        mediaFill.setLayoutParams(lp);
        mediaKnob.setTranslationX(Math.max(0, Math.min(w - px(18), lp.width - px(9))));
        mediaTime.setText(mmss(pos));
        mediaEnd.setText(mmss(dur));
    }

    /** Headlights switch the home screen to night. */
    private void showCar() {
        android.view.WindowManager.LayoutParams w = getWindow().getAttributes();
        float level = tw.lights == 1 && prefs.getBoolean("night_dim", true) ? prefs.getInt("night_level", 35) / 100f : -1f;
        if (w.screenBrightness != level) { w.screenBrightness = level; getWindow().setAttributes(w); }   // the lights or the setting changed
        showOutside();
    }

    private boolean ice;

    /** Bottom bar: what the car measures, never the weather instead. 4 °C or less: a snowflake, the road may be icy. Like the car's own, it stays until 6 °C is passed. */
    private void showOutside() {
        if (temp == null) return;
        float t = tw.outside();
        int r = Math.round(t);
        ice = !Float.isNaN(t) && r <= (ice ? 6 : 4);
        temp.setText(Float.isNaN(t) ? "--°" : r + "°");
        tempIcon.setImageResource(ice ? R.drawable.ms_ac_unit : R.drawable.ms_thermometer);
        tint(tempIcon, ice ? ICE : ORANGE);
    }

    /** Reduced while it is read: a cover can be a huge picture, and Android stops the app that draws one of more than 100 MB. */
    private static Bitmap cover(byte[] pic) {
        android.graphics.BitmapFactory.Options o = new android.graphics.BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        android.graphics.BitmapFactory.decodeByteArray(pic, 0, pic.length, o);
        o.inJustDecodeBounds = false;
        for (o.inSampleSize = 1; Math.max(o.outWidth, o.outHeight) / o.inSampleSize > 800; ) o.inSampleSize *= 2;
        return android.graphics.BitmapFactory.decodeByteArray(pic, 0, pic.length, o);
    }

    /** Cover embedded in the file the stock Music app plays, read once per file off the UI thread. */
    private Bitmap fileCover() {
        final String path = tw.path;
        if (path == null) return null;
        if (path.equals(coverPath)) return coverArt;
        coverPath = path;
        coverArt = null;
        new Thread(() -> {
            Bitmap b = null;
            android.media.MediaMetadataRetriever r = new android.media.MediaMetadataRetriever();
            try {
                r.setDataSource(path);
                byte[] pic = r.getEmbeddedPicture();
                if (pic != null) b = cover(pic);
            } catch (Exception ignored) {
            } finally { try { r.release(); } catch (Exception ignored) { } }
            final Bitmap art = b;
            ui.post(() -> { if (path.equals(coverPath)) { coverArt = art; if (art != null) showMedia(); } });
        }).start();
        return null;
    }

    // ---------------------------------------------------------------- media

    private boolean listenerEnabled() {
        String s = Settings.Secure.getString(getContentResolver(), "enabled_notification_listeners");
        return s != null && s.contains(getPackageName());
    }

    private final MediaController.Callback mediaCb = new MediaController.Callback() {
        @Override public void onMetadataChanged(MediaMetadata m) { noteTitles(); showMedia(); }
        @Override public void onPlaybackStateChanged(PlaybackState s) {   // another source may have taken over
            int st = s == null ? -1 : s.getState();
            if (st == lastState) { if (playIcon != null) updateProgress(); return; }
            lastState = st;
            refreshController();
        }
        @Override public void onSessionDestroyed() { refreshController(); }
    };

    private final MediaSessionManager.OnActiveSessionsChangedListener sessionsCb = list -> pickController(list);

    private void bindMedia() {
        if (mediaTitle == null) return;
        if (!listenerEnabled()) {
            showMedia();   // radio, music and Bluetooth of the unit need no permission
            if (cur == null) fitSong("Aucune lecture", "Activer « titre en cours » dans les réglages", false);
            return;
        }
        ComponentName me = new ComponentName(this, MediaListener.class);
        try {
            msm.removeOnActiveSessionsChangedListener(sessionsCb);
            msm.addOnActiveSessionsChangedListener(sessionsCb, me, ui);
            pickController(msm.getActiveSessions(me));
        } catch (SecurityException e) {
            fitSong("Aucune lecture", "Accès refusé", false);
        }
    }

    private final List<MediaController> watched = new java.util.ArrayList<>();
    private int lastState = -2;

    /**
     * The tile and the top-bar player follow the source actually in use (radio, Bluetooth, music, Spotify…):
     * every session is watched, so a source that starts playing takes the tile at once.
     */
    private void pickController(List<MediaController> list) {
        for (MediaController c : watched) c.unregisterCallback(mediaCb);
        watched.clear();
        if (list != null) for (MediaController c : list) { c.registerCallback(mediaCb, ui); watched.add(c); }
        noteTitles();
        pickedSource = tw.source;
        pickedPhone = tw.phone;
        pickedGone = tw.goneAt;
        List<MediaController> usable = allowed(list);
        controller = pick(usable, HomeService.lastApp, mediaPackage());
        if (phoneLinked() && !plays(controller)) for (MediaController c : usable) if (isPhone(c.getPackageName())) { controller = c; break; }
        showMedia();
    }

    private int pickedSource = -1;   // state of the unit when the player was chosen
    private boolean pickedPhone;
    private long pickedGone;

    private static boolean plays(MediaController c) {
        PlaybackState s = c == null ? null : c.getPlaybackState();
        return s != null && s.getState() == PlaybackState.STATE_PLAYING;
    }

    private static boolean isPhone(String pkg) { return source(pkg)[0].equals("CarPlay"); }

    /** A phone is on CarPlay: ZLINK said so, or left a session (the launcher can start after it). */
    private boolean phoneLinked() {
        if (tw.phone) return true;
        if (tw.goneAt == 0) for (MediaController c : watched) if (isPhone(c.getPackageName())) return true;
        return false;
    }

    /** What a phone gone from CarPlay left behind: the session of ZLINK, and the last title in the one of Bluetooth. Not once it plays or says something new. */
    private boolean leftover(MediaController c) {
        if (tw.goneAt == 0 || plays(c)) return false;
        Said t = said.get(c.getSessionToken());
        return isPhone(c.getPackageName()) || t != null && t.at < tw.goneAt;
    }

    /** The radio app keeps its last station in its session: worth nothing once the unit has left the tuner, above all with CarPlay on. */
    private boolean oldStation(MediaController c) {
        if (tw.source < 0 || tw.source == Tw.RADIO) return false;
        if (Tw.PKG_RADIO.equals(c.getPackageName())) return true;   // the tuner of the unit is only heard on its own source, whatever its session says
        Apps.AppInfo r = Apps.slot(this, "radio");
        return r != null && r.cn.getPackageName().equals(c.getPackageName()) && (tw.source != Tw.APP || phoneLinked() || !plays(c));
    }

    /** CarPlay without a usable session: at least its name and its colour, rather than another source. */
    private Tw.Now phoneNow() {
        Apps.AppInfo a = Apps.slot(this, "carplay");
        if (a == null) return null;
        Tw.Now n = new Tw.Now();
        n.pkg = a.cn.getPackageName();
        n.title = "CarPlay";
        n.playing = tw.phonePlays;
        n.unnamed = true;
        borrow(n);
        return n;
    }

    /** ZLINK's own word first, when it gives one; else the phone may still say it over Bluetooth. Only what is being said right now, never an old title. */
    private void borrow(Tw.Now n) {
        if (CarPlaySong.it.known()) { CarPlaySong.it.lend(n); return; }
        for (MediaController c : watched) {
            if (!isPhone(c.getPackageName()) && !c.getPackageName().equals("com.android.bluetooth") || !plays(c)) continue;
            describe(n, c.getPlaybackState(), c.getMetadata());
            if (!"CarPlay".equals(n.title)) return;
        }
        if (tw.btFresh()) { tw.lend(n); return; }
        // seen in the car: the unit's Bluetooth app also keeps the phone's title in one of its sessions, marked paused since the sound goes through ZLINK
        long now = SystemClock.elapsedRealtime(), best = 0;
        MediaController from = null;
        for (MediaController c : watched) {
            Said t = said.get(c.getSessionToken());
            if (t != null && !t.title.isEmpty() && t.at > best && tw.sinceLink(t.at) && !tw.passed(t.at) && now - t.at < life(c)) { best = t.at; from = c; }
        }
        if (from == null) return;
        describe(n, from.getPlaybackState(), from.getMetadata());
        if (!plays(from)) n.dur = 0;   // its clock is stopped: no false progress
        n.until = best + life(from);
    }

    /** The phone cuts Bluetooth once on CarPlay: at the end of the song nobody says the next title. Rather no title than a wrong one. */
    private static long life(MediaController c) {
        long d = c.getMetadata() == null ? 0 : c.getMetadata().getLong(MediaMetadata.METADATA_KEY_DURATION);
        return d < 10_000 ? 5 * 60_000 : d + 5000;
    }

    /** What a session of the unit's Bluetooth app says, and since when. */
    private static final class Said {
        final String title; final long at;
        Said(String title, long at) { this.title = title; this.at = at; }
    }

    private final java.util.Map<android.media.session.MediaSession.Token, Said> said = new java.util.HashMap<>();

    /** Dates each title, always: one already there before the phone went on CarPlay is an old one. */
    private void noteTitles() {
        java.util.Map<android.media.session.MediaSession.Token, Said> old = new java.util.HashMap<>(said);
        said.clear();
        for (MediaController c : watched) {
            if (!c.getPackageName().equals(Tw.PKG_BT)) continue;
            String t = c.getMetadata() == null ? null : c.getMetadata().getString(MediaMetadata.METADATA_KEY_TITLE);
            t = t == null ? "" : t.trim();
            Said s = old.get(c.getSessionToken());
            if (s == null) for (Said o : old.values()) if (o.title.equals(t)) s = o;   // same title in a new session: not news
            said.put(c.getSessionToken(), s != null && s.title.equals(t) ? s : new Said(t, SystemClock.elapsedRealtime()));
        }
    }

    private static final String ANDROID_BT = "com.android.bluetooth";

    /** The unit's Bluetooth app has no cover; Android's own session sometimes has it, for the same song. */
    private Bitmap btCover(String title) {
        for (MediaController c : watched) {
            MediaMetadata m = c.getPackageName().equals(ANDROID_BT) ? c.getMetadata() : null;
            if (m != null && title != null && title.equals(m.getString(MediaMetadata.METADATA_KEY_TITLE))) return art(m);
        }
        return null;
    }

    /** Package of the app chosen for the music tile (long press on the tile). */
    private String mediaPackage() {
        Apps.AppInfo a = Apps.slot(this, "media");
        return a == null ? null : a.cn.getPackageName();
    }

    /** Default apps the music tile may show. */
    private static final String[] PLAYERS = {"media", "radio", "bt", "carplay"};

    private boolean isDefault(String pkg) {
        for (String id : PLAYERS) { Apps.AppInfo a = Apps.slot(this, id); if (a != null && a.cn.getPackageName().equals(pkg)) return true; }
        return false;
    }

    private List<MediaController> allowed(List<MediaController> all) {
        List<MediaController> l = new java.util.ArrayList<>();
        if (all != null) for (MediaController c : all) if (isDefault(c.getPackageName()) && !oldStation(c) && !leftover(c)) l.add(c);
        return l;
    }

    /** Stock source: tuner and Bluetooth belong to whichever default app is chosen for them, stock music only to itself. */
    private Tw.Now stock() {
        Tw.Now n = tw.now();
        if (n == null) return null;
        if (n.pkg.equals(Tw.PKG_MUSIC)) return isDefault(n.pkg) ? n : null;
        return Apps.slot(this, n.pkg.equals(Tw.PKG_RADIO) ? "radio" : "bt") != null ? n : null;
    }

    /** What is playing first, else the media app opened last, else the tile's app, else the most recent session. */
    static MediaController pick(List<MediaController> list, String opened, String chosen) {
        MediaController first = null, playing = null, wasOpened = null, wasChosen = null;
        if (list != null) for (MediaController c : list) {
            PlaybackState s = c.getPlaybackState();
            if (first == null) first = c;
            if (playing == null && s != null && (s.getState() == PlaybackState.STATE_PLAYING || s.getState() == PlaybackState.STATE_BUFFERING)) playing = c;
            if (wasOpened == null && c.getPackageName().equals(opened)) wasOpened = c;
            if (wasChosen == null && c.getPackageName().equals(chosen)) wasChosen = c;
        }
        return playing != null ? playing : wasOpened != null ? wasOpened : wasChosen != null ? wasChosen : first;
    }

    /** Sessions die and come back when an app restarts: always act on a fresh one. */
    private void refreshController() {
        if (!listenerEnabled()) return;
        try { pickController(msm.getActiveSessions(new ComponentName(this, MediaListener.class))); }
        catch (SecurityException ignored) { }
    }

    private void showMedia() {
        if (mediaTitle == null) return;
        String before = cur == null ? null : cur.pkg;
        cur = nowPlaying();
        if (radio()) onAir(cur);
        if (volumeOpen) volumeSound();   // another source meanwhile
        popups.song();
        if (cur == null || before != null && !before.equals(cur.pkg) || cur.playing == wantPlaying) wantUntil = 0;
        if (SystemClock.elapsedRealtime() < wantUntil) {
            cur.pos = cur.position();   // the bar stops or restarts with the button
            cur.at = SystemClock.elapsedRealtime();
            cur.playing = wantPlaying;
        }
        String title = cur == null ? null : cur.title, artist = cur == null ? null : cur.artist;
        boolean phone = cur != null && isPhone(cur.pkg);
        Object[] look = source(cur == null ? mediaPackage() : cur.pkg);
        Bitmap art = cur == null ? null : cur.art;
        fitSong(title == null ? "Aucune lecture" : title, artist == null ? "" : artist, phone && art == null);
        showRadio();
        if (!radio()) paintTile(musicColor());
        frame(mediaArt, art == null && phone);
        if (art != null || phone) {
            mediaArt.setPadding(0, 0, 0, 0);
            if (art != null) { bare(mediaArt); mediaArt.setImageBitmap(art); } else phoneLogo(mediaArt);
        } else {   // no cover (radio, some Bluetooth phones): the source's own glyph and colour
            bare(mediaArt);
            mediaArt.setImageResource((Integer) look[2]);
            if (mediaOwn) mediaArt.setColorFilter((Integer) look[1]); else tint(mediaArt, ACCENT);
            mediaArt.setPadding(px(30), px(30), px(30), px(30));
        }
        boolean playing = cur != null && cur.playing;
        playIcon.setImageResource(playing ? R.drawable.ms_pause_f : R.drawable.ms_play_arrow_f);
        updateMini();
        updateProgress();
        songInPicture();
    }

    private static final int LOGO = 104, SONG = 136, SONG_EDGE = 12;   // width of the CarPlay logo alone: narrower than a cover; height left for the words

    /** Title and artist as large as the room allows: big when short, smaller only when long. The artist first, on one line if it can be; the title takes all the rest. */
    private void fitSong(String title, String artist, boolean logo) {
        String key = title + "\n" + artist + "\n" + logo;
        if (key.equals(mediaTitle.getTag())) return;
        mediaTitle.setTag(key);
        int wide = logo ? LOGO : COVER, w = px(MUSIC_TEXT + COVER - wide - SONG_EDGE);
        if (mediaArt.getLayoutParams().width != px(wide)) { mediaArt.getLayoutParams().width = px(wide); mediaArt.requestLayout(); }
        int size = 24, high = 0;   // 46 and 30 were tried in the car: far too large (31 December 2026)
        if (!artist.isEmpty()) {
            while (size > 16 && !holds(mediaArtist, artist, size, w, size > 21 ? 1 : 2, px(SONG / 2))) size--;
            high = tall(mediaArtist, artist, size, w, 2) + px(4);
        }
        mediaArtist.setMaxLines(2);
        mediaArtist.setText(artist);
        mediaArtist.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, px(size));
        mediaArtist.setVisibility(artist.isEmpty() ? View.GONE : View.VISIBLE);
        int big = 34;
        while (big > 17 && !holds(mediaTitle, title, big, w, big > 24 ? 2 : 3, px(SONG) - high)) big--;
        mediaTitle.setMaxLines(big > 24 ? 2 : 3);   // too long even at the smallest size: cut, never smaller
        mediaTitle.setText(title);
        mediaTitle.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, px(big));
    }

    private int tall(TextView v, String s, int size, int w, int lines) {
        android.text.TextPaint p = new android.text.TextPaint(v.getPaint());
        p.setTextSize(px(size));
        return android.text.StaticLayout.Builder.obtain(s, 0, s.length(), p, w).setMaxLines(lines).build().getHeight();
    }

    /** All of it, in that many lines and that height, without cutting a word. */
    private boolean holds(TextView v, String s, int size, int w, int lines, int high) {
        android.text.TextPaint p = new android.text.TextPaint(v.getPaint());
        p.setTextSize(px(size));
        for (String word : s.split(" ")) if (p.measureText(word) > w) return false;
        android.text.StaticLayout l = android.text.StaticLayout.Builder.obtain(s, 0, s.length(), p, w).build();
        return l.getLineCount() <= lines && l.getHeight() <= high;
    }

    /** Largest size that shows the whole text of the music tile in that many lines. */
    private void fit(TextView v, String s, int max, int min, int lines) {
        if (s.contentEquals(v.getText()) && v.getTag() != null) return;
        v.setTag(s);
        v.setMaxLines(lines);   // too long even at the smallest size: cut, never smaller
        v.setText(s);
        android.text.TextPaint p = new android.text.TextPaint(v.getPaint());
        int w = px(v == radioFreq || v == radioShow ? radioWide : MUSIC_TEXT);
        for (int size = max; ; size--) {
            p.setTextSize(px(size));
            boolean fits = android.text.StaticLayout.Builder.obtain(s, 0, s.length(), p, w).build().getLineCount() <= (size > 22 ? Math.min(2, lines) : lines);
            for (String word : s.split(" ")) fits &= p.measureText(word) <= w;   // never cuts a word
            if (size > min && !fits) continue;
            v.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, px(size));
            return;
        }
    }

    /** The stock source (radio, music, Bluetooth) when it is the one heard, else the Android app playing. */
    private Tw.Now nowPlaying() {
        Tw.Now n = stock();
        PlaybackState s = controller == null ? null : controller.getPlaybackState();
        boolean appPlays = s != null && s.getState() == PlaybackState.STATE_PLAYING && !controller.getPackageName().startsWith("com.tw.")
                && !controller.getPackageName().equals("com.android.bluetooth");   // same sound as the stock Bluetooth source
        if (n != null && (n.playing || !appPlays)) {
            if (n.pkg.equals(Tw.PKG_MUSIC)) n.art = fileCover();
            else if (n.pkg.equals(Tw.PKG_BT)) n.art = btCover(n.title);
            return n;
        }
        if (!appPlays && tw.phone && (controller == null || !isPhone(controller.getPackageName()))) {
            Tw.Now p = phoneNow();
            if (p != null) return p;
        }
        if (controller == null) return null;
        n = new Tw.Now();
        n.pkg = controller.getPackageName();
        n.playing = s != null && s.getState() == PlaybackState.STATE_PLAYING;
        if (isPhone(n.pkg)) {
            n.title = "CarPlay";   // until it gives a title
            if (s == null || s.getState() == PlaybackState.STATE_NONE) n.playing = tw.phonePlays;   // seen in the car: ZLINK's session has no state
        }
        describe(n, s, controller.getMetadata());
        if ("CarPlay".equals(n.title)) borrow(n);
        return n;
    }

    private void describe(Tw.Now n, PlaybackState s, MediaMetadata m) {
        if (s != null) { n.pos = s.getPosition(); n.at = s.getLastPositionUpdateTime(); n.speed = s.getPlaybackSpeed(); }
        if (m == null) return;
        String name = m.getString(MediaMetadata.METADATA_KEY_TITLE);
        if (name != null && !name.trim().isEmpty()) n.title = name;
        n.artist = m.getString(MediaMetadata.METADATA_KEY_ARTIST);
        n.dur = s == null ? 0 : m.getLong(MediaMetadata.METADATA_KEY_DURATION);
        n.art = art(m);
    }

    private Bitmap art(MediaMetadata m) {
        for (String k : new String[]{MediaMetadata.METADATA_KEY_ALBUM_ART, MediaMetadata.METADATA_KEY_ART, MediaMetadata.METADATA_KEY_DISPLAY_ICON}) {
            Bitmap b = m.getBitmap(k);
            if (b != null) return b;
        }
        return artFromUri(m);
    }

    /** Some players only give a content:// link to the cover. */
    private Bitmap artFromUri(MediaMetadata m) {
        for (String k : new String[]{MediaMetadata.METADATA_KEY_ALBUM_ART_URI, MediaMetadata.METADATA_KEY_ART_URI, MediaMetadata.METADATA_KEY_DISPLAY_ICON_URI}) {
            String u = m.getString(k);
            if (u == null || !(u.startsWith("content") || u.startsWith("file") || u.startsWith("android.resource"))) continue;
            // shortcut: decoded on the UI thread, covers are small; move to a thread if the tile ever stutters
            try (java.io.InputStream in = getContentResolver().openInputStream(android.net.Uri.parse(u))) {
                java.io.ByteArrayOutputStream all = new java.io.ByteArrayOutputStream();
                byte[] buf = new byte[16384];
                for (int n; (n = in.read(buf)) > 0; ) all.write(buf, 0, n);
                Bitmap b = cover(all.toByteArray());
                if (b != null) return b;
            } catch (Exception ignored) { }
        }
        return null;
    }

    private void media(int key) {
        refreshController();
        if (key == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE && cur != null) {
            boolean want = !cur.playing;
            if (isPhone(cur.pkg)) tw.phonePlays = want;
            ui.post(() -> { wantPlaying = want; wantUntil = SystemClock.elapsedRealtime() + 6000; showMedia(); });   // after the order below has left
        }
        if (key != KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE && cur != null && isPhone(cur.pkg)) tw.skip();
        MediaController tuner = radio() && key != KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE ? otherRadio() : null;
        if (tuner != null) { station(tuner, key, 0); return; }
        if (cur != null && cur.pkg.startsWith("com.tw.") && stock() != null) {   // radio, music, Bluetooth of the unit
            if (key == KeyEvent.KEYCODE_MEDIA_NEXT) tw.next();
            else if (key == KeyEvent.KEYCODE_MEDIA_PREVIOUS) tw.previous();
            else tw.playPause();
            return;
        }
        boolean unnamed = cur != null && cur.unnamed;   // the session at hand belongs to another app: Android sends the key to whoever plays
        if (!unnamed && controller == null && key == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE && startChosenPlayer()) return;
        if (!unnamed && controller != null) {
            PlaybackState s = controller.getPlaybackState();
            int k = key;
            if (key == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE && s != null)   // explicit key: no double toggle
                k = s.getState() == PlaybackState.STATE_PLAYING ? KeyEvent.KEYCODE_MEDIA_PAUSE : KeyEvent.KEYCODE_MEDIA_PLAY;
            // Media button first: head-unit players (radio, Bluetooth) often only listen to those.
            boolean ok = controller.dispatchMediaButtonEvent(new KeyEvent(KeyEvent.ACTION_DOWN, k))
                    & controller.dispatchMediaButtonEvent(new KeyEvent(KeyEvent.ACTION_UP, k));
            if (!ok) {
                MediaController.TransportControls t = controller.getTransportControls();
                if (key == KeyEvent.KEYCODE_MEDIA_NEXT) t.skipToNext();
                else if (key == KeyEvent.KEYCODE_MEDIA_PREVIOUS) t.skipToPrevious();
                else if (k == KeyEvent.KEYCODE_MEDIA_PAUSE) t.pause(); else t.play();
            }
            ui.postDelayed(this::refreshController, 400);
            return;
        }
        // No session access: send a media key, the head unit routes it to the active source.
        audio.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, key));
        audio.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, key));
    }

    private static final String[] RADIO_SAYS = {MediaMetadata.METADATA_KEY_ARTIST, MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE, MediaMetadata.METADATA_KEY_DISPLAY_DESCRIPTION,
            MediaMetadata.METADATA_KEY_TITLE, MediaMetadata.METADATA_KEY_ALBUM, MediaMetadata.METADATA_KEY_DISPLAY_TITLE};

    /** Everything the radio app says to Android: its session, then its notification. Nothing is asked of the radio itself. */
    private List<String> radioSays() {
        List<String> l = new java.util.ArrayList<>();
        MediaController c = otherRadio();
        if (c == null) return l;
        MediaMetadata m = c.getMetadata();
        if (m != null) for (String k : RADIO_SAYS) { CharSequence t = m.getText(k); if (t != null && t.toString().trim().length() > 0) l.add(t.toString()); }
        List<String> n = MediaListener.radio.get(c.getPackageName());
        if (n != null) l.addAll(n);
        return l;
    }

    /** Name used to tell the station from the programme: the one of the tuner, else the title shown. */
    private void listenToRadio(Tw.Now n) {
        MediaController c = otherRadio();
        MediaMetadata m = c == null || !plays(c) ? null : c.getMetadata();
        tw.hearApp(m == null ? null : m.getString(MediaMetadata.METADATA_KEY_TITLE));
        String name = tw.stationName();
        tw.programme.app(radioSays(), name != null ? name : n.title, SystemClock.elapsedRealtime());
    }

    private void onAir(Tw.Now n) {
        listenToRadio(n);
        if (n.pkg.equals(Tw.PKG_RADIO)) { Tw.Now again = tw.now(); if (again != null) { n.title = again.title; n.artist = again.artist; n.art = again.art; n.small = again.small; n.square = again.square; n.tint = again.tint; } }   // the app may just have told another station
        n.show = tw.programme.now(SystemClock.elapsedRealtime());
        if (!n.pkg.equals(Tw.PKG_RADIO)) {
            tw.dressApp(n);
            if (n.show != null && n.artist != null && n.artist.contains(n.show)) n.artist = tw.freq > 0 ? Tw.frequency(tw.band, tw.freq) : "";   // the app says it there: not twice
        }
    }

    /** Radio app of another maker (NavRadio) at the tuner: the unit only passes its station orders on to its own Radio app. */
    private MediaController otherRadio() {
        Apps.AppInfo a = Apps.slot(this, "radio");
        MediaController chosen = null;
        for (MediaController c : watched) {
            String p = c.getPackageName();
            if (p.equals(Tw.PKG_RADIO) || !source(p)[0].equals("Radio")) continue;
            if (plays(c)) return c;
            if (a != null && a.cn.getPackageName().equals(p)) chosen = c;
        }
        return chosen;
    }

    private Runnable stationCheck;
    private String stationWays = "–";   // for the diagnostic

    /** Three ways to ask for the next station, the one that worked last time first; if nothing has changed after 1.5 s, the next one. */
    private void station(MediaController c, int key, int tried) {
        ui.removeCallbacks(stationCheck);
        boolean next = key == KeyEvent.KEYCODE_MEDIA_NEXT;
        int way = (prefs.getInt("radio_way", 0) + tried) % 3;
        String before = tuned(c);
        if (way == 0) {
            c.dispatchMediaButtonEvent(new KeyEvent(KeyEvent.ACTION_DOWN, key));
            c.dispatchMediaButtonEvent(new KeyEvent(KeyEvent.ACTION_UP, key));
        } else if (way == 1) { if (next) c.getTransportControls().skipToNext(); else c.getTransportControls().skipToPrevious(); }
        else if (next) tw.next(); else tw.previous();
        stationCheck = () -> {
            boolean ok = !before.equals(tuned(c));
            stationWays = c.getPackageName() + ", moyen " + way + (ok ? " : marche" : " : sans effet");
            if (ok) prefs.edit().putInt("radio_way", way).apply();
            else if (tried < 2) station(c, key, tried + 1);
            showMedia();
        };
        ui.postDelayed(stationCheck, 1500);
    }

    private String tuned(MediaController c) {
        MediaMetadata m = c.getMetadata();
        return tw.band + " " + tw.freq + " " + (m == null ? "" : m.getString(MediaMetadata.METADATA_KEY_TITLE) + " " + m.getString(MediaMetadata.METADATA_KEY_ARTIST));
    }

    /** Chosen player has no session yet (closed): wake it with a play key, or open it. */
    private boolean startChosenPlayer() {
        String pkg = mediaPackage();
        if (pkg == null) return false;
        if (pkg.equals(Tw.PKG_MUSIC)) return tw.music("pp");
        Intent mb = new Intent(Intent.ACTION_MEDIA_BUTTON).setPackage(pkg);
        if (getPackageManager().queryBroadcastReceivers(mb, 0).isEmpty()) return open(Apps.slot(this, "media"));
        for (int a : new int[]{KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP})
            sendBroadcast(new Intent(mb).putExtra(Intent.EXTRA_KEY_EVENT, new KeyEvent(a, KeyEvent.KEYCODE_MEDIA_PLAY)));
        return true;
    }

    // ---------------------------------------------------------------- location, speed, weather

    private float heading = Float.NaN;
    private Location place;   // last position, written once a minute and when leaving the home screen
    private long savedAt;

    // The altitude Android gives is counted from a smooth model of the Earth, tens of metres from the sea; the sentences of the GPS itself say the one above the sea.
    private float seaHeight = Float.NaN;
    private long seaAt;
    private boolean geoidKnown;
    private final android.location.OnNmeaMessageListener nmea = (s, at) -> {
        float h = Drive.sea(s);
        if (!Float.isNaN(h)) { seaHeight = h; seaAt = SystemClock.elapsedRealtime(); }
    };

    private final LocationListener locListener = l -> {
        if (LocationManager.GPS_PROVIDER.equals(l.getProvider())) updateIndicators();
        // GPS course is only meaningful when moving: below ~5 km/h keep the last heading
        if (l.hasBearing() && l.hasSpeed() && l.getSpeed() > 1.4f) {
            heading = l.getBearing();
            Performance.heading(heading);
            showHeading(heading, homePage == 0);   // hidden behind the car page: no animation
        }
        if (l.hasAltitude() && LocationManager.GPS_PROVIDER.equals(l.getProvider())) {
            float sea = seaHeight;
            if (!Float.isNaN(sea) && SystemClock.elapsedRealtime() - seaAt < 1500 && Math.abs(l.getAltitude() - sea) < 120) {   // not further anywhere on Earth
                float now = (float) l.getAltitude() - sea;
                geoid = geoidKnown ? geoid + (now - geoid) * .05f : now;
                geoidKnown = true;
            }
            Performance.height((float) l.getAltitude() - geoid);
        }
        if (altText != null && l.hasAltitude()) { put(altText, Math.round(l.getAltitude() - geoid) + " m"); altText.setContentDescription("Altitude " + altText.getText()); }
        if (l.hasAltitude() && LocationManager.GPS_PROVIDER.equals(l.getProvider())) tw.drive.altitude(l.getAltitude(), SystemClock.elapsedRealtime());
        place = l;
        if (savedAt == 0 || SystemClock.elapsedRealtime() - savedAt > 60_000) { savePlace(); if (!prefs.contains("w_temp")) showCachedWeather(); }
        refreshWeather();
    };

    private void savePlace() {
        if (place == null) return;
        SharedPreferences.Editor e = prefs.edit().putFloat("w_lat", (float) place.getLatitude()).putFloat("w_lon", (float) place.getLongitude());
        if (!Float.isNaN(heading)) e.putFloat("heading", heading);
        if (geoidKnown) e.putFloat("geoid", geoid);
        e.apply();
        savedAt = SystemClock.elapsedRealtime();
        place = null;
    }

    private boolean located() { return checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED; }

    private void startLocation() {
        showCachedWeather();
        if (!located()) return;
        try {
            if (!geoidKnown && prefs.contains("geoid")) { geoid = prefs.getFloat("geoid", 0); geoidKnown = true; }
            loc.removeNmeaListener(nmea);
            loc.addNmeaListener(nmea, ui);
            // asked even while it is off: it then starts by itself when the driver switches it on
            if (loc.getAllProviders().contains(LocationManager.GPS_PROVIDER))
                loc.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000, 0, locListener);
            if (loc.getAllProviders().contains(LocationManager.NETWORK_PROVIDER))
                loc.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 60_000, 0, locListener);
            Location last = loc.getLastKnownLocation(LocationManager.GPS_PROVIDER);
            if (last == null) last = loc.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
            if (last != null) prefs.edit().putFloat("w_lat", (float) last.getLatitude()).putFloat("w_lon", (float) last.getLongitude()).apply();
            refreshWeather();
        } catch (SecurityException ignored) { }
    }

    private static final long WEATHER_EVERY = 10 * 60_000L;
    private String weatherState = "pas encore demandée";
    private static final java.util.concurrent.atomic.AtomicBoolean townAsked = new java.util.concurrent.atomic.AtomicBoolean();

    /** Called every minute, on each position and when the Internet comes back; without a fix, uses the last known place. */
    private void refreshWeather() {
        long now = SystemClock.elapsedRealtime();
        if (nextWeather > now || !prefs.contains("w_lat")) return;
        nextWeather = now + 60_000;   // a failure is tried again a minute later
        final double lat = prefs.getFloat("w_lat", 0), lon = prefs.getFloat("w_lon", 0);
        new Thread(() -> {
            try {
                URL u = new URL(String.format(Locale.US, "https://api.open-meteo.com/v1/forecast?latitude=%.3f&longitude=%.3f&current=temperature_2m,weather_code,is_day,wind_speed_10m,relative_humidity_2m&daily=temperature_2m_max,temperature_2m_min&forecast_days=1&timezone=auto", lat, lon));
                HttpURLConnection c = (HttpURLConnection) u.openConnection();
                c.setConnectTimeout(8000);
                c.setReadTimeout(8000);
                StringBuilder b = new StringBuilder();
                try (BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream()))) {
                    String line;
                    while ((line = r.readLine()) != null) b.append(line);
                }
                JSONObject all = new JSONObject(b.toString());
                JSONObject cur = all.getJSONObject("current");
                JSONObject day = all.optJSONObject("daily");
                prefs.edit().putFloat("w_temp", (float) cur.getDouble("temperature_2m"))
                        .putInt("w_code", cur.getInt("weather_code")).putBoolean("w_day", cur.optInt("is_day", 1) == 1).putLong("w_at", System.currentTimeMillis())
                        .putFloat("w_wind", (float) cur.optDouble("wind_speed_10m", Double.NaN))
                        .putFloat("w_hum", (float) cur.optDouble("relative_humidity_2m", Double.NaN))
                        .putFloat("w_min", day == null ? Float.NaN : (float) day.getJSONArray("temperature_2m_min").getDouble(0))
                        .putFloat("w_max", day == null ? Float.NaN : (float) day.getJSONArray("temperature_2m_max").getDouble(0)).apply();
                ui.post(() -> { nextWeather = SystemClock.elapsedRealtime() + WEATHER_EVERY; weatherState = "à jour"; showCachedWeather(); });
            } catch (Exception e) {
                ui.post(() -> weatherState = "échec : " + e);
                return;
            }
            // the town last: that search can hang for good on units without Google services. One at a time: they would pile up, one every ten minutes
            if (!townAsked.compareAndSet(false, true)) return;
            try {
                List<android.location.Address> ad = new android.location.Geocoder(this, Locale.FRANCE).getFromLocation(lat, lon, 1);
                if (ad == null || ad.isEmpty() || ad.get(0).getLocality() == null) return;
                prefs.edit().putString("w_city", ad.get(0).getLocality()).apply();
                ui.post(this::showCachedWeather);
            } catch (Exception ignored) {
            } finally { townAsked.set(false); }
        }).start();
    }

    /** Two hours without Internet: the weather is not the one outside any more, better none than a wrong one. */
    private boolean weatherFresh() { return prefs.contains("w_temp") && Math.abs(System.currentTimeMillis() - prefs.getLong("w_at", 0)) < 2 * 3600_000L; }

    private void showCachedWeather() {
        if (weatherTemp == null) return;
        if (!weatherFresh()) {
            String why = prefs.contains("w_lat") ? "En attente d'Internet" : located() ? "En attente de position" : "Autoriser la localisation";
            for (TextView v : new TextView[]{weatherTemp, p2Temp}) v.setText("--°");
            for (TextView v : new TextView[]{p2Hi, p2Lo, p2Wind, p2Hum}) v.setText("–");
            for (ImageView v : new ImageView[]{weatherIcon, p2Icon}) { v.setImageResource(R.drawable.ms_cloud_f); tint(v, FOG); }
            for (TextView v : new TextView[]{weatherDesc, p2Desc}) v.setText(why);
            weatherRange.setVisibility(View.INVISIBLE);
            p2City.setVisibility(View.GONE);
            updateClock();
            return;
        }
        int t = Math.round(prefs.getFloat("w_temp", 0));
        int code = prefs.getInt("w_code", 0);
        weatherTemp.setText(t + "°");
        int ic; int color; String d;
        boolean sun = prefs.getBoolean("w_day", true);   // up, or it is night
        if (code <= 1) { ic = sun ? R.drawable.ms_sunny_f : R.drawable.ms_dark_mode_f; color = SUN; d = sun ? "Ensoleillé" : "Ciel dégagé"; }
        else if (code == 2) { ic = sun ? R.drawable.ms_partly_cloudy_day_f : R.drawable.ms_cloud_f; color = sun ? SUN : FOG; d = "Partiellement nuageux"; }
        else if (code == 3) { ic = R.drawable.ms_cloud_f; color = FOG; d = "Couvert"; }
        else if (code <= 48) { ic = R.drawable.ms_foggy; color = FOG; d = "Brouillard"; }
        else if (code <= 67 || (code >= 80 && code <= 82)) { ic = R.drawable.ms_rainy_f; color = RAIN; d = "Pluie"; }
        else if (code <= 86) { ic = R.drawable.ms_weather_snowy_f; color = SNOW; d = "Neige"; }
        else { ic = R.drawable.ms_thunderstorm_f; color = SUN; d = "Orage"; }
        weatherIcon.setImageResource(ic);
        tint(weatherIcon, color);
        float lo = prefs.getFloat("w_min", Float.NaN), hi = prefs.getFloat("w_max", Float.NaN);
        weatherDesc.setText(d);
        weatherCity.setText("Météo");
        weatherRange.setVisibility(Float.isNaN(lo) || Float.isNaN(hi) ? View.INVISIBLE : View.VISIBLE);
        weatherHi.setText(Math.round(hi) + "°");
        weatherLo.setText(Math.round(lo) + "°");
        if (p2Temp != null) {
            p2Icon.setImageResource(ic);
            tint(p2Icon, color);
            p2Temp.setText(t + "°");
            p2Desc.setText(d);
            String city = prefs.getString("w_city", "");
            if (city.equals("Météo")) city = "";   // saved by 2.x when the town was unknown
            p2City.setText("\u200E" + city);   // left-to-right mark: an Arabic name would go to the right, against the car
            p2City.setVisibility(city.isEmpty() ? View.GONE : View.VISIBLE);
            p2Hi.setText(Float.isNaN(hi) ? "–" : Math.round(hi) + "°");
            p2Lo.setText(Float.isNaN(lo) ? "–" : Math.round(lo) + "°");
            float wind = prefs.getFloat("w_wind", Float.NaN), hum = prefs.getFloat("w_hum", Float.NaN);
            p2Wind.setText(Float.isNaN(wind) ? "–" : Math.round(wind) + " km/h");
            p2Hum.setText(Float.isNaN(hum) ? "–" : Math.round(hum) + " %");
        }
        updateClock();
    }

    /** Every player Android knows, and its state (3 = playing): tells why the tile shows this one. */
    private String players() {
        StringBuilder s = new StringBuilder("\nLecteurs :");
        java.util.Map<String, Integer> lines = new java.util.LinkedHashMap<>();   // the unit's Bluetooth app has several empty sessions: one line for all
        for (MediaController c : watched) {
            PlaybackState p = c.getPlaybackState();
            MediaMetadata m = c.getMetadata();
            String title = m == null ? null : m.getString(MediaMetadata.METADATA_KEY_TITLE);
            String line = c.getPackageName() + " (" + (p == null ? "–" : p.getState()) + ")" + (title == null ? "" : " " + title);
            if (isPhone(c.getPackageName()) && m != null) line += " " + m.keySet();
            Said t = said.get(c.getSessionToken());
            if (t != null && !t.title.isEmpty()) line += ", depuis " + (SystemClock.elapsedRealtime() - t.at) / 1000 + " s";
            lines.merge(line, 1, Integer::sum);
        }
        for (java.util.Map.Entry<String, Integer> e : lines.entrySet()) s.append("\n  ").append(e.getKey()).append(e.getValue() > 1 ? "  ×" + e.getValue() : "");
        s.append("\nÉmission : ").append(tw.programme.now(SystemClock.elapsedRealtime())).append("  dit par l'appli radio : ").append(radioSays());
        s.append('\n').append(StockRadio.report(this));
        s.append("\nBoutons radio : ").append(stationWays).append("  accès aux titres : ").append(listenerEnabled()).append("\nNotification ZLINK : ").append(MediaListener.zlink);
        try { s.append("  version ").append(getPackageManager().getPackageInfo("com.zjinnova.zlink", 0).versionName); } catch (Exception ignored) { }
        return s.append("\nAffiché : ").append(cur == null ? "–" : cur.pkg).toString();
    }

    /** Shown by the settings screen; kept in preferences because it lives in another activity. */
    private void saveReport() {
        prefs.edit().putString("report", tw.report() + players() + keyOff.report() + "\n\nMONITEUR\n" + tw.carReport() + "\nAltitude GPS - mer : " + (geoidKnown ? Math.round(geoid) + " m" : "inconnue") + "\n" + popups.report() + "\n" + Turn.report() + "\n" + Flow.report() + "\nImage du volume : " + shotAge + " ms, vieille " + shotOld + " fois sur " + shotUses + ", au pire " + shotWorst + (shotWhy.isEmpty() ? "" : " (" + shotWhy + ")") + ", prise en " + shotTook + " ms" + Breeze.report() + "\n\nNAVIGATION\n" + nav.report() + "\nFenêtres libres : " + freeformSupported() + "  pages au-dessus de la carte : " + (carSheet != null)
                + "\n\nJour / nuit : launcher " + (day ? "jour" : "nuit") + ", Android " + (androidNight() ? "nuit" : "jour") + ", GPS " + (prefs.getBoolean("gps_night", true) ? "suit" : "libre") + ", thèmes d'origine " + (Tw.themed(this) ? "actifs" : "non") + "\nMétéo : " + weatherState
                + "\n\nÉcran : Android " + android.os.Build.VERSION.RELEASE + " (niveau " + android.os.Build.VERSION.SDK_INT + ")  " + android.os.Build.DISPLAY).apply();
    }

    /** Without the opening animation: Android slid the map window across the screen during it, as a black box. */
    private void openSettings() {
        startActivity(new Intent(this, SettingsActivity.class), still());
    }

    // ---------------------------------------------------------------- tile menu & Android widgets

    private static String tileName(String slot) {
        for (String[] t : TILE_NAMES) if (t[0].equals(slot)) return t[1];
        return slot;
    }

    /** Tile title: centred, Montserrat SemiBold, no "+" (long press still changes the app). */
    private View tileHeader(TextView title, String slot) {
        styleTitle(title);
        title.setGravity(Gravity.CENTER_HORIZONTAL);
        return title;
    }

    private android.graphics.Typeface titleFace;
    private void styleTitle(TextView t) {
        if (titleFace == null) {
            try { titleFace = new android.graphics.Typeface.Builder(getAssets(), "Montserrat.ttf").setFontVariationSettings("'wght' 600").build(); }
            catch (Exception e) { titleFace = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL); }
        }
        t.setTypeface(titleFace);
        t.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, px(22));
        ink(t, INK);
        t.setLetterSpacing(0.03f);
    }

    // ---------------------------------------------------------------- app opened at each start

    private boolean startDue;      // not opened yet since the last start
    private long startAt;
    private String passing;        // that app, while it is behind our windows
    private String appBefore;
    private int startTries, startWaits;
    private boolean opening;       // it is being opened: not a choice of the driver
    private View foot;             // bottom bar
    private Sheet footSheet;       // the same, above that app

    static final int START_DELAY = 10;   // seconds

    /** The app starts, or the key is turned on: the driver's app (Color: it only gives the keys their colour back when it is opened) follows a little later. */
    private void startSoon() {
        startDue = true;
        int wait = prefs.getInt("start_delay", START_DELAY) * 1000;
        startAt = SystemClock.elapsedRealtime() + wait;
        ui.removeCallbacks(startApp);
        ui.postDelayed(startApp, wait);
    }

    /** Only from the home screen at rest: never over another app or the reversing camera. Otherwise it waits for the next time the home screen is back. */
    private final Runnable startApp = new Runnable() {
        @Override public void run() {
            ui.removeCallbacks(this);
            if (!startDue || paused || home != MainActivity.this || isDestroyed()) return;
            if (tw.reversing || touching || volumeOpen || pulling || menuOpen() || Ui.dialogOpen()) { ui.postDelayed(this, 2000); return; }
            Apps.AppInfo a = Apps.slot(MainActivity.this, "start");
            if (a == null || a.cn.getPackageName().equals(navPackage())) { startDue = false; return; }   // the map is opened anyway
            if (++startWaits < 12 && !mapPictured()) { ui.postDelayed(this, 700); return; }
            startWaits = 0;
            startDue = false;
            pass(a);
        }
    };

    /**
     * That app covers the map for 3 s: its last picture stands there instead of an empty tile. It has to be a fresh one, of the map back in its place
     * (after CarPlay the last one is as old as the drive). Nothing to wait for on the other pages.
     */
    private boolean mapPictured() {
        if (stillSheet == null || carSheet == null || homePage != 0 || covered() || !navWindowOn() || Apps.slot(this, "nav") == null) return true;
        if (!nav.shown || SystemClock.elapsedRealtime() - navLaunchAt < 2500) return false;   // still on its way
        if (still.ready() && still.age() < 1500) return true;
        shootSoon(0);
        return false;
    }

    /** A copy of the bottom bar over whatever lies on the real one. */
    private void coverFoot() {
        prepareFoot();
        if (footSheet == null || footOn) return;
        footOn = true;
        footCopy.invalidate();
        footSheet.show(true);
        footSheet.cover(camera);
    }

    private boolean footOn, footHeld;   // held: a finger is on the copy, which must not leave under it or the press is lost
    private View footCopy, footOf;

    /** Drawn beside the screen. */
    private void prepareFoot() {
        if (footSheet != null && footOf != foot) removeFoot();   // the bar of a screen built again since
        if (footSheet != null) { footCopy.invalidate(); return; }
        if (foot == null || foot.getWidth() == 0) return;
        View bar = footOf = foot;
        View copy = footCopy = new View(this) {
            @Override protected void onDraw(Canvas c) { bar.draw(c); if (footOn) postInvalidateOnAnimation(); }   // a few seconds: presses, colours and temperature show on it too
            @Override public boolean onTouchEvent(MotionEvent e) { int k = e.getActionMasked(); footHeld = k != MotionEvent.ACTION_UP && k != MotionEvent.ACTION_CANCEL; return bar.dispatchTouchEvent(e); }
        };
        int[] p = new int[2];
        bar.getLocationOnScreen(p);
        footSheet = new Sheet(this, copy, !Settings.canDrawOverlays(this));
        footSheet.place(new android.graphics.Rect(p[0], p[1], p[0] + bar.getWidth(), p[1] + bar.getHeight()));
        footSheet.standBy();
    }

    private boolean entered = true;    // Android has finished bringing this screen back
    @Override public void onEnterAnimationComplete() { super.onEnterAnimationComplete(); entered = true; }
    /** The app that leaves may still be seen where nothing of ours lies: slower on a busy unit. */
    private boolean coming() { return !entered && SystemClock.elapsedRealtime() - resumedAt < 2500; }

    private boolean away;          // our windows were taken off for another app
    private final Runnable settled = this::settled;
    private void settled() { if (coming() || footHeld && footOn) { ui.postDelayed(settled, 60); return; } if (!shrinking && passing == null && (still == null || still.veil == null)) bareFoot(); }

    private boolean shrinking;     // the map leaves the whole screen for its tile

    /** Android gives the map its place at once but draws it too large for a while, over the bar too: our windows hide that. */
    void mapShrinks() {
        if (carSheet == null) return;
        coverFoot();
        shrinking = true;
        ui.removeCallbacks(shrunk);
        ui.postDelayed(shrunk, 1500);   // filmed: up to 1.4 s
    }

    private final Runnable shrunk = this::shrunk;

    private void shrunk() {
        if (!shrinking) return;
        shrinking = false;
        if (still != null && still.veil != null) unveil(); else if (passing == null) bareFoot();
    }

    private void bareFoot() {
        shrinking = false;
        ui.removeCallbacks(shrunk);
        footOn = footHeld = false;
        if (footSheet != null) footSheet.standBy();
    }

    /** With the bar it copies. */
    private void removeFoot() {
        bareFoot();
        if (footSheet != null) footSheet.remove();
        footSheet = null;
        footCopy = footOf = null;
    }

    /** Opens the app full screen under our own windows, which stay, then comes back in front of it. */
    private void pass(Apps.AppInfo a) {
        appBefore = HomeService.lastApp;
        startTries = 0;
        reversed = false;
        if (carSheet != null) coverFoot();
        passing = a.cn.getPackageName();
        if (still != null) still.pinned = still.ready() && still.age() < 3000;
        veil(true);   // tiles page, even behind another one: the driver may go back to it meanwhile
        ui.postDelayed(() -> {   // our windows are drawn first
            if (passing == null) return;
            if (paused || tw.reversing) { passed(); startDue = true; return; }
            opening = true;
            try {
                startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(a.cn).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), Apps.still(this, Apps.WINDOWING_FULLSCREEN, null));
            } catch (Exception e) { passed(); return; }
            finally { opening = false; }
            ui.postDelayed(comeBack, 1500);
        }, 120);
    }

    private boolean reversed;      // meanwhile
    private final Runnable comeBack = new Runnable() {
        @Override public void run() {
            if (passing == null) return;
            if (tw.reversing) { reversed = true; ui.postDelayed(this, 1000); return; }   // the camera is in front
            String now = HomeService.running ? HomeService.lastApp : passing;
            if (!passing.equals(now) && !(reversed && ("com.tw.service".equals(now) || "com.tw.reverse".equals(now)))) {   // the window of the camera says its name too: that app stayed in front once out of reverse
                boolean other = now != null && !now.equals(appBefore);
                if (!other && ++startTries < 5) { ui.postDelayed(this, 600); return; }   // slow to open
                if (other) { passed(); return; }   // a call, CarPlay…: it stays in front
            }
            navHeldUntil = 0;
            comeToFront();
            ui.postDelayed(passedSoon, 1000);   // Android slides the home screen in: once it is still
        }
    };

    private final Runnable passedSoon = this::passedSoon;
    private void passedSoon() { if (footHeld && footOn) ui.postDelayed(passedSoon, 60); else passed(); }

    private void passed() {
        ui.removeCallbacks(comeBack);
        ui.removeCallbacks(passedSoon);
        if (passing == null) return;
        passing = null;
        ui.removeCallbacks(unveil);
        ui.postDelayed(unveil, still != null && still.pinned ? 700 : 100);   // the picture may wait for the real map to come to rest (filmed: still sliding at 0.1 s)
        bareFoot();
        if (paused) { monitor.run(false); runPerf(false); }
        // something else is in front (settings, a call…): our windows leave it. Not when only the map paused us.
        if (away()) { hideSheets(); popups.moved(); }
    }

    // ---------------------------------------------------------------- navigation window (PIP)
    private boolean navWindowOn() { return prefs.getBoolean("nav_window", true) && !prefs.getBoolean("nav_window_failed", false); }

    private final Runnable showNavRunnable = () -> showNav(false);

    /** Screen rectangle of the part of the map tile the nav app goes over, or null when it cannot be shown now. */
    private android.graphics.Rect navRect() {
        if (navArea == null || !navArea.isAttachedToWindow() || navArea.getWidth() == 0
                || carSheet == null && (homePage != 0 || covered() || drawer != null && drawer.getVisibility() == View.VISIBLE)) return null;
        int[] p = new int[2];
        navArea.getLocationOnScreen(p);
        return new android.graphics.Rect(p[0], p[1], p[0] + navArea.getWidth(), p[1] + navArea.getHeight());
    }

    /** Called by NavWindow to start the nav app without counting it as "another app opened". */
    void startNav(Intent i, Bundle o) {
        launchingNav = true;
        try { startActivity(i, o); }
        catch (Exception e) { nav.shown = false; toast(this, "Impossible d'ouvrir le GPS"); }
        finally { launchingNav = false; }
    }

    private long navHeldUntil;

    /** An app is opening: nothing may put the map back over it. Ends when this screen is really covered, or after 4 s if nothing opened. */
    void holdNav() {
        nav.left();
        veil(false);
        navHeldUntil = SystemClock.elapsedRealtime() + 4000;
        ui.removeCallbacks(notShrunk);
        ui.removeCallbacks(replaceNav);
        ui.removeCallbacks(showNavRunnable);
        ui.postDelayed(showNavRunnable, 4100);
    }

    private boolean navHeld() { return SystemClock.elapsedRealtime() < navHeldUntil; }

    void openNavPlain() { Apps.launch(this, Apps.slot(this, "nav")); }

    /** Puts the chosen nav app, live, over the tile. The same task is reused: the route keeps running. */
    private void showNav(boolean userAsked) {
        Apps.AppInfo a = Apps.slot(this, "nav");
        if (!userAsked && (navHeld() || touching)) {   // the map takes the focus: Android would forget the press under way
            ui.removeCallbacks(showNavRunnable);
            ui.postDelayed(showNavRunnable, Math.max(100, navHeldUntil - SystemClock.elapsedRealtime() + 100));
            return;
        }
        if (Ui.dialogOpen() && !Settings.canDrawOverlays(this)) return;   // it would cover the dialog; closing that one brings us back here
        if (a == null || !navWindowOn() || nav.shown && !userAsked || !userAsked && (navPaused || paused)) return;
        if (!freeformSupported()) { if (userAsked) explainFreeform(); return; }   // never reopen it full screen by itself
        android.graphics.Rect r = navRect();
        if (r == null) return;
        if (userAsked) navPaused = false;
        navPlaced.set(r);
        navLaunchAt = SystemClock.elapsedRealtime();
        nav.show(a.cn.getPackageName(), new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(a.cn)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), r, false);
    }

    /** Home screen over the nav window (other page, menu): the app keeps guiding behind. */
    void hideNav() {
        ui.removeCallbacks(showNavRunnable);
        navLaunchAt = 0;
        nav.hide();
    }

    void comeToFront() {
        try { getSystemService(android.app.ActivityManager.class).moveTaskToFront(getTaskId(), 0, android.app.ActivityOptions.makeCustomAnimation(this, 0, 0).toBundle()); } catch (Exception ignored) { }
        launchingNav = true;
        try {
            startActivity(new Intent(this, MainActivity.class).putExtra("hide_nav", true)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT | Intent.FLAG_ACTIVITY_NO_ANIMATION));
        } catch (Exception ignored) {
        } finally { launchingNav = false; }
    }

    /** Freeform windows: built into the firmware, or "Enable freeform windows" in the developer options. */
    private boolean freeformSupported() {
        return getPackageManager().hasSystemFeature(PackageManager.FEATURE_FREEFORM_WINDOW_MANAGEMENT)
                || Settings.Global.getInt(getContentResolver(), "enable_freeform_support", 0) != 0;
    }

    /** The nav app covered the whole screen instead of the tile. */
    private void navFailed() {
        prefs.edit().remove("nav_fails").apply();
        navPaused = true;
        if (!freeformSupported()) { prefs.edit().putBoolean("nav_window_failed", true).apply(); rebuild(); explainFreeform(); return; }
        Apps.AppInfo a = Apps.slot(this, "nav");
        String n = a == null ? "Le GPS" : a.label;
        // Android reuses an app already open full screen without the tile's size: it has to start from the tile once.
        new Ui.Dlg(this, "Navigation dans la tuile")
                .message(n + " était déjà ouvert en plein écran, Android l'a gardé en grand.\n\n"
                        + "Fermez-le une fois depuis les applis récentes (glisser vers le haut), puis touchez la tuile : "
                        + "il s'ouvrira dans la tuile et y reviendra ensuite à chaque retour à l'accueil.")
                .key("Désactiver la fenêtre", () -> { prefs.edit().putBoolean("nav_window", false).apply(); rebuild(); })
                .mainKey("OK", null)
                .show();
    }

    private void explainFreeform() {
        new Ui.Dlg(this, "Navigation dans la tuile")
                .message("L'écran a ouvert le GPS en plein écran au lieu de la tuile.\n\n"
                        + "Pour l'activer : Réglages Android → Options pour les développeurs → « Forcer l'activation des fenêtres de forme libre » "
                        + "(et « Forcer le redimensionnement des activités »), puis redémarrer l'écran.\n\n"
                        + "Ensuite, réactivez « Navigation dans la tuile » (appui long sur la tuile).")
                .key("Options développeurs", () -> safeStart(new Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)))
                .mainKey("OK", null)
                .show();
    }

    /** Asked once: the two Android permissions the music tile and the Back key need. */
    private void askPermissionsOnce() {
        if (prefs.getBoolean("perm_asked_2", false)) return;
        boolean notif = listenerEnabled(), acc = HomeService.running;
        if (notif && acc) return;
        prefs.edit().putBoolean("perm_asked_2", true).apply();
        StringBuilder m = new StringBuilder();
        if (!notif) m.append("• « VW Launcher – titre en cours » (accès aux notifications) : titre, pochette et boutons de la tuile Musique.\n\n");
        if (!acc) m.append("• « VW Launcher » (accessibilité) : tuile GPS, ouverture au démarrage, bouton Retour et touches du volant. Laissez « Raccourci » désactivé.");
        new Ui.Dlg(this, "Autorisations à activer").message(m.toString().trim())
                .key("Plus tard", null)
                .mainKey(notif ? "Accessibilité" : "Notifications", () -> safeStart(new Intent(notif
                        ? Settings.ACTION_ACCESSIBILITY_SETTINGS : "android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"))).show();
    }

    private static final Object[][] SOURCES = {{"Écouter la radio", "radio", R.drawable.ms_radio_f}, {"Écouter la musique", "media", R.drawable.ms_music_note_f},
            {"Écouter en Bluetooth", "bt", R.drawable.ms_bluetooth}, {"Écouter CarPlay", "carplay", R.drawable.ms_smart_display_f}};

    /** Long press on a tile: change the app it opens, or show an Android widget instead. */
    private void tileMenu(String slot) {
        Apps.AppInfo a = Apps.slot(this, slot);
        boolean hasWidget = prefs.getInt("widget_" + slot, -1) != -1;
        Ui.Dlg d = new Ui.Dlg(this, "Tuile " + tileName(slot));
        d.card(R.drawable.ms_apps_f, "Changer l'appli", a == null ? "Aucune" : a.label, () -> chooseFor(slot));
        d.card(R.drawable.ms_widgets_f, "Widget Android", "À la place de la tuile", () -> pickWidget(slot));
        if (hasWidget) d.card(R.drawable.ms_restart_alt, "Tuile d'origine", "Enlever le widget", () -> { removeWidget(slot); rebuild(); });
        if (slot.equals("media")) {
            for (Object[] src : SOURCES) {
                Apps.AppInfo s = Apps.slot(this, (String) src[1]);
                if (s != null) d.card((Integer) src[2], (String) src[0], null, () -> open(s));
            }
            if (tw.source == Tw.RADIO) d.card(R.drawable.ms_radio, "Changer de bande", "FM / AM", tw::changeBand);
        }
        if (slot.equals("nav")) {
            boolean on = navWindowOn();
            d.card(R.drawable.ms_navigation_f, on ? "GPS en plein écran" : "GPS dans la tuile", on ? "Il quitte la tuile" : "En direct sur l'accueil", () -> {
                prefs.edit().putBoolean("nav_window", !on).remove("nav_window_failed").apply();
                toast(this, on ? "Le GPS s'ouvrira en plein écran" : "Le GPS s'affichera en direct dans la tuile");
                rebuild();
            });
            if (!on) {   // their buttons are on the drawn map only
                d.card(R.drawable.ms_home_f, "Domicile", "Modifier l'adresse", () -> editAddress("home", "Domicile"));
                d.card(R.drawable.ms_work_f, "Travail", "Modifier l'adresse", () -> editAddress("work", "Travail"));
            }
        }
        d.show();
    }

    private View widgetOr(String slot, View builtIn) {
        int id = prefs.getInt("widget_" + slot, -1);
        AppWidgetProviderInfo info = id == -1 ? null : awm.getAppWidgetInfo(id);
        if (info == null) return builtIn;
        LongPressFrame f = new LongPressFrame(this, () -> tileMenu(slot));
        tile(f);
        f.setPadding(px(4), px(4), px(4), px(4));
        AppWidgetHostView hv = host.createView(getApplicationContext(), id, info);
        hv.setPadding(0, 0, 0, 0);   // Android adds its own widget margin: the tile frame already gives one
        f.addView(hv, new FrameLayout.LayoutParams(-1, -1));
        hv.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            if (r - l == or - ol && b - t == ob - ot) return;
            float d = getResources().getDisplayMetrics().density;
            int w = (int) ((r - l) / d), h = (int) ((b - t) / d);
            if (android.os.Build.VERSION.SDK_INT >= 31)
                hv.updateAppWidgetSize(new Bundle(), java.util.Collections.singletonList(new android.util.SizeF(w, h)));
            else hv.updateAppWidgetSize(new Bundle(), w, h, w, h);
        });
        return f;
    }

    private void pickWidget(String slot) {
        final List<AppWidgetProviderInfo> list = new java.util.ArrayList<>(awm.getInstalledProviders());
        if (list.isEmpty()) { toast(this, "Aucun widget disponible sur cet écran"); return; }
        PackageManager pm = getPackageManager();
        java.util.Collections.sort(list, (x, y) -> String.valueOf(x.loadLabel(pm)).compareToIgnoreCase(String.valueOf(y.loadLabel(pm))));
        Ui.Dlg d = new Ui.Dlg(this, "Widget pour la tuile " + tileName(slot));
        for (AppWidgetProviderInfo info : list) {
            String app = info.provider.getPackageName();
            ImageView i = new ImageView(this);
            try {
                android.content.pm.ApplicationInfo ai = pm.getApplicationInfo(app, 0);
                app = String.valueOf(pm.getApplicationLabel(ai));
                i.setImageDrawable(pm.getApplicationIcon(ai));
            } catch (Exception ignored) { }
            d.card(i, info.loadLabel(pm), app, () -> addWidget(slot, info));
        }
        d.show();
    }

    /** Without the opening animation, for the same reason as openSettings(). */
    private Bundle still() { return android.app.ActivityOptions.makeCustomAnimation(this, 0, 0).toBundle(); }

    private void addWidget(String slot, AppWidgetProviderInfo info) {
        widgetSlot = slot;
        widgetId = host.allocateAppWidgetId();
        if (awm.bindAppWidgetIdIfAllowed(widgetId, info.provider)) { configureOrSave(info); return; }
        Intent i = new Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider);
        try { startActivityForResult(i, REQ_BIND, still()); }
        catch (Exception e) { host.deleteAppWidgetId(widgetId); toast(this, "Cet écran refuse l'ajout de widgets"); }
    }

    private void configureOrSave(AppWidgetProviderInfo info) {
        if (info != null && info.configure != null) {
            try { host.startAppWidgetConfigureActivityForResult(this, widgetId, 0, REQ_CONF, still()); return; }
            catch (Exception ignored) { } // no configuration screen reachable: use the widget as it is
        }
        saveWidget();
    }

    private void saveWidget() {
        removeWidget(widgetSlot);
        prefs.edit().putInt("widget_" + widgetSlot, widgetId).apply();
        rebuild();
    }

    private void removeWidget(String slot) {
        int old = prefs.getInt("widget_" + slot, -1);
        if (old != -1) { host.deleteAppWidgetId(old); prefs.edit().remove("widget_" + slot).apply(); }
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req != REQ_BIND && req != REQ_CONF || widgetSlot == null) return;   // null: Android closed the launcher during the choice
        if (res != RESULT_OK) { host.deleteAppWidgetId(widgetId); return; }
        if (req == REQ_BIND) configureOrSave(awm.getAppWidgetInfo(widgetId)); else saveWidget();
    }

    /** Frame that reports a long press even when its child (an Android widget) handles touches itself. */
    private class LongPressFrame extends FrameLayout {
        private final Runnable action;
        private final int slop = ViewConfiguration.get(MainActivity.this).getScaledTouchSlop();
        private float x, y;
        private boolean fired;
        private final Runnable fire = new Runnable() {
            @Override public void run() { fired = true; performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS); action.run(); }
        };
        LongPressFrame(Context c, Runnable a) { super(c); action = a; }
        @Override public boolean onInterceptTouchEvent(MotionEvent e) {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    x = e.getX(); y = e.getY(); fired = false;
                    postDelayed(fire, ViewConfiguration.getLongPressTimeout());
                    break;
                case MotionEvent.ACTION_MOVE:
                    if (Math.abs(e.getX() - x) > slop || Math.abs(e.getY() - y) > slop) removeCallbacks(fire);
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    removeCallbacks(fire);
                    break;
            }
            return fired; // once fired, the widget gets a cancel instead of a click
        }
        // Touches the widget ignores land here: keep tracking them so a quick tap never ends as a long press.
        @Override public boolean onTouchEvent(MotionEvent e) {
            int act = e.getActionMasked();
            if (act == MotionEvent.ACTION_UP || act == MotionEvent.ACTION_CANCEL) removeCallbacks(fire);
            else if (act == MotionEvent.ACTION_MOVE && (Math.abs(e.getX() - x) > slop || Math.abs(e.getY() - y) > slop)) removeCallbacks(fire);
            return true;
        }
    }

    private void safeStart(Intent i) {
        try { startActivity(i); } catch (Exception e) { toast(this, "Action indisponible sur cet appareil"); }
    }

    /** Decorative light map like the MIB4 home tile. */
    static class MapPreview extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        MapPreview(Context c) { super(c); live(this, o -> ((View) o).invalidate()); }
        @Override protected void onDraw(Canvas c) {
            float sx = getWidth() / 760f, sy = getHeight() / 560f;
            c.scale(sx, sy);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setColor(blend(0xFF2C4A58, WHITE));
            p.setStrokeWidth(6);
            float[][] roads = {{0, 260, 760, 300}, {0, 470, 760, 420}, {300, 0, 330, 560}, {560, 0, 540, 560}};
            for (float[] r : roads) c.drawLine(r[0], r[1], r[2], r[3], p);
            Path curve = new Path();
            curve.moveTo(40, 560);
            curve.cubicTo(110, 420, 180, 300, 260, 160);
            curve.cubicTo(300, 90, 330, 40, 360, 0);
            p.setColor(col(ACCENT));
            p.setStrokeWidth(12);
            c.drawPath(curve, p);
            p.setColor(blend(0xFF2C4A58, 0xFFD0D0D4));
            p.setStrokeWidth(2);
            c.drawRoundRect(380, 330, 610, 470, 6, 6, p);
            Path arrow = new Path();
            arrow.moveTo(448, 300); arrow.lineTo(434, 336); arrow.lineTo(448, 327); arrow.lineTo(462, 336); arrow.close();
            p.setStyle(Paint.Style.FILL);
            p.setColor(col(INK));
            c.drawPath(arrow, p);
        }
    }
}
