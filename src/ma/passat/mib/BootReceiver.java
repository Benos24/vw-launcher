package ma.passat.mib;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Brings the launcher back after boot (head units that restore their own launcher) and after an update. */
public class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        boolean updated = Intent.ACTION_MY_PACKAGE_REPLACED.equals(i.getAction());
        if (!updated && !Apps.prefs(c).getBoolean("boot_start", true)) return;
        try {
            c.startActivity(new Intent(c, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (Exception ignored) { } // background start can be refused; the HOME role still applies
    }
}
