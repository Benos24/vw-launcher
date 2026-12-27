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
 * It lays the files where the unit's own two apps look for them (no USB key needed); those apps install them. The way of the TS10S manual, chapter 16, for the animation: its app open, « Menu » in the panel pulled from the top, OK, password « Topway », the file, OK.
 * The animation is an MP4 made like the unit's own (/system_tw/media/boot.mp4). The 5.4.1 to 5.4.3 sent the copy orders of that app themselves: nothing changed in the car. No order leaves from here any more.
 */
final class BootFiles {
    static final String[] LOGOS = {"logo-vw-tourne.png"}, ANIMATION = {"vw-cercle.mp4"};   // photo of the car, 27 December 2026: the panel is upright (720 x 1280). The unit lays the file in its top left corner, as it is, then all is seen turned to the left. So this file is turned to the right, 512 x 792, its logo in the middle of the screen
    private static final String[] OLD = {"logo-vw.png", "logo-vw-droite.png", "logo-vw-gauche.png", "logo-vw-centre.png", "bootanimation-cercle.zip"};   // of the 5.4 to 5.4.3

    static final Intent LOGO_APP = new Intent("com.tw.LogoActivity").setClassName("com.dofun.carsetting", "com.dofun.carsetting.activity.LogoActivity"),
            ANIMATION_APP = new Intent(Intent.ACTION_MAIN).setClassName("com.tw.bootanimation", "com.tw.bootanimation.BootAnimationActivity");

    /** Those apps only list the root of the internal memory and /logo: Android lets an app write there with « all files access » alone. */
    static boolean allowed() { return Build.VERSION.SDK_INT >= 30 && Environment.isExternalStorageManager(); }

    static Intent allow(Context x) { return new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:" + x.getPackageName())); }

    private static File place(String name) {
        File root = Environment.getExternalStorageDirectory();
        return new File(name.endsWith(".png") ? new File(root, "logo") : root, name);
    }

    static boolean there(String[] names) {
        for (String n : names) if (!place(n).isFile()) return false;
        return true;
    }

    /** Under another name first: a copy cut short must never be offered to the unit's apps. */
    static void copy(Context x, String[] names) throws java.io.IOException {
        for (String n : OLD) place(n).delete();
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
