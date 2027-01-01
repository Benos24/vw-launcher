package ma.passat.mib;

import android.accessibilityservice.AccessibilityService;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

/**
 * Back in a radio or music app goes Home instead, so the app (and its sound) keeps running, like Dudu.
 * Also lets a steering-wheel key open a chosen app instead of its usual action.
 */
public class HomeService extends AccessibilityService {
    /** Set by the settings screen: the next key pressed is reported here instead of acting. */
    static volatile java.util.function.IntConsumer learn;
    static volatile boolean running;
    /** Package of the last app window opened (the music tile follows the media app just opened). */
    static volatile String lastApp;
    private static HomeService me;
    /** The home screen redraws itself when the service comes or goes (its top bar lives in one of our windows). */
    static Runnable changed;

    /** Opens the unit's own panel (brightness, Internet, notifications). */
    static boolean openPanel() {
        HomeService s = me;
        return s != null && (s.performGlobalAction(GLOBAL_ACTION_QUICK_SETTINGS) || s.performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS));
    }

    /** Is that panel down? A window of the system that covers more than half of the screen. */
    static boolean panelOpen() {
        HomeService s = me;
        if (s == null) return false;
        int h = s.getResources().getDisplayMetrics().heightPixels;
        android.graphics.Rect r = new android.graphics.Rect();
        try {
            for (android.view.accessibility.AccessibilityWindowInfo w : s.getWindows()) {
                if (w.getType() != android.view.accessibility.AccessibilityWindowInfo.TYPE_SYSTEM) continue;
                w.getBoundsInScreen(r);
                if (r.height() <= h / 2) continue;
                AccessibilityNodeInfo root = w.getRoot();   // our own pages are such windows too
                if (root != null && !s.getPackageName().contentEquals(String.valueOf(root.getPackageName()))) return true;
            }
        } catch (Exception ignored) { }
        return false;
    }

    static String over = "";   // the last one found, for the diagnostic

    /** Something else (radar, warning, volume panel) lies over this part of the screen. but: place of a window of ours that is transparent just now, or null. */
    static boolean systemOver(android.graphics.Rect part, android.graphics.Rect map, android.graphics.Rect but) {
        HomeService s = me;
        if (s == null) return false;
        android.graphics.Rect r = new android.graphics.Rect();
        try {
            for (android.view.accessibility.AccessibilityWindowInfo w : s.getWindows()) {
                if ("VW Launcher".contentEquals(String.valueOf(w.getTitle()))) continue;
                w.getBoundsInScreen(r);
                if (r.equals(but)) continue;
                // the map and its own little windows stay in their tile
                if (w.getType() != android.view.accessibility.AccessibilityWindowInfo.TYPE_SYSTEM && r.right <= map.right && r.left >= map.left && r.top >= map.top) continue;
                if (!android.graphics.Rect.intersects(r, part)) continue;
                over = (w.getTitle() == null ? "type " + w.getType() : w.getTitle()) + " " + r.toShortString();
                return true;
            }
        } catch (Exception ignored) { }
        return false;
    }

    /** Where a window of the unit's own (volume, radar, doors, air) lies over this part of the screen, null when there is none. Not its bar, nor a window as large as the screen. */
    static android.graphics.Rect unitOver(android.graphics.Rect part) {
        HomeService s = me;
        if (s == null) return null;
        int h = s.getResources().getDisplayMetrics().heightPixels;
        android.graphics.Rect r = new android.graphics.Rect();
        try {
            for (android.view.accessibility.AccessibilityWindowInfo w : s.getWindows()) {
                if (w.getType() != android.view.accessibility.AccessibilityWindowInfo.TYPE_SYSTEM || "VW Launcher".contentEquals(String.valueOf(w.getTitle()))) continue;
                w.getBoundsInScreen(r);
                if (r.height() > h / 9 && r.height() < h * 9 / 10 && android.graphics.Rect.intersects(r, part) && !Sheet.mine(r)) return r;
            }
        } catch (Exception ignored) { }
        return null;
    }

    /** The unit's bar at the top. Apps like CarPlay hide it, and the unit's volume then opens at the very top. */
    static boolean barShown() {
        HomeService s = me;
        if (s == null) return true;
        android.util.DisplayMetrics m = s.getResources().getDisplayMetrics();
        android.graphics.Rect r = new android.graphics.Rect();
        try {
            for (android.view.accessibility.AccessibilityWindowInfo w : s.getWindows()) {
                if (w.getType() != android.view.accessibility.AccessibilityWindowInfo.TYPE_SYSTEM || "VW Launcher".contentEquals(String.valueOf(w.getTitle()))) continue;
                w.getBoundsInScreen(r);
                if (r.top <= 0 && r.height() > 0 && r.height() <= m.heightPixels / 9 && r.width() >= m.widthPixels) return true;
            }
        } catch (Exception ignored) { }
        return false;
    }

    /** Picture of the screen, kept in memory only. Null when Android refuses. */
    static void picture(java.util.function.Consumer<android.graphics.Bitmap> to) {
        HomeService s = me;
        if (s == null || android.os.Build.VERSION.SDK_INT < 30) { to.accept(null); return; }
        Turn.pictureTaken();
        try {
            s.takeScreenshot(android.view.Display.DEFAULT_DISPLAY, s.getMainExecutor(), new TakeScreenshotCallback() {
                @Override public void onSuccess(ScreenshotResult r) {
                    Turn.pictureCame();
                    try (android.hardware.HardwareBuffer b = r.getHardwareBuffer()) { to.accept(android.graphics.Bitmap.wrapHardwareBuffer(b, r.getColorSpace())); }
                }
                @Override public void onFailure(int error) { to.accept(null); }
            });
        } catch (Exception e) { to.accept(null); }   // service switched on before this version: not allowed yet
    }

    static android.content.Context here() { return me; }
    static android.view.WindowManager windows() { return me.getSystemService(android.view.WindowManager.class); }
    private int swallowUp = -1;

    /** Is a window of this app on screen right now? null when the service is off. */
    static Boolean sees(String pkg) {
        HomeService s = me;
        if (s == null || pkg == null) return null;
        for (android.view.accessibility.AccessibilityWindowInfo w : s.getWindows()) {
            AccessibilityNodeInfo r = w.getRoot();
            if (r != null && pkg.contentEquals(String.valueOf(r.getPackageName()))) return true;
        }
        return false;
    }

    private static final String AUDIO_APPS = ".*(radio|music|media|player|btmusic|bluetooth|\\.bt$|\\.bt\\.|a2dp|spotify|deezer|anghami|tidal|podcast|youtube\\.music).*";

    static boolean keepsPlaying(String pkg, String mediaPkg) {
        return pkg != null && (pkg.equals(mediaPkg) || pkg.toLowerCase(java.util.Locale.ROOT).matches(AUDIO_APPS));
    }

    /** The stock launcher's home screen (its theme shop and its settings are other screens: left alone). */
    static boolean stockHome(String pkg, String cls) { return "com.dofun.variety".equals(pkg) && cls != null && cls.endsWith(".Launcher"); }

    /** The unit starts its own launcher by itself, at power-on and after sleep, over the one chosen by the driver. */
    private void replaceStock() {
        if (!Apps.prefs(this).getBoolean("boot_start", true)) return;
        android.content.pm.ResolveInfo r = getPackageManager().resolveActivity(new android.content.Intent(android.content.Intent.ACTION_MAIN)
                .addCategory(android.content.Intent.CATEGORY_HOME), android.content.pm.PackageManager.MATCH_DEFAULT_ONLY);
        if (r == null || !getPackageName().equals(r.activityInfo.packageName)) return;   // went back to the stock launcher on purpose
        startActivity(new android.content.Intent(this, MainActivity.class).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK));
    }

    private String lastClass;
    /** After sleep the stock screen may already be there without any new event: look a few times. */
    private final android.content.BroadcastReceiver screenOn = new android.content.BroadcastReceiver() {
        @Override public void onReceive(android.content.Context c, android.content.Intent i) { watchStock(); }
    };

    private void watchStock() {
        StockRadio.chosen = false;
        for (int ms : new int[]{500, 2000, 5000}) new android.os.Handler(getMainLooper()).postDelayed(() -> {
            if (me != this) return;
            AccessibilityNodeInfo r = getRootInActiveWindow();
            if (r != null && stockHome(String.valueOf(r.getPackageName()), lastClass)) replaceStock();
        }, ms);
    }

    /** Key turned on: some units never switched their screen off. */
    static void wake() { HomeService s = me; if (s != null) s.watchStock(); }

    /** Is an app shrunk into a floating picture? True too when we cannot know. */
    static boolean floating() {
        HomeService s = me;
        if (s == null) return true;
        for (android.view.accessibility.AccessibilityWindowInfo w : s.getWindows()) if (w.isInPictureInPictureMode()) return true;
        return false;
    }

    /** Presses the "enlarge" button Android draws on the title strip of a free window. False when there is none. */
    static boolean maximize(String pkg) {
        HomeService s = me;
        if (s == null) return false;
        for (android.view.accessibility.AccessibilityWindowInfo w : s.getWindows()) {
            AccessibilityNodeInfo r = w.getRoot();
            if (r == null || !pkg.contentEquals(String.valueOf(r.getPackageName()))) continue;
            for (AccessibilityNodeInfo b : r.findAccessibilityNodeInfosByViewId("android:id/maximize_window"))
                if (b.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true;
        }
        return false;
    }

    /** Presses a line of another app's page, once, as soon as it is there (6 s at most). Without it the driver presses it. */
    static void press(String pkg, String line) {
        HomeService s = me;
        if (s == null) return;
        android.os.Handler h = new android.os.Handler(s.getMainLooper());
        h.postDelayed(new Runnable() {
            int left = 15;
            @Override public void run() {
                if (me != s || left-- == 0) return;
                AccessibilityNodeInfo r = s.getRootInActiveWindow();
                if (r != null && pkg.contentEquals(String.valueOf(r.getPackageName())))
                    for (AccessibilityNodeInfo n : r.findAccessibilityNodeInfosByText(line)) {
                        if (!line.contentEquals(String.valueOf(n.getText()))) continue;
                        while (n != null && !n.isClickable()) n = n.getParent();
                        if (n != null && n.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return;
                    }
                h.postDelayed(this, 400);
            }
        }, 400);
    }

    /** Closes a window of the unit that lies under ours, with its own button (id) or by its whole surface. Nothing when it is not there. */
    static void click(String pkg, String id) {
        HomeService s = me;
        if (s == null) return;
        new Thread(() -> {   // asking every window what it holds takes a while: ours would fade in jerks
            try {
                for (android.view.accessibility.AccessibilityWindowInfo w : s.getWindows()) {
                    AccessibilityNodeInfo r = w.getRoot();
                    if (r == null || !pkg.contentEquals(String.valueOf(r.getPackageName()))) continue;
                    if (id != null) for (AccessibilityNodeInfo n : r.findAccessibilityNodeInfosByViewId(id)) n.performAction(AccessibilityNodeInfo.ACTION_CLICK);
                    else if (w.getType() == android.view.accessibility.AccessibilityWindowInfo.TYPE_SYSTEM && r.isClickable()) r.performAction(AccessibilityNodeInfo.ACTION_CLICK);
                }
            } catch (Exception ignored) { }
        }).start();
    }

    /** Is this app the one in front? */
    static boolean front(String pkg) {
        HomeService s = me;
        AccessibilityNodeInfo r = s == null ? null : s.getRootInActiveWindow();
        return r != null && pkg.contentEquals(String.valueOf(r.getPackageName()));
    }

    static String swcSlot(int keyCode) { return "swc_" + keyCode; }

    @Override protected boolean onKeyEvent(KeyEvent e) {
        int code = e.getKeyCode();
        if (e.getAction() == KeyEvent.ACTION_UP && code == swallowUp) { swallowUp = -1; return true; }
        java.util.function.IntConsumer l = learn;
        if (l != null && e.getAction() == KeyEvent.ACTION_DOWN) {
            learn = null;
            swallowUp = code;
            new android.os.Handler(getMainLooper()).post(() -> l.accept(code));
            return true;
        }
        if (Apps.prefs(this).contains("slot_" + swcSlot(code))) {
            Apps.AppInfo a = Apps.slot(this, swcSlot(code));
            if (a == null) return false; // mapped app was uninstalled: give the key back its normal action
            if (e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0) MainActivity.openFromKey(this, a);
            return true;
        }
        if (code != KeyEvent.KEYCODE_BACK) return false;
        if (MainActivity.backTaken(e.getAction() == KeyEvent.ACTION_UP)) return true;   // else Back would go to the map under the menu
        AccessibilityNodeInfo root = getRootInActiveWindow();
        String pkg = root == null || root.getPackageName() == null ? lastApp : root.getPackageName().toString();
        Apps.AppInfo media = Apps.slot(this, "media");
        if (!keepsPlaying(pkg, media == null ? null : media.cn.getPackageName())) return false;
        if (e.getAction() == KeyEvent.ACTION_UP) performGlobalAction(GLOBAL_ACTION_HOME);
        return true; // swallow both down and up so the app never sees Back
    }

    @Override protected void onServiceConnected() {
        running = true;
        me = this;
        if (changed != null) changed.run();
        registerReceiver(screenOn, new android.content.IntentFilter(android.content.Intent.ACTION_SCREEN_ON));
        for (int ms : new int[]{1500, 4000}) new android.os.Handler(getMainLooper()).postDelayed(() -> StockRadio.again(this), ms);   // it may have come before us
        // Right after power-on: Android lets this service bring the launcher forward, unlike the boot receiver alone.
        if (android.os.SystemClock.elapsedRealtime() < 180_000 && !MainActivity.inFront() && Apps.prefs(this).getBoolean("boot_start", true))
            startActivity(new android.content.Intent(this, MainActivity.class).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK));
    }
    @Override public boolean onUnbind(android.content.Intent i) { try { unregisterReceiver(screenOn); } catch (Exception ignored) { } running = false; me = null; if (changed != null) changed.run(); learn = null; return super.onUnbind(i); }
    @Override public void onAccessibilityEvent(AccessibilityEvent e) {
        CharSequence p = e.getPackageName();
        if (p != null && e.getEventType() == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            if (p.toString().equals(Tw.PKG_RADIO)) StockRadio.seen(this);
            if (p.toString().equals("com.dofun.variety")) lastClass = String.valueOf(e.getClassName());
            if (stockHome(p.toString(), String.valueOf(e.getClassName()))) replaceStock();
        }
        // only real app screens: not our own launcher, not the system bars or the keyboard
        if (p != null && e.getEventType() == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED && !p.toString().equals(getPackageName())
                && !p.toString().startsWith("com.android.systemui") && !p.toString().contains("inputmethod")) {
            lastApp = p.toString();
            MainActivity.came(lastApp, String.valueOf(e.getClassName()));
        }
    }
    @Override public void onInterrupt() { }
}
