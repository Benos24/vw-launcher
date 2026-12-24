package ma.passat.mib;

import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInstaller;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;

import org.json.JSONObject;

import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Over-the-air updates from a GitHub repository: reads update.json at the root of its main branch,
 * compares its version with the installed one and installs the .apk it points to.
 */
final class Updater {
    static final String DEFAULT_REPO = "Benos24/vw-launcher";
    private static final long AUTO_INTERVAL = 6 * 3600_000L;
    private static volatile boolean busy;

    interface Status { void on(String message); }

    static String repo(Context c) { return Apps.prefs(c).getString("update_repo", DEFAULT_REPO).trim(); }

    static String currentVersion(Context c) {
        try { return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName; } catch (Exception e) { return "0"; }
    }

    /** Compares dotted versions numerically: "1.10" > "1.9". Leading "v" ignored. */
    static int compare(String a, String b) {
        String[] x = a.replaceAll("^[vV]", "").split("[^0-9]+"), y = b.replaceAll("^[vV]", "").split("[^0-9]+");
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            int p = i < x.length && !x[i].isEmpty() ? Integer.parseInt(x[i]) : 0;
            int q = i < y.length && !y[i].isEmpty() ? Integer.parseInt(y[i]) : 0;
            if (p != q) return Integer.compare(p, q);
        }
        return 0;
    }

    /** Automatic check: at most every 6 h, and again as soon as the network comes back. */
    static void autoCheck(Context c) {
        SharedPreferences p = Apps.prefs(c);
        if (!p.getBoolean("update_auto", true) || repo(c).isEmpty()) return;
        if (System.currentTimeMillis() - p.getLong("update_last", 0) < AUTO_INTERVAL) return;
        Context app = c.getApplicationContext();
        check(app, false, m -> {
            // Stay silent while nothing changes; speak up once an update is on its way.
            if (m.startsWith("Mise à jour") || m.startsWith("Téléchargement") || m.startsWith("Installation") || m.startsWith("Autorisez"))
                Ui.toast(app, m);
        });
    }

    private static boolean watching;

    static void watchNetwork(Context c) {
        if (watching) return; // one callback for the whole process, even if the activity is recreated
        watching = true;
        ConnectivityManager cm = c.getSystemService(ConnectivityManager.class);
        if (cm == null) return;
        try {
            cm.registerDefaultNetworkCallback(new ConnectivityManager.NetworkCallback() {
                @Override public void onAvailable(Network n) {
                    Apps.prefs(c).edit().putLong("update_last", 0).apply();
                    new Handler(Looper.getMainLooper()).postDelayed(() -> autoCheck(c), 15_000);
                }
            });
        } catch (Exception ignored) { }
    }

    /** Checks GitHub; installs when a newer release exists. status receives messages on the main thread. */
    static void check(Context c, boolean manual, Status status) {
        if (busy) { post(status, "Vérification déjà en cours…"); return; }
        String repo = repo(c);
        if (repo.isEmpty()) { post(status, "Aucun dépôt GitHub configuré"); return; }
        busy = true;
        post(status, "Recherche de mises à jour…");
        new Thread(() -> {
            try {
                Apps.prefs(c).edit().putLong("update_last", System.currentTimeMillis()).apply();
                // update.json at the repo root: {"version":"1.2","apk":"releases/VW-Launcher-1.2.apk","notes":"..."}
                String base = "https://raw.githubusercontent.com/" + repo + "/main/";
                // The API answers at once; the raw file can stay 5 minutes behind after a release.
                HttpURLConnection h = open("https://api.github.com/repos/" + repo + "/contents/update.json");
                h.setRequestProperty("Accept", "application/vnd.github.raw+json");
                if (h.getResponseCode() != 200) h = open(base + "update.json?t=" + System.currentTimeMillis());   // 60 requests an hour at most
                if (h.getResponseCode() == 404) { post(status, "Aucune version publiée sur " + repo); return; }
                JSONObject rel = new JSONObject(read(h.getInputStream()));
                String tag = rel.getString("version");
                String current = currentVersion(c);
                if (compare(tag, current) <= 0) { post(status, "Le launcher est à jour (version " + current + ")"); return; }
                String apk = rel.optString("apk", "");
                if (!apk.toLowerCase().endsWith(".apk")) { post(status, "La version " + tag + " ne contient pas de fichier APK"); return; }
                String url = apk.startsWith("http") ? apk : base + apk;
                Apps.prefs(c).edit().putString("update_notes", rel.optString("notes", "")).apply();
                if (!manual && !Apps.prefs(c).getBoolean("update_install", true)) {
                    post(status, "Mise à jour " + tag + " disponible : Launcher → Système");
                    return;
                }
                if (Build.VERSION.SDK_INT >= 26 && !c.getPackageManager().canRequestPackageInstalls()) {
                    if (!manual) { post(status, "Mise à jour " + tag + " disponible : Launcher → Autorisations → Mises à jour"); return; }   // never a page of Android by itself while driving
                    post(status, "Autorisez « Installer des applis inconnues » pour VW Launcher, puis relancez");
                    c.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + c.getPackageName()))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                    return;
                }
                post(status, "Téléchargement de la version " + tag + "…");
                install(c, url);
                post(status, "Installation de la version " + tag + "…");
            } catch (java.net.UnknownHostException | java.net.SocketException | java.net.SocketTimeoutException e) {
                post(status, "Pas de connexion Internet : réessayez plus tard");
            } catch (Exception e) {
                post(status, "Échec de la mise à jour : " + e.getMessage());
            } finally {
                busy = false;
            }
        }).start();
    }

    private static HttpURLConnection open(String url) throws Exception {
        HttpURLConnection h = (HttpURLConnection) new URL(url).openConnection();
        h.setConnectTimeout(15_000);
        h.setReadTimeout(60_000);
        h.setInstanceFollowRedirects(true);
        h.setRequestProperty("User-Agent", "VW-Launcher");
        return h;
    }

    private static String read(InputStream in) throws Exception {
        java.io.ByteArrayOutputStream b = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) b.write(buf, 0, n);
        in.close();
        return b.toString("UTF-8");
    }

    /** Streams the APK straight into a PackageInstaller session (no storage permission needed). */
    private static void install(Context c, String url) throws Exception {
        PackageInstaller pi = c.getPackageManager().getPackageInstaller();
        PackageInstaller.SessionParams params = new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
        params.setAppPackageName(c.getPackageName());
        if (Build.VERSION.SDK_INT >= 31) params.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED);
        int id = pi.createSession(params);
        try (PackageInstaller.Session s = pi.openSession(id)) {
            HttpURLConnection h = open(url);
            if (h.getResponseCode() != 200) throw new Exception("téléchargement HTTP " + h.getResponseCode());
            try (InputStream in = h.getInputStream(); OutputStream out = s.openWrite("update.apk", 0, h.getContentLengthLong())) {
                byte[] buf = new byte[65536];
                int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                s.fsync(out);
            }
            Intent done = new Intent(c, InstallResult.class);
            int flags = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0);
            s.commit(PendingIntent.getBroadcast(c, id, done, flags).getIntentSender());
        } catch (Exception e) {
            try { pi.abandonSession(id); } catch (Exception ignored) { }   // else the half-downloaded file stays on the unit
            throw e;
        }
    }

    private static void post(Status s, String m) {
        if (s != null) new Handler(Looper.getMainLooper()).post(() -> s.on(m));
    }

    /** Receives the installer's answer; shows Android's confirmation screen when it asks for one. */
    public static class InstallResult extends BroadcastReceiver {
        @Override public void onReceive(Context c, Intent i) {
            int st = i.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE);
            if (st == PackageInstaller.STATUS_PENDING_USER_ACTION) {
                Intent confirm = i.getParcelableExtra(Intent.EXTRA_INTENT);
                if (confirm != null) c.startActivity(confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            } else if (st != PackageInstaller.STATUS_SUCCESS) {
                Ui.toast(c, "Mise à jour refusée : " + i.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE));
            }
        }
    }
}
