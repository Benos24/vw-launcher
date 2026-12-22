package ma.passat.mib;

import android.app.ActivityManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Rect;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.util.Size;

/**
 * The nav app, live, in an Android freeform window over the map tile (what the stock launcher does too).
 * Starting an app that already runs never changes its size, and Android 13 ignores "full screen" for a window. Only
 * moveTaskToFront(task, bounds) does, and it needs the task number, which Android hides: task numbers follow each other,
 * so we create an empty task of ours just before and just after opening the app; its own is the one in between.
 */
final class NavWindow {
    private final MainActivity a;
    private final ActivityManager am;
    private final SharedPreferences prefs;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private String pkg;
    private int task = -1;
    private int order;            // each new order cancels the pending steps of the previous one
    private String last = "–";
    boolean shown;

    NavWindow(MainActivity a) {
        this.a = a;
        am = a.getSystemService(ActivityManager.class);
        prefs = Apps.prefs(a);
    }

    private int boot() { return Settings.Global.getInt(a.getContentResolver(), Settings.Global.BOOT_COUNT, 0); }

    /** Task number of the app, kept until the next reboot (they are dealt again afterwards). */
    private void use(String p) {
        if (p.equals(pkg)) return;
        pkg = p;
        task = p.equals(prefs.getString("nav_task_pkg", "")) && prefs.getInt("nav_task_boot", -1) == boot() ? prefs.getInt("nav_task", -1) : -1;
    }

    private void remember(int id) {
        task = id;
        prefs.edit().putString("nav_task_pkg", pkg).putInt("nav_task_boot", boot()).putInt("nav_task", id).apply();
    }

    private int forgotten = -1;

    private void forget() { forgotten = task; remember(-1); }

    boolean known(String p) { use(p); return task >= 0; }

    private void later(long ms, Runnable r) {
        int o = order;
        ui.postDelayed(() -> { if (o == order && !a.isDestroyed()) r.run(); }, ms);
    }

    /** Over the tile. intent: what to open (the app, or a destination). */
    void show(String p, Intent intent, Rect r, boolean destination) {
        use(p);
        order++;
        shown = true;
        later(3000, a::navReady);
        if (task < 0 || destination) { open(intent, r); return; }
        last = "placer " + r.toShortString();
        move(task, r, Apps.WINDOWING_FREEFORM);
        later(250, () -> {
            move(task, r, Apps.WINDOWING_FREEFORM);   // coming back from full screen, the first order only changes the mode
            later(1200, () -> {
                if (!a.topResumed || visible()) return;
                forget();                              // closed since: that number no longer exists
                open(intent, r);
            });
        });
    }

    private void open(Intent intent, Rect r) {
        last = "ouvrir " + r.toShortString();
        int before = task < 0 ? mark() : -1;
        a.startNav(intent, Apps.still(a, Apps.WINDOWING_FREEFORM, r));
        if (task >= 0) { later(250, () -> move(task, r, Apps.WINDOWING_FREEFORM)); return; }
        int id = between(before, mark());
        if (id >= 0) { remember(id); return; }
        later(1500, () -> {   // slow start: look again
            int late = between(before, mark());
            if (late >= 0) { remember(late); return; }
            last = "déjà ouvert avant : numéro inconnu";
            if (forgotten < 0) return;
            remember(forgotten);        // no new task was born: the app was still running under its old number
            forgotten = -1;
            move(task, r, Apps.WINDOWING_FREEFORM);
            later(250, () -> move(task, r, Apps.WINDOWING_FREEFORM));
        });
    }

    /** The task created between the two marks, or -1 when there is none (the app already ran) or more than one. */
    static int between(int before, int after) { return before >= 0 && after == before + 2 ? before + 1 : -1; }

    /** Hides the window behind the home screen; guidance goes on. done: called once it is no longer in front. */
    void hide(Runnable done) {
        if (!shown) { done.run(); return; }
        shown = false;
        order++;
        last = "cacher";
        if (sticky() && task >= 0) move(task, screen(), Apps.WINDOWING_FULLSCREEN);
        a.comeToFront();
        later(700, () -> retryHide(3, done));
    }

    private void retryHide(int tries, Runnable done) {
        if (tries == 0 || !visible()) { done.run(); return; }
        if (task < 0) { done.run(); Ui.toast(a, "Ferme une fois le GPS depuis les applis récentes : le launcher pourra ensuite le cacher"); return; }
        // Firmware that keeps windows above everything: a full-screen app does go behind.
        prefs.edit().putBoolean("nav_sticky", true).apply();
        move(task, screen(), Apps.WINDOWING_FULLSCREEN);
        a.comeToFront();
        later(400, () -> retryHide(tries - 1, done));
    }

    private boolean sticky() { return prefs.getBoolean("nav_sticky", false); }

    /** Another app is about to open: do not let the window float over it. */
    void leaving() {
        if (!shown) return;
        shown = false;
        order++;
        if (sticky() && task >= 0) move(task, screen(), Apps.WINDOWING_FULLSCREEN);
    }

    /**
     * Same task, same route, whole screen. A window as large as the screen if the unit refuses the real full screen.
     * False when the number is unknown and there is no window to enlarge (the caller opens it the ordinary way).
     */
    boolean full(String p) {
        use(p);
        if (task < 0 && !(shown && HomeService.maximize(p))) return false;
        order++;
        shown = false;
        a.holdNav();
        last = "plein écran";
        if (task < 0) return true;
        move(task, screen(), Apps.WINDOWING_FULLSCREEN);
        // paused, not stopped: Android reports "stopped" up to 10 s late, and a second order would then shrink the map again
        later(400, () -> {
            if (a.paused) return;
            move(task, screen(), Apps.WINDOWING_FULLSCREEN);
            later(2000, () -> {
                if (a.paused) return;
                if (a.topResumed) { forget(); a.openNavPlain(); return; }   // that number no longer exists
                last = "plein écran : fenêtre de la taille de l'écran";
                move(task, screen(), Apps.WINDOWING_FREEFORM);
            });
        });
        return true;
    }

    /** Is the nav window still in front? The accessibility service sees the real windows; else trust the activity order. */
    private boolean visible() {
        Boolean seen = HomeService.sees(pkg);
        return Boolean.TRUE.equals(seen) || !a.topResumed;   // some units leave free windows out of that list: "not seen" proves nothing
    }

    private void move(int id, Rect r, int mode) {
        try { am.moveTaskToFront(id, 0, Apps.still(a, mode, r)); } catch (Exception e) { last += " / " + e.getClass().getSimpleName(); }
    }

    private Rect screen() {
        android.graphics.Point p = new android.graphics.Point();
        a.getWindowManager().getDefaultDisplay().getRealSize(p);
        return new Rect(0, 0, p.x, p.y);
    }

    private int mark() {
        try {
            Size s = am.getAppTaskThumbnailSize();
            int id = am.addAppTask(a, new Intent(a, NavMark.class).addFlags(Intent.FLAG_ACTIVITY_NEW_DOCUMENT | Intent.FLAG_ACTIVITY_MULTIPLE_TASK),
                    null, Bitmap.createBitmap(s.getWidth(), s.getHeight(), Bitmap.Config.ALPHA_8));
            for (ActivityManager.AppTask t : am.getAppTasks()) {
                android.content.ComponentName n = t.getTaskInfo().baseIntent.getComponent();
                if (n != null && n.getClassName().equals(NavMark.class.getName())) t.finishAndRemoveTask();
            }
            return id;
        } catch (Exception e) { return -1; }
    }

    String report() {
        return "Fonctions de l'accueil : " + (HomeService.running ? "activées" : "DÉSACTIVÉES") + "  photo de la carte : " + HomeService.photoState + "\nAppli : " + pkg + "  numéro : " + task + "  affichée : " + shown
                + "\nDernier ordre : " + last
                + "\nReste devant tout : " + sticky() + "  vue par l'accessibilité : " + (pkg == null ? null : HomeService.sees(pkg));
    }
}
