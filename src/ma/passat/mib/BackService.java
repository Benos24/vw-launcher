package ma.passat.mib;

import android.accessibilityservice.AccessibilityService;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

/** Back in a radio or music app goes Home instead, so the app (and its sound) keeps running, like Dudu. */
public class BackService extends AccessibilityService {
    private static final String AUDIO_APPS = ".*(radio|music|btmusic|bluetooth|\\.bt$|spotify|deezer|anghami|tidal|podcast).*";

    static boolean keepsPlaying(String pkg, String mediaPkg) {
        return pkg != null && (pkg.equals(mediaPkg) || pkg.toLowerCase(java.util.Locale.ROOT).matches(AUDIO_APPS));
    }

    @Override protected boolean onKeyEvent(KeyEvent e) {
        if (e.getKeyCode() != KeyEvent.KEYCODE_BACK) return false;
        AccessibilityNodeInfo root = getRootInActiveWindow();
        String pkg = root == null || root.getPackageName() == null ? null : root.getPackageName().toString();
        Apps.AppInfo media = Apps.slot(this, "media");
        if (!keepsPlaying(pkg, media == null ? null : media.cn.getPackageName())) return false;
        if (e.getAction() == KeyEvent.ACTION_UP) performGlobalAction(GLOBAL_ACTION_HOME);
        return true; // swallow both down and up so the app never sees Back
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent e) { }
    @Override public void onInterrupt() { }
}
