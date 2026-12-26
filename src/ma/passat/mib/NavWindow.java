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
 * Android also burns a number when the app was already open, so that number may be wrong: every candidate since the last
 * reboot is kept and each order goes to all of them (an order for a number that does not exist does nothing).
 * The TS10S firmware gives the real task list to every app (its own map window needs it): when that list is open, it
 * replaces the guess, and also tells that the app is closed.
 */
final class NavWindow {
    private final MainActivity a;
    private final ActivityManager am;
    private final SharedPreferences prefs;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private String pkg;
    private String tasks = "";     // candidate task numbers, "89,117"
    private int order;            // each new order cancels the pending steps of the previous one
    private String last = "–";
    boolean wasFull;
    boolean shown;
    private boolean gone;         // another app is opening: the orders still waiting must not put the map over it

    NavWindow(MainActivity a) {
        this.a = a;
        am = a.getSystemService(ActivityManager.class);
        prefs = Apps.prefs(a);
    }

    private int boot() { return Settings.Global.getInt(a.getContentResolver(), Settings.Global.BOOT_COUNT, 0); }

    /** Candidates of the app, kept until the next reboot (numbers are dealt again afterwards). */
    private void use(String p) {
        if (look(p) || p.equals(pkg)) return;
        pkg = p;
        tasks = p.equals(prefs.getString("nav_task_pkg", "")) && prefs.getInt("nav_task_boot", -1) == boot() ? prefs.getString("nav_tasks", "") : "";
        if (tasks.isEmpty() && prefs.getInt("nav_task", -1) >= 0 && prefs.getInt("nav_task_boot", -1) == boot()) tasks = "" + prefs.getInt("nav_task", -1);   // up to 2.8
    }

    private boolean listOpen;     // this unit shows us the tasks of the other apps

    /** Reads the app's real task numbers. False when this unit hides them: the guess stays in charge. */
    private boolean look(String p) {
        java.util.List<Integer> ids = new java.util.ArrayList<>();
        java.util.List<String> owners = new java.util.ArrayList<>();
        try {
            for (ActivityManager.RunningTaskInfo t : am.getRunningTasks(100)) {
                android.content.ComponentName n = t.baseActivity != null ? t.baseActivity : t.topActivity;
                if (n == null) continue;
                ids.add(t.id);
                owners.add(n.getPackageName());
            }
        } catch (Exception e) { return false; }
        String found = real(a.getPackageName(), p, ids, owners);
        if (found != null) listOpen = true;
        else if (listOpen) found = "";   // open before, and nothing but us now: every other app is closed
        else return false;
        pkg = p;
        if (!found.equals(tasks)) {
            tasks = found;
            prefs.edit().putString("nav_task_pkg", pkg).putInt("nav_task_boot", boot()).putString("nav_tasks", tasks).apply();
        }
        return true;
    }

    /** Task numbers of p, "" when it is closed, null when the list only holds our own tasks (Android's normal rule). */
    static String real(String own, String p, java.util.List<Integer> ids, java.util.List<String> owners) {
        String found = null;
        for (int i = 0; i < ids.size(); i++) {
            if (owners.get(i).equals(own)) continue;
            if (found == null) found = "";
            if (owners.get(i).equals(p)) found = add(found, ids.get(i));
        }
        return found;
    }

    /** Newest last, at most 20. */
    static String add(String list, int id) {
        if (("," + list + ",").contains("," + id + ",")) return list;
        String all = list.isEmpty() ? "" + id : list + "," + id;
        return all.split(",").length > 20 ? all.substring(all.indexOf(',') + 1) : all;
    }

    private void remember(int id) {
        tasks = add(tasks, id);
        prefs.edit().putString("nav_task_pkg", pkg).putInt("nav_task_boot", boot()).putString("nav_tasks", tasks).apply();
    }

    /** The driver erased the memory (diagnostic). */
    void forget() { tasks = ""; pkg = null; listOpen = false; }

    boolean known(String p) { use(p); return !tasks.isEmpty(); }

    private void later(long ms, Runnable r) {
        int o = order;
        ui.postDelayed(() -> { if (o == order && !a.isDestroyed()) r.run(); }, ms);
    }

    /** Over the tile. intent: what to open (the app, or a destination). */
    void show(String p, Intent intent, Rect r, boolean destination) {
        use(p);
        order++;
        shown = true;
        gone = false;
        later(3000, a::navReady);
        if (wasFull) a.mapShrinks();
        if (!destination && a.veil(true)) later(70, () -> { if (!gone) place(intent, r); });   // our cover first
        else if (destination) open(intent, r);
        else place(intent, r);
    }

    private void place(Intent intent, Rect r) {
        if (tasks.isEmpty()) { open(intent, r); return; }
        last = "placer " + r.toShortString();
        move(r, Apps.WINDOWING_FREEFORM);
        boolean twice = wasFull;
        wasFull = false;
        later(250, () -> {
            if (twice) move(r, Apps.WINDOWING_FREEFORM);   // coming back from full screen, the first order only changes the mode
            later(2500, () -> { if (!gone && a.topResumed && !visible()) open(intent, r); });   // closed since
        });
    }

    private void open(Intent intent, Rect r) {
        last = "ouvrir " + r.toShortString();
        if (listOpen) {
            a.startNav(intent, Apps.still(a, Apps.WINDOWING_FREEFORM, r));
            for (int ms : new int[]{250, 1500}) later(ms, () -> { look(pkg); if (!tasks.isEmpty()) move(r, Apps.WINDOWING_FREEFORM); });   // twice: slow start
            return;
        }
        int before = mark();
        a.startNav(intent, Apps.still(a, Apps.WINDOWING_FREEFORM, r));
        int id = between(before, mark());
        if (id >= 0) remember(id);
        else later(1500, () -> { int late = between(before, mark()); if (late >= 0) remember(late); });   // slow start: look again
        if (!tasks.isEmpty()) later(250, () -> move(r, Apps.WINDOWING_FREEFORM));
    }

    /** The task created between the two marks, or -1 when there is none (the app already ran) or more than one. */
    static int between(int before, int after) { return before >= 0 && after == before + 2 ? before + 1 : -1; }

    /** Only without the "over other apps" permission: the home screen goes in front of the map. Guidance goes on. */
    void hide() {
        if (!shown) return;
        shown = false;
        order++;
        last = "cacher";
        a.navFocus();
        a.comeToFront();
    }

    /**
     * Same task, same route, whole screen.
     * False when the number is unknown and there is no window to enlarge (the caller opens it the ordinary way).
     */
    boolean full(String p) {
        use(p);
        if (tasks.isEmpty() && !(shown && HomeService.maximize(p))) return false;
        order++;
        shown = false;
        a.holdNav();
        last = "plein écran";
        wasFull = true;
        a.hideSheets();
        a.navFocus();
        if (tasks.isEmpty()) return true;
        move(screen(), Apps.WINDOWING_FULLSCREEN);
        // paused, not stopped: Android reports "stopped" up to 10 s late, and a second order would then shrink the map again
        later(400, () -> {
            if (a.paused) return;
            move(screen(), Apps.WINDOWING_FULLSCREEN);
            later(3000, () -> {
                if (a.paused) return;
                if (a.topResumed) a.openNavPlain();   // closed since
                else if (!HomeService.maximize(p)) Ui.toast(a, "Ferme une fois le GPS dans les applis récentes : il s'ouvrira ensuite en plein écran");   // opened before us, number unknown
            });
        });
        return true;
    }

    /** Is the nav window still in front? The accessibility service sees the real windows; else trust the activity order. */
    private boolean visible() {
        Boolean seen = HomeService.sees(pkg);
        return Boolean.TRUE.equals(seen) || !a.topResumed;   // some units leave free windows out of that list: "not seen" proves nothing
    }

    void left() { gone = true; }

    private void move(Rect r, int mode) {
        if (gone && mode == Apps.WINDOWING_FREEFORM) return;
        for (String id : tasks.split(","))
        try { am.moveTaskToFront(Integer.parseInt(id), 0, Apps.still(a, mode, r)); } catch (Exception e) { last += " / " + e.getClass().getSimpleName(); }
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
        return "Fonctions de l'accueil : " + (HomeService.running ? "activées" : "DÉSACTIVÉES") + "\nAppli : " + pkg + "  numéros : " + tasks + (listOpen ? " (réels)" : " (devinés)") + "  affichée : " + shown
                + "\nDernier ordre : " + last
                + "\nVue par l'accessibilité : " + (pkg == null ? null : HomeService.sees(pkg));
    }
}
