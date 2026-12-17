package ma.passat.mib;

import android.accessibilityservice.AccessibilityService;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

/**
 * Back in a radio or music app goes Home instead, so the app (and its sound) keeps running, like Dudu.
 * Also lets a steering-wheel key open a chosen app instead of its usual action.
 */
public class BackService extends AccessibilityService {
    /** Set by the settings screen: the next key pressed is reported here instead of acting. */
    static volatile java.util.function.IntConsumer learn;
    static volatile boolean running;
    private int swallowUp = -1;
    private static final String AUDIO_APPS = ".*(radio|music|btmusic|bluetooth|\\.bt$|spotify|deezer|anghami|tidal|podcast).*";

    static boolean keepsPlaying(String pkg, String mediaPkg) {
        return pkg != null && (pkg.equals(mediaPkg) || pkg.toLowerCase(java.util.Locale.ROOT).matches(AUDIO_APPS));
    }

    static String swcSlot(int keyCode) { return "swc_" + keyCode; }

    @Override protected boolean onKeyEvent(KeyEvent e) {
        int code = e.getKeyCode();
        if (e.getAction() == KeyEvent.ACTION_UP && code == swallowUp) { swallowUp = -1; return true; }
        java.util.function.IntConsumer l = learn;
        if (l != null && e.getAction() == KeyEvent.ACTION_DOWN) {
            learn = null;
            swallowUp = code;
            new android.os.Handler(getMainLooper()).post(() -> l.accept(code));
            return true;
        }
        if (Apps.prefs(this).contains("slot_" + swcSlot(code))) {
            Apps.AppInfo a = Apps.slot(this, swcSlot(code));
            if (a == null) return false; // mapped app was uninstalled: give the key back its normal action
            if (e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0) Apps.launch(this, a);
            return true;
        }
        if (code != KeyEvent.KEYCODE_BACK) return false;
        AccessibilityNodeInfo root = getRootInActiveWindow();
        String pkg = root == null || root.getPackageName() == null ? null : root.getPackageName().toString();
        Apps.AppInfo media = Apps.slot(this, "media");
        if (!keepsPlaying(pkg, media == null ? null : media.cn.getPackageName())) return false;
        if (e.getAction() == KeyEvent.ACTION_UP) performGlobalAction(GLOBAL_ACTION_HOME);
        return true; // swallow both down and up so the app never sees Back
    }

    @Override protected void onServiceConnected() { running = true; }
    @Override public boolean onUnbind(android.content.Intent i) { running = false; learn = null; return super.onUnbind(i); }
    @Override public void onAccessibilityEvent(AccessibilityEvent e) { }
    @Override public void onInterrupt() { }
}
