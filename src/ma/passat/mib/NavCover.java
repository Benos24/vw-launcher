package ma.passat.mib;

import android.graphics.Canvas;
import android.graphics.Picture;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;

/**
 * A picture of the home screen drawn above everything while the pages slide. The nav window belongs to Android: it cannot
 * slide with the page and takes a moment to go behind. It is moved under this picture, so the driver only sees a clean swipe.
 */
final class NavCover {
    private final MainActivity a;
    private final WindowManager wm;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final Runnable drop = this::remove;
    private View view, root;
    private View[] pages;
    private Picture frame;
    private Picture[] shots;
    private final Rect area = new Rect();   // where the pages are, inside root

    NavCover(MainActivity a) { this.a = a; wm = a.getSystemService(WindowManager.class); }

    /** root: whole home screen; pages: the views sliding inside the pager. No-op without the "over other apps" permission. */
    void show(View root, View pager, View[] pages) {
        ui.removeCallbacks(drop);
        if (view != null) { dropAfter(3000); return; }
        if (root.getWidth() == 0 || !Settings.canDrawOverlays(a)) return;
        this.root = root;
        this.pages = pages;
        int[] r = new int[2], p = new int[2];
        root.getLocationOnScreen(r);
        pager.getLocationOnScreen(p);
        area.set(0, 0, pager.getWidth(), pager.getHeight());
        area.offset(p[0] - r[0], p[1] - r[1]);
        try {
            shots = new Picture[pages.length];
            for (int i = 0; i < pages.length; i++) shots[i] = shoot(pages[i]);
            frame = shoot(root);
            View v = new View(a) {
                @Override protected void onDraw(Canvas c) {
                    c.drawPicture(frame);
                    c.save();
                    c.clipRect(area);
                    c.drawColor(0xFF000000);
                    for (int i = 0; i < shots.length; i++) {
                        c.save();
                        c.translate(area.left + NavCover.this.pages[i].getTranslationX(), area.top);
                        c.drawPicture(shots[i]);
                        c.restore();
                    }
                    c.restore();
                }
            };
            v.setSystemUiVisibility(root.getSystemUiVisibility());   // the system bars stay as the home screen wants them
            WindowManager.LayoutParams lp = new WindowManager.LayoutParams(root.getWidth(), root.getHeight(), WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                            | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS | WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED, PixelFormat.OPAQUE);
            lp.gravity = Gravity.TOP | Gravity.LEFT;
            lp.x = r[0];
            lp.y = r[1];
            wm.addView(v, lp);
            view = v;
        } catch (Exception e) { view = null; shots = null; frame = null; }   // no picture: the window is simply hidden the plain way
        dropAfter(3000);   // whatever happens, never left on screen
    }

    boolean on() { return view != null; }

    /** Records the drawing orders only (a few ms); the graphics chip replays them. A bitmap copy would stall the swipe. */
    private static Picture shoot(View v) {
        Picture p = new Picture();
        v.draw(p.beginRecording(v.getWidth(), v.getHeight()));
        p.endRecording();
        return p;
    }

    /** The pages moved. */
    void moved() { if (view != null) view.invalidate(); }

    /** The bars around the pages changed (small clock hidden, mini player shown). */
    void refresh() {
        if (view == null) return;
        frame = shoot(root);
        view.invalidate();
    }

    void dropAfter(long ms) { ui.removeCallbacks(drop); if (view != null) ui.postDelayed(drop, ms); }

    void remove() {
        ui.removeCallbacks(drop);
        if (view == null) return;
        try { wm.removeViewImmediate(view); } catch (Exception ignored) { }
        view = null;
        shots = null;
        frame = null;
    }
}
