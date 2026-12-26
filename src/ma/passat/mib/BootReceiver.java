package ma.passat.mib;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Brings the launcher back after boot (head units that restore their own launcher) and after an update. */
public class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        boolean updated = Intent.ACTION_MY_PACKAGE_REPLACED.equals(i.getAction());
        if (!updated && !Apps.prefs(c).getBoolean("boot_start", true)) return;
        open(c);
        if (updated || HomeService.running) return;   // the accessibility service watches for the stock launcher itself
        PendingResult keep = goAsync();
        new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> { open(c); keep.finish(); }, 7000);
    }

    private static void open(Context c) {
        if (MainActivity.inFront()) return;
        try {
            c.startActivity(new Intent(c, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (Exception ignored) { } // background start can be refused; the HOME role still applies
    }
}
