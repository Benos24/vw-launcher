package ma.passat.mib;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.provider.MediaStore;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Trial: what the car says through TWUtil, as the unit's own apps ask for it. A link of its own, open only while the car data page is shown,
 * so that a refusal or a crash cannot touch the radio (Tw.java). The car box (1281) is only listened to: never write to it, it sets the car.
 */
final class CarLink {
    private static final int BOX = 1281, OUTSIDE = 1288, ENGINE = 1291, BATTERY = 1292;
    static final String MARK = "tw_car_crash";

    private final Context c;
    private Object util;
    private String state;
    private int heard;
    String outside, speed, rpm, battery;   // null until received
    private final Map<Integer, TreeSet<String>> frames = new TreeMap<>();   // car box: number of the frame, contents seen

    CarLink(Context c) { this.c = c.getApplicationContext(); }

    /** Native vendor code: if it kills the launcher, the mark stays and it is not tried again (« Effacer la mémoire GPS » removes it). */
    void open() {
        SharedPreferences p = Apps.prefs(c);
        if (p.getBoolean(MARK, false)) { state = "désactivé (a planté)"; return; }
        p.edit().putBoolean(MARK, true).commit();
        try {
            Class<?> k = Class.forName("android.tw.john.TWUtil");
            Object u = k.getConstructor().newInstance();
            int r = (Integer) k.getMethod("open", short[].class).invoke(u, (Object) new short[]{BOX, OUTSIDE, ENGINE, BATTERY});
            if (r == 0) {
                k.getMethod("start").invoke(u);
                k.getMethod("addHandler", String.class, Handler.class).invoke(u, "vwcar", handler);
                util = u;
                state = "ouvert";
                write(OUTSIDE, 255);
                write(BATTERY, 255);
                write(ENGINE, 2, 255);   // 2 starts the speed and the engine speed, 0 stops them, as the dashcam app does
            } else state = "refusé (" + r + ")";
        } catch (Throwable e) { state = "absent (" + (e.getCause() == null ? e : e.getCause()).getClass().getSimpleName() + ")"; }
        p.edit().remove(MARK).commit();
    }

    void close() {
        if (util == null) return;
        write(ENGINE, 0, 255);
        for (String m : new String[]{"stop", "close"}) try { util.getClass().getMethod(m).invoke(util); } catch (Throwable ignored) { }
        util = null;
    }

    private void write(int... a) {
        Class<?>[] t = new Class<?>[a.length];
        Object[] v = new Object[a.length];
        for (int i = 0; i < a.length; i++) { t[i] = int.class; v[i] = a[i]; }
        try { util.getClass().getMethod("write", t).invoke(util, v); } catch (Throwable ignored) { }
    }

    private final Handler handler = new Handler(Looper.getMainLooper()) {
        @Override public void handleMessage(Message m) { if (util != null) on(m.what, m.arg1, m.arg2, m.obj); }
    };

    void on(int what, int a1, int a2, Object o) {
        byte[] b = o instanceof byte[] ? (byte[]) o : new byte[0];
        heard++;
        if (what == OUTSIDE && b.length > 1) outside = temperature(b);
        else if (what == BATTERY && a1 == 0 && b.length > 1) battery = volts(b);
        else if (what == ENGINE) {
            speed = a1 >= 0 && a1 < 400 ? String.valueOf(a1) : null;
            rpm = a2 >= 0 && a2 < 10_000 ? String.valueOf(a2) : null;   // 65535: unknown
        }
        TreeSet<String> seen = frames.get(what == BOX ? a1 : -what);
        if (seen == null) frames.put(what == BOX ? a1 : -what, seen = new TreeSet<>());
        if (seen.size() < 40) seen.add((what == BOX ? "" : a1 + " " + a2 + " : ") + hex(b));
    }

    /** As the unit's status bar reads it: bit 0 of the first byte for °F, then signed degrees. */
    static String temperature(byte[] b) {
        boolean f = (b[0] & 1) == 1;
        int t = f ? Math.round((b[1] - 32) / 1.8f) : b[1];
        return t < -40 || t > 80 ? null : t + " °C";
    }

    /** Hundredths of a volt on 15 bits; top bit: invalid. */
    static String volts(byte[] b) {
        return b[0] < 0 ? null : Car.number((b[0] << 8 | b[1] & 255) / 100f) + " V";
    }

    private static String hex(byte[] b) {
        StringBuilder s = new StringBuilder();
        for (byte x : b) s.append(String.format("%02X ", x));
        return s.toString().trim();
    }

    /** One line for the photo. */
    String state() { return "TWUtil " + state + ", " + heard + " messages, " + frames.size() + " sortes"; }

    /** Everything heard, for the file. */
    String log() {
        StringBuilder s = new StringBuilder(state());
        for (Map.Entry<Integer, TreeSet<String>> f : frames.entrySet()) {
            s.append(f.getKey() < 0 ? "\n\nmessage " + -f.getKey() : "\n\n1281, trame " + f.getKey());
            for (String x : f.getValue()) s.append("\n  ").append(x);
        }
        return s.toString();
    }

    // ---------------------------------------------------------------- copy for the PC

    /** Copies the unit's car programs and what was read into Download. Returns what was done, in words for the driver; not on the UI thread. */
    static String export(Context c, String log) {
        if (android.os.Build.VERSION.SDK_INT < 29) return "Il faut Android 10 ou plus récent.";
        StringBuilder done = new StringBuilder();
        boolean carInfo = false;
        String wrong = "";
        for (PackageInfo p : c.getPackageManager().getInstalledPackages(0)) {
            if (!p.packageName.startsWith("com.tw.car") || p.packageName.equals("com.tw.carchoose")) continue;
            try (InputStream in = new FileInputStream(new File(p.applicationInfo.publicSourceDir))) {
                done.append("\n").append(save(c, p.packageName + "_" + p.versionName + ".apk", "application/vnd.android.package-archive", in));
                carInfo |= p.packageName.equals("com.tw.car");
            } catch (Exception e) { wrong += "\n" + p.packageName + " : copie refusée (" + e.getClass().getSimpleName() + ")"; }
        }
        try (InputStream in = new java.io.ByteArrayInputStream(log.getBytes(StandardCharsets.UTF_8))) {
            done.append("\n").append(save(c, "infos-voiture.txt", "text/plain", in));
        } catch (Exception e) { wrong += "\ninfos-voiture.txt : copie refusée (" + e.getClass().getSimpleName() + ")"; }
        return (done.length() > 0 ? "Dans le dossier Download de l'écran, à mettre sur une clé USB :" + done : "Rien n'a été copié.")
                + (carInfo || wrong.contains("com.tw.car :") ? "" : "\nCar info (com.tw.car) n'est pas installée ici.") + wrong;
    }

    private static String save(Context c, String name, String type, InputStream in) throws java.io.IOException {
        ContentResolver r = c.getContentResolver();
        ContentValues v = new ContentValues();
        v.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
        v.put(MediaStore.MediaColumns.MIME_TYPE, type);
        v.put(MediaStore.MediaColumns.IS_PENDING, 1);
        Uri u = r.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
        if (u == null) throw new java.io.IOException();
        try (OutputStream out = r.openOutputStream(u)) {
            byte[] b = new byte[65536];
            for (int n; (n = in.read(b)) > 0; ) out.write(b, 0, n);
        } catch (java.io.IOException | RuntimeException e) { r.delete(u, null, null); throw e; }   // never half a file
        v.clear();
        v.put(MediaStore.MediaColumns.IS_PENDING, 0);
        r.update(u, v, null, null);
        return name;
    }
}
