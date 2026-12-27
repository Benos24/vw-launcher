package ma.passat.mib;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.Settings;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

/**
 * PROVISIONAL, to be removed once the start-up logo and animation are on the unit: this class, assets/boot_* (flat: aapt2 on Windows spoils sub-folders), MANAGE_EXTERNAL_STORAGE and what is marked « BootFiles » in SettingsActivity.
 * It lays the files where the unit's own two apps look for them (no USB key needed). The logo is installed by its app. The animation cannot be: its app only imports with a « Menu » key, which this unit does not have.
 * So install() sends the two orders of that app, word for word, with the driver's agreement (27 December 2026). Nothing else goes that way.
 */
final class BootFiles {
    static final String[] LOGOS = {"logo-vw-centre.png"}, ANIMATION = {"bootanimation-cercle.zip"};   // seen in the car: the unit lays the logo in the bottom left corner, as it is. This one is wide and high enough to end up in the middle
    private static final String[] OLD = {"logo-vw.png", "logo-vw-droite.png", "logo-vw-gauche.png"};   // of the 5.4

    static final Intent LOGO_APP = new Intent("com.tw.LogoActivity").setClassName("com.dofun.carsetting", "com.dofun.carsetting.activity.LogoActivity"),
            ANIMATION_APP = new Intent(Intent.ACTION_MAIN).setClassName("com.tw.bootanimation", "com.tw.bootanimation.BootAnimationActivity");

    /** Those apps only list the root of the internal memory and /logo: Android lets an app write there with « all files access » alone. */
    static boolean allowed() { return Build.VERSION.SDK_INT >= 30 && Environment.isExternalStorageManager(); }

    static Intent allow(Context x) { return new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:" + x.getPackageName())); }

    private static File place(String name) {
        File root = Environment.getExternalStorageDirectory();
        return new File(name.endsWith(".zip") ? root : new File(root, "logo"), name);
    }

    static boolean there(String[] names) {
        for (String n : names) if (!place(n).isFile()) return false;
        return true;
    }

    private static final String INSTALLED = "/data/local/bootanimation.zip";
    private static final int SHELL = 40730;

    /** The two orders of com.tw.bootanimation, same numbers, same order. Null when they left, else what went wrong. « Android » in that app takes the animation away again. */
    static String install() {
        File zip = place(ANIMATION[0]);
        if (!zip.isFile()) return "animation absente";
        try {
            Class<?> k = Class.forName("android.tw.john.TWUtil");
            Object u = k.getConstructor().newInstance();
            int opened = (Integer) k.getMethod("open", short[].class).invoke(u, (Object) null);
            java.lang.reflect.Method w = k.getMethod("write", int.class, int.class, int.class, Object.class);
            w.invoke(u, SHELL, 0, 0, "cp \"/sdcard/" + ANIMATION[0] + "\" " + INSTALLED);
            w.invoke(u, SHELL, 2, 0, "chmod 755 " + INSTALLED);
            android.os.SystemClock.sleep(3000);   // that app keeps its link while it copies
            k.getMethod("close").invoke(u);
            return opened == 0 ? null : "réponse " + opened + " du TS10";   // that app does not look at the answer: the orders leave all the same
        } catch (Throwable e) { return (e.getCause() == null ? e : e.getCause()).getClass().getSimpleName(); }
    }

    /** Ours is in place, as far as Android lets us look. False says nothing. */
    static boolean installed() { long n = new File(INSTALLED).length(); return n > 0 && n == place(ANIMATION[0]).length(); }

    /** Under another name first: a copy cut short must never be offered to the unit's apps. */
    static void copy(Context x, String[] names) throws java.io.IOException {
        if (names == LOGOS) for (String n : OLD) place(n).delete();
        for (String n : names) {
            File to = place(n), part = new File(to.getParentFile(), "." + n + ".part");
            to.getParentFile().mkdirs();
            try (InputStream in = x.getAssets().open("boot_" + n); FileOutputStream out = new FileOutputStream(part)) {
                byte[] b = new byte[65536];
                for (int k; (k = in.read(b)) > 0; ) out.write(b, 0, k);
                out.getFD().sync();
            }
            if (!part.renameTo(to)) { part.delete(); throw new java.io.IOException(n); }
        }
    }

    /** Our copies only; the folder goes too when nothing else is in it. */
    static void erase() {
        for (String[] l : new String[][]{LOGOS, OLD, ANIMATION}) for (String n : l) place(n).delete();
        place(LOGOS[0]).getParentFile().delete();
    }
}
