package ma.passat.mib;

import android.app.ActivityManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * The unit opens its own radio at power-on and on its RADIO key. Both read the app to open in a small file:
 * we name the driver's radio there. If the unit refuses, his radio is opened as soon as the stock one shows up.
 */
final class StockRadio {
    private static final File NAME = new File("/data/tw/radio_name");   // line 1 = package, line 2 = activity (read in com.tw.service)
    private static final String OLD = "radio_name_old";   // what the file held before us, "" = there was none
    /** The driver opened the stock radio himself: leave it alone until the next start. */
    static volatile boolean chosen;
    private static volatile String file = "–";
    private static int replaced;
    private static long first, last;

    /** The radio to open instead of the stock one, null to change nothing. */
    static Apps.AppInfo wanted(Context c) {
        Apps.AppInfo a = Apps.slot(c, "radio");
        if (a != null && !a.cn.getPackageName().equals(Tw.PKG_RADIO)) return a;
        if (Apps.prefs(c).contains("slot_radio")) return null;   // stock radio, or none, chosen on purpose
        for (Apps.AppInfo b : Apps.all(c)) if (b.cn.getPackageName().startsWith("com.navimods.radio")) return b;
        return null;
    }

    /** Puts the driver's radio in the unit's file, or gives the file back when he returns to the stock radio. */
    static void name(Context c) {
        Context app = c.getApplicationContext();
        Apps.AppInfo a = wanted(app);
        String want = a == null ? null : a.cn.getPackageName() + "\n" + a.cn.getClassName() + "\n";
        new Thread(() -> write(Apps.prefs(app), want)).start();
    }

    private static synchronized void write(SharedPreferences p, String want) {
        try {
            String old = p.getString(OLD, null);
            if (want == null) {
                if (old == null) { file = "–"; return; }
                if (old.isEmpty()) Files.deleteIfExists(NAME.toPath()); else Files.write(NAME.toPath(), old.getBytes(StandardCharsets.UTF_8));
                p.edit().remove(OLD).apply();
                file = "rendu";
                return;
            }
            String now = NAME.exists() ? new String(Files.readAllBytes(NAME.toPath()), StandardCharsets.UTF_8) : "";
            if (!now.trim().equals(want.trim())) {
                Files.write(NAME.toPath(), want.getBytes(StandardCharsets.UTF_8));
                if (old == null) p.edit().putString(OLD, now).apply();
            }
            if (p.contains(OLD)) { NAME.setReadable(true, false); NAME.setWritable(true, false); }   // read by another app of the unit
            file = "accepté";
        } catch (Exception e) { file = "refusé (" + e.getClass().getSimpleName() + ")"; }
    }

    /** The stock radio just came on screen. */
    static void seen(Context c) {
        Apps.AppInfo a = chosen ? null : wanted(c);
        if (a == null) return;
        Handler h = new Handler(Looper.getMainLooper());
        if (MainActivity.reversing()) { h.postDelayed(() -> again(c), 1000); return; }   // nothing over the reversing camera
        long now = SystemClock.elapsedRealtime();
        if (now - last < 1500) return;   // one opening tells several events
        last = now;
        if (now - first > 60_000) { first = now; replaced = 0; }
        if (replaced >= 3) return;   // the unit insists: no endless fight on the screen
        replaced++;
        if (!Apps.launch(c, a)) return;
        // Android only closes what is out of sight
        h.postDelayed(() -> again(c), 2000);
        for (int ms : new int[]{2500, 6000}) h.postDelayed(() -> {
            if (!chosen) c.getSystemService(ActivityManager.class).killBackgroundProcesses(Tw.PKG_RADIO);
        }, ms);
    }

    static void again(Context c) { if (HomeService.front(Tw.PKG_RADIO)) seen(c); }

    static String report(Context c) {
        Apps.AppInfo a = wanted(c);
        return "Au contact : " + (a == null ? "d'origine" : a.label) + "  fichier " + file + "  remplacée " + replaced + "  d'origine : " + state(c);
    }

    private static String state(Context c) {
        boolean others = false;
        try {
            for (ActivityManager.RunningAppProcessInfo r : c.getSystemService(ActivityManager.class).getRunningAppProcesses()) {
                if (r.processName.startsWith(Tw.PKG_RADIO)) return "ouverte";
                if (!r.processName.startsWith(c.getPackageName())) others = true;
            }
        } catch (Exception ignored) { }
        return others ? "fermée" : "inconnu";   // Android usually shows an app nothing but itself
    }
}
