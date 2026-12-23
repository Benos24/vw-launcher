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
    private boolean added, parked, on, covered;
    private final Rect at = new Rect();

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
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS | WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED
                        | (overBar ? WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH : 0), PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.LEFT;
        lp.setTitle("VW Launcher");
        if (android.os.Build.VERSION.SDK_INT >= 30) lp.setFitInsetsTypes(0);   // screen coordinates, bar or no bar
    }

    /** Only there to be seen: the finger reaches what lies under. */
    Sheet untouchable() { lp.flags |= WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE; return this; }

    /** Same place on screen as the pages. */
    void place(Rect r) {
        if (added && at.equals(r)) return;
        at.set(r);
        apply();
    }

    private void apply() {
        lp.x = parked ? at.right + at.width() : at.left;
        lp.y = at.top;
        lp.width = at.width();
        lp.height = at.height();
        try { if (added) wm.updateViewLayout(view, lp); else { wm.addView(view, lp); added = true; } }
        catch (Exception ignored) { }   // "over other apps" taken back meanwhile: the next rebuild uses the plain pages
    }

    private void park(boolean on) {
        if (parked == on) return;
        parked = on;
        if (added) apply();
    }

    private void visible(boolean on) { this.on = on; view.setVisibility(on && !covered ? View.VISIBLE : View.GONE); }

    /** The reversing camera is on screen: no window of ours over it, whatever is asked meanwhile. */
    void cover(boolean c) { covered = c; visible(on); }

    void show(boolean on) { park(false); visible(on); }

    /** Drawn and ready, but beside the screen: showing it later only moves a window, instead of creating and drawing one in mid-swipe. */
    void standBy() { park(true); visible(true); }

    /** Lets a window of the unit that lies under this one show through (its volume panel), null = whole again. Screen coordinates. */
    void hole(Rect r) {
        if (r == null) { view.setForeground(null); return; }
        Rect in = new Rect(r);
        in.offset(-at.left, -at.top);
        android.graphics.Paint clear = new android.graphics.Paint();
        clear.setXfermode(new android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.CLEAR));
        view.setForeground(new android.graphics.drawable.Drawable() {
            @Override public void draw(android.graphics.Canvas c) { c.drawRect(in, clear); }
            @Override public void setAlpha(int a) { }
            @Override public void setColorFilter(android.graphics.ColorFilter f) { }
            @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
        });
    }

    void remove() {
        if (!added) return;
        added = false;
        try { wm.removeViewImmediate(view); } catch (Exception ignored) { }
    }
}
