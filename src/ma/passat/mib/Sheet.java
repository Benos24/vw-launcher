package ma.passat.mib;

import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;

/**
 * A part of the home screen (car page, apps menu) in a window of its own, above the nav window. The nav app therefore never
 * has to go behind and come back: it stays in its tile, alive, and the page slides over it.
 * The view is the root of the window: GONE means no window at all on screen, so touches reach the map again.
 */
final class Sheet {
    private final WindowManager wm;
    private final View view;
    private final WindowManager.LayoutParams lp;
    private boolean added;

    /**
     * overBar: above the unit's own status bar too. Android 13 forces that bar on as long as a free window (the map) is visible,
     * whatever the home screen asks: covering it is the only way to stay full screen. Needs the accessibility service.
     */
    Sheet(MainActivity a, View view, boolean overBar) {
        this.view = view;
        wm = overBar ? HomeService.windows() : a.getSystemService(WindowManager.class);
        view.setVisibility(View.GONE);
        lp = new WindowManager.LayoutParams(1, 1, overBar ? WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY : WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS | WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED, PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.LEFT;
        lp.setTitle("VW Launcher");
        if (android.os.Build.VERSION.SDK_INT >= 30) lp.setFitInsetsTypes(0);   // screen coordinates, bar or no bar
    }

    /** Same place on screen as the pages. */
    void place(Rect r) {
        if (added && lp.x == r.left && lp.y == r.top && lp.width == r.width() && lp.height == r.height()) return;
        lp.x = r.left;
        lp.y = r.top;
        lp.width = r.width();
        lp.height = r.height();
        try { if (added) wm.updateViewLayout(view, lp); else { wm.addView(view, lp); added = true; } }
        catch (Exception ignored) { }   // "over other apps" taken back meanwhile: the next rebuild uses the plain pages
    }

    void show(boolean on) { view.setVisibility(on ? View.VISIBLE : View.GONE); }

    void remove() {
        if (!added) return;
        added = false;
        try { wm.removeViewImmediate(view); } catch (Exception ignored) { }
    }
}
