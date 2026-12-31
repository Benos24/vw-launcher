package ma.passat.mib;

import android.graphics.Bitmap;
import android.graphics.PixelFormat;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;

/**
 * Day to night without a jerk: the screen as it was, map included, is laid over everything; the colours change once, unseen, under it; then it fades.
 * Only one picture moves, by the graphics chip alone. Painting every view again at each step of the fade is what jerked (30 December 2026).
 * The window exists only during the change and lets the fingers through.
 */
final class Turn {
    private static final int WAIT = 420, FADE = 340;
    private static Turn now;
    private static long shotAt;

    private WindowManager wm;
    private android.widget.ImageView v;
    private Bitmap b;
    private final Runnable late, off = this::end;
    private final Runnable plain;
    private boolean decided, changed;

    /** change: the new colours at once, returns the ms the map still needs. plain: without a picture (service off, Android refuses or is slow). */
    static void run(java.util.function.IntSupplier change, Runnable plain) {
        stop();
        now = new Turn(change, plain);
    }

    static boolean on() { return now != null; }

    /** The camera, another page of the unit, a second tap: nothing of the past may stay over the screen. */
    static void stop() {
        Turn t = now;
        if (t == null) return;
        t.end();
        if (!t.changed) { t.changed = true; t.plain.run(); }   // stopped before its colours came: the tap counts all the same
    }

    private Turn(java.util.function.IntSupplier change, Runnable plain) {
        this.plain = plain;
        late = () -> { if (!decided) { end(); if (!changed) { changed = true; plain.run(); } } };
        Ui.UI.postDelayed(late, WAIT);
        long wait = Math.max(0, shotAt + 350 - SystemClock.elapsedRealtime());   // Android 13 refuses two pictures within a third of a second
        Ui.UI.postDelayed(() -> { if (!decided) HomeService.picture(p -> shot(p, change)); }, wait);
    }

    static void pictureTaken() { shotAt = SystemClock.elapsedRealtime(); }

    private void shot(Bitmap p, java.util.function.IntSupplier change) {
        if (decided || p == null) { if (p != null) p.recycle(); late.run(); return; }
        try {
            wm = HomeService.windows();
            v = new android.widget.ImageView(HomeService.here()) { @Override public boolean hasOverlappingRendering() { return false; } };
            v.setScaleType(android.widget.ImageView.ScaleType.FIT_XY);
            v.setImageBitmap(p);
            WindowManager.LayoutParams lp = new WindowManager.LayoutParams(p.getWidth(), p.getHeight(), WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                            | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS | WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED, PixelFormat.TRANSLUCENT);
            lp.gravity = Gravity.TOP | Gravity.LEFT;
            lp.setTitle("VW Launcher");
            lp.setFitInsetsTypes(0);
            wm.addView(v, lp);
        } catch (Exception e) { v = null; p.recycle(); late.run(); return; }
        b = p;
        decided = true;
        Ui.UI.removeCallbacks(late);
        boolean[] once = {false};
        Runnable covered = () -> {
            if (once[0] || now != this) return;
            once[0] = true;
            changed = true;
            int map = change.getAsInt();
            // the one heavy picture is drawn under the old one; the fade starts after it
            v.postDelayed(() -> { if (now == this) v.animate().alpha(0).setDuration(FADE).withEndAction(off); }, Math.max(90, map));
        };
        v.getViewTreeObserver().registerFrameCommitCallback(() -> Ui.UI.postDelayed(covered, 34));
        Ui.UI.postDelayed(covered, 160);        // whatever happens
        Ui.UI.postDelayed(off, 2500);
    }

    private void end() {
        if (now == this) now = null;
        Ui.UI.removeCallbacks(late);
        Ui.UI.removeCallbacks(off);
        decided = true;
        if (v == null) return;
        v.animate().cancel();
        try { wm.removeViewImmediate(v); } catch (Exception ignored) { }
        v.setImageDrawable(null);
        v = null;
        b.recycle();
    }
}
