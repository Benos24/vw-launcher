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
    private boolean added, parked, covered;
    private final Rect at = new Rect();
    private final boolean named;   // Android gives the service the name of the windows of the service only
    private int asked;
    private static final java.util.ArrayList<Sheet> UNNAMED = new java.util.ArrayList<>();

    /** Is it one of our own pages that is there? Without a name, the service sees it as a window of the unit. */
    static boolean mine(Rect r) {
        for (Sheet s : UNNAMED) if (s.at.equals(r) && !s.parked && !s.covered && s.view.isShown()) return true;
        return false;
    }

    /**
     * overBar: above the unit's own status bar too. Android 13 forces that bar on as long as a free window (the map) is visible,
     * whatever the home screen asks: covering it is the only way to stay full screen. Needs the accessibility service.
     */
    Sheet(MainActivity a, View view, boolean overBar) {
        this.view = view;
        named = overBar;
        wm = overBar ? HomeService.windows() : a.getSystemService(WindowManager.class);
        view.setVisibility(View.GONE);
        if (view instanceof android.view.ViewGroup) ((android.view.ViewGroup) view).setDescendantFocusability(android.view.ViewGroup.FOCUS_BLOCK_DESCENDANTS);   // fingers only: after a key, the first button stayed lit
        lp = new WindowManager.LayoutParams(1, 1, overBar ? WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY : WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS | WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED
                        | (overBar ? WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH : 0), PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.LEFT;
        lp.setTitle("VW Launcher");
        if (android.os.Build.VERSION.SDK_INT >= 30) lp.setFitInsetsTypes(0);   // screen coordinates, bar or no bar
    }

    private static final java.util.ArrayList<Sheet> ALL = new java.util.ArrayList<>();
    /** The windows that are ready beside the screen. */
    static void beside(java.util.Collection<View> to) { for (Sheet s : ALL) if (s.parked || s.covered || s.view.getVisibility() != View.VISIBLE) to.add(s.view.getRootView()); }

    int height() { return at.height(); }

    /** Same place on screen as the pages. */
    void place(Rect r) {
        if (added && at.equals(r)) return;
        at.set(r);
        apply();
    }

    private void apply() {
        lp.x = parked || covered ? at.right + at.width() : at.left;
        lp.y = at.top;
        lp.width = at.width();
        lp.height = at.height();
        try { if (added) wm.updateViewLayout(view, lp); else { wm.addView(view, lp); added = true; ALL.add(this); if (!named) UNNAMED.add(this); } }
        catch (Exception ignored) { }   // "over other apps" taken back meanwhile: the next rebuild uses the plain pages
    }

    private void park(boolean on) {
        if (parked == on) return;
        if (!on) Ui.restNow();
        parked = on;
        if (!added) return;
        apply();
        if (!on) view.postDelayed(view::invalidate, 40);   // Android lights the shadows from where the window was: drawn once more in its place, else they stay beside the covers
    }

    private void visible(boolean on) { if (on && view.getVisibility() != View.VISIBLE) Ui.restNow(); view.setVisibility(on ? View.VISIBLE : View.GONE); }

    /** The reversing camera is on screen: no window of ours over it, whatever is asked meanwhile. Put beside the screen, still drawn: it is back at once. */
    void cover(boolean c) {
        if (covered == c) return;
        if (!c) Ui.restNow();
        covered = c;
        if (!added) return;
        apply();
        if (!c) view.postDelayed(view::invalidate, 40);
    }

    void show(boolean on) { asked++; park(false); visible(on); }

    /** From beside the screen, once what it now has to say is drawn: moved at once, it showed for one picture what it said last time. */
    void showDrawn() {
        Ui.restNow();
        int n = ++asked;
        if (!parked || !added || android.os.Build.VERSION.SDK_INT < 29 || !view.isAttachedToWindow()) { show(true); return; }
        Runnable here = () -> { if (n == asked) show(true); };
        view.getViewTreeObserver().registerFrameCommitCallback(() -> Ui.UI.post(here));
        view.invalidate();
        view.postDelayed(here, 60);   // whatever happens
    }

    /** Drawn and ready, but beside the screen: showing it later only moves a window, instead of creating and drawing one in mid-swipe. */
    void standBy() { asked++; park(true); visible(true); }

    /** Over the windows that came after it. */
    void raise() {
        if (!added) return;
        try { wm.removeViewImmediate(view); wm.addView(view, lp); } catch (Exception ignored) { added = false; ALL.remove(this); UNNAMED.remove(this); }
    }

    void remove() {
        if (!added) return;
        added = false;
        asked++;
        ALL.remove(this);
        UNNAMED.remove(this);
        try { wm.removeViewImmediate(view); } catch (Exception ignored) { }
    }
}
