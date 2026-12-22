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
        @Override public void onReceive(android.content.Context c, android.content.Intent i) {
            for (int ms : new int[]{500, 2000, 5000}) new android.os.Handler(getMainLooper()).postDelayed(() -> {
                AccessibilityNodeInfo r = getRootInActiveWindow();
                if (r != null && stockHome(String.valueOf(r.getPackageName()), lastClass)) replaceStock();
            }, ms);
        }
    };

    /** Picture of one part of the screen, or nothing (service off, Android 10 or older, asked too often). Given back on the main thread. */
    static void photo(android.graphics.Rect area, java.util.function.Consumer<android.graphics.Bitmap> done) {
        HomeService s = me;
        if (s == null || android.os.Build.VERSION.SDK_INT < 30) { photoState = "service désactivé"; return; }
        photoState = "demandée";
        try {
            s.takeScreenshot(android.view.Display.DEFAULT_DISPLAY, SHOTS, new TakeScreenshotCallback() {
                @Override public void onSuccess(ScreenshotResult r) {
                    try (android.hardware.HardwareBuffer b = r.getHardwareBuffer()) {
                        android.graphics.Bitmap all = android.graphics.Bitmap.wrapHardwareBuffer(b, r.getColorSpace());
                        android.graphics.Rect in = new android.graphics.Rect(0, 0, all.getWidth(), all.getHeight());
                        if (!in.contains(area)) return;
                        android.graphics.Bitmap soft = all.copy(android.graphics.Bitmap.Config.ARGB_8888, false);
                        android.graphics.Bitmap part = android.graphics.Bitmap.createBitmap(soft, area.left, area.top, area.width(), area.height());
                        new android.os.Handler(s.getMainLooper()).post(() -> done.accept(part));
                        photoState = "reçue";
                    } catch (Exception | OutOfMemoryError e) { photoState = "illisible (" + e.getClass().getSimpleName() + ")"; }   // the previous picture stays
                }
                @Override public void onFailure(int code) { photoState = "refusée (" + code + ")"; }
            });
        } catch (Exception e) { photoState = "interdite (" + e.getClass().getSimpleName() + ")"; }   // right not granted yet: the service must be switched off and on once
    }

    static volatile String photoState = "jamais demandée";
    private static final java.util.concurrent.Executor SHOTS = java.util.concurrent.Executors.newSingleThreadExecutor();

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
            if (e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0) Apps.launch(this, a);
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
        // Right after power-on: Android lets this service bring the launcher forward, unlike the boot receiver alone.
        if (android.os.SystemClock.elapsedRealtime() < 180_000 && Apps.prefs(this).getBoolean("boot_start", true))
            startActivity(new android.content.Intent(this, MainActivity.class).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK));
    }
    @Override public boolean onUnbind(android.content.Intent i) { try { unregisterReceiver(screenOn); } catch (Exception ignored) { } running = false; me = null; if (changed != null) changed.run(); learn = null; return super.onUnbind(i); }
    @Override public void onAccessibilityEvent(AccessibilityEvent e) {
        CharSequence p = e.getPackageName();
        if (p != null && e.getEventType() == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            if (p.toString().equals("com.dofun.variety")) lastClass = String.valueOf(e.getClassName());
            if (stockHome(p.toString(), String.valueOf(e.getClassName()))) replaceStock();
        }
        // only real app screens: not our own launcher, not the system bars or the keyboard
        if (p != null && e.getEventType() == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED && !p.toString().equals(getPackageName())
                && !p.toString().startsWith("com.android.systemui") && !p.toString().contains("inputmethod")) lastApp = p.toString();
    }
    @Override public void onInterrupt() { }
}
