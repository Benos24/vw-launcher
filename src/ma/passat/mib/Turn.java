package ma.passat.mib;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;

/**
 * Day to night in one single move, map included. At the tap the screen as it was is laid over everything, and a ring runs round the button: it has been heard.
 * Under it the pages take their new colours and the map app follows, about half a second later. As soon as the real map has changed, the picture fades,
 * all of it at once: nothing is ever seen half way, nor in colours that are not its own (asked on 31 December 2026, after a map painted by us was refused).
 * Only one picture moves, by the graphics chip alone. The window exists only during the change and lets the fingers through.
 */
final class Turn {
    private static final int WAIT = 220, FADE = 320, MOST = 1600, APART = 340;   // Android 13 refuses two pictures within a third of a second
    private static final int THROUGH = 246;          // of 255: the little of the real map that shows through tells when it has changed; not seen by eye
    private static final int SOONEST = 380, LATEST = 1200;
    private static Turn now;
    private static long shotAt;

    private WindowManager wm;
    private Cover v;
    private Bitmap b;
    private final boolean day;
    private Rect map;                                // place of the map that is going to change, null = none
    private final Rect button;                       // place of the button, null = no ring
    private final int accent;
    private final Runnable late, off = this::end;
    private final Runnable plain;
    private final long askedAt = SystemClock.elapsedRealtime();
    private boolean decided, changed, fading;
    private int looks;                               // pictures taken to see the map change
    private float was = -1;                          // brightness of the map before

    /** change: the new colours, in one go. Without a picture (service off, Android refuses, slow unit) it is done at once: seen in the car, waiting for one took over a second (31 December 2026). */
    static void run(boolean day, Rect map, Rect button, int accent, Runnable change) {
        stop();
        if (slow()) { mapDay = null; change.run(); return; }
        now = new Turn(day, map, button, accent, change);
    }

    private static long took;      // ms Android needs for a picture on this unit, lately
    private static int asks, plains;
    static void pictureCame() { if (now != null && now.changed) return; long t = SystemClock.elapsedRealtime() - shotAt; took = took == 0 ? t : (took * 2 + t) / 3; }
    private static boolean slow() { asks++; if (took <= 180) return false; plains++; took -= 10; return true; }   // tried again after a while: it may have been a busy moment
    static String report() {
        return "Nuit / jour : photo de l'écran en " + took + " ms, " + asks + " passages dont " + plains + " sans fondu" + (cut == 0 ? "" : ", " + cut + " coupés par un doigt")
                + "\nCarte : " + (mapTimes.isEmpty() ? "pas encore suivie" : "a suivi en " + mapTimes + " ms, regardée à " + aim() + " ms") + (stuck == 0 ? "" : ", n'a pas suivi " + stuck + " fois");
    }

    private static final java.util.ArrayDeque<Long> mapTimes = new java.util.ArrayDeque<>();
    private static int left, cut;
    private static Boolean mapDay;                   // colours the map had when it was last looked at
    private static int stuck;                        // times in a row the map kept its colours (its own setting may be fixed): then it is left alone

    /** The colours have changed without us: what the map shows is not known any more. */
    static void unseen() { mapDay = null; }

    static boolean on() { return now != null; }

    /** The camera, another page of the unit, a finger (the pages may move), the volume, a warning: nothing of the past may stay over the screen. */
    static void stop() {
        Turn t = now;
        if (t == null) return;
        t.end();
        if (!t.changed) { t.changed = true; t.plain.run(); }   // stopped before its colours came: the tap counts all the same
    }

    // The map can only be looked at every third of a second: the first look is aimed right after the moment it usually changes, learnt on this unit.
    private static int aim;
    private static android.content.SharedPreferences kept() { return HomeService.here().getSharedPreferences("turn", 0); }
    private static int aim() {
        if (aim == 0) try { aim = kept().getInt("aim", 620); } catch (Exception e) { return 620; }
        return aim;
    }
    /** Seen at the first look: perhaps a little sooner next time. Missed: clearly later, a miss costs a third of a second. */
    private static int hits;
    private static void learn(boolean first) {
        hits = first ? hits + 1 : 0;
        aim = Math.max(SOONEST, Math.min(LATEST, aim() + (first ? hits > 3 ? -20 : -6 : 70)));
        try { kept().edit().putInt("aim", aim).apply(); } catch (Exception ignored) { }
    }

    private Turn(boolean day, Rect map, Rect button, int accent, Runnable change) {
        this.day = day;
        this.button = button;
        this.accent = accent;
        if (map != null && stuck >= 2) { if (++left < 6) map = null; else { left = 0; stuck = 1; } }   // tried again now and then: its setting may have changed
        if (mapDay != null && mapDay == day) map = null;                                               // it has these colours already
        this.map = map;
        plain = change;
        late = () -> { if (!decided) { end(); plains++; if (!changed) { changed = true; plain.run(); } } };
        long wait = Math.max(0, shotAt + APART - SystemClock.elapsedRealtime());   // the home screen takes a picture now and then
        Ui.UI.postDelayed(late, wait + WAIT);
        Ui.UI.postDelayed(() -> { if (!decided) HomeService.picture(p -> shot(p, change)); }, wait);
    }

    static void pictureTaken() { shotAt = SystemClock.elapsedRealtime(); }

    private void shot(Bitmap p, Runnable change) {
        if (decided || p == null) { if (p != null) p.recycle(); late.run(); return; }
        try {
            wm = HomeService.windows();
            v = new Cover(HomeService.here(), p);
            WindowManager.LayoutParams lp = new WindowManager.LayoutParams(p.getWidth(), p.getHeight(), WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE | WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                            | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS | WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED, PixelFormat.TRANSLUCENT);
            lp.gravity = Gravity.TOP | Gravity.LEFT;
            lp.setTitle("VW Launcher");
            lp.setFitInsetsTypes(0);
            wm.addView(v, lp);
        } catch (Exception e) { v = null; p.recycle(); late.run(); return; }
        b = p;
        decided = true;
        Ui.UI.removeCallbacks(late);
        if (map != null && !map.intersect(0, 0, p.getWidth(), p.getHeight())) map = null;
        boolean[] once = {false};
        Runnable covered = () -> {
            if (once[0] || now != this) return;
            once[0] = true;
            changed = true;
            change.run();
            v.run();
            // the one heavy picture is drawn under the old one; the fade starts after it
            if (map == null) v.postDelayed(this::fade, 50); else measure();
        };
        v.getViewTreeObserver().registerFrameCommitCallback(() -> Ui.UI.postDelayed(covered, 20));
        Ui.UI.postDelayed(covered, 120);        // whatever happens
        Ui.UI.postDelayed(off, map == null ? 2500 : MOST + 1500);
    }

    /** Everything at once, from what it was to what it is. */
    private void fade() {
        if (now != this || fading) return;
        fading = true;
        v.animate().alpha(0).setDuration(FADE).setInterpolator(new android.view.animation.AccelerateDecelerateInterpolator()).withEndAction(() -> { if (now == this) end(); }).start();
    }

    // ---------------------------------------------------------------- the map

    private void measure() {
        Bitmap p = b;
        behind.execute(() -> {
            float l = -1;
            try { l = bright(p, map); } catch (Exception ignored) { }   // over already
            float f = l;
            Ui.UI.post(() -> { if (now != this) return; was = f; if (f < 0) fade(); else watch(); });
        });
    }

    /** Has the real map, seen through its picture, changed? Asked again until it has. */
    private void watch() {
        if (now != this || fading) return;
        long t = SystemClock.elapsedRealtime();
        if (t - askedAt > MOST) { stuck++; mapDay = !day; fade(); return; }
        long wait = Math.max(shotAt + APART, askedAt + aim()) - t;
        if (wait > 0) { Ui.UI.postDelayed(this::watch, wait); return; }
        HomeService.picture(p -> {
            if (now != this || fading) { if (p != null) p.recycle(); return; }
            if (p == null) { Ui.UI.postDelayed(this::watch, 60); return; }
            looks++;
            behind.execute(() -> {
                float l = -1;
                try { l = bright(p, map); } catch (Exception ignored) { }
                p.recycle();
                float f = l;
                Ui.UI.post(() -> judge(f));
            });
        });
    }

    private void judge(float seen) {
        if (now != this || fading) return;
        float a = THROUGH / 255f, moved = (seen - a * was) / (1 - a) - was;   // a map by day and the same by night are some 180 apart
        if (seen < 0 || (day ? moved : -moved) < 70) { watch(); return; }
        stuck = 0;
        mapDay = day;
        mapTimes.add(SystemClock.elapsedRealtime() - askedAt);
        if (mapTimes.size() > 6) mapTimes.remove();
        learn(looks == 1);
        fade();
    }

    private static final java.util.concurrent.ExecutorService behind = java.util.concurrent.Executors.newSingleThreadExecutor();

    /** Brightness of that part on average, 0 to 255: 64 x 40 points. Away from the screen: reading a picture back takes long. */
    private static float bright(Bitmap p, Rect part) {
        Bitmap at = Bitmap.createBitmap(p, part.left, part.top, part.width(), part.height()), soft = at.copy(Bitmap.Config.ARGB_8888, false);
        if (at != p) at.recycle();
        double q = 0;
        int w = 64, h = 40;
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            int c = soft.getPixel((2 * x + 1) * soft.getWidth() / (2 * w), (2 * y + 1) * soft.getHeight() / (2 * h));
            q += .3 * (c >> 16 & 255) + .59 * (c >> 8 & 255) + .11 * (c & 255);
        }
        soft.recycle();
        return (float) (q / (w * h));
    }

    /** The screen as it was, and the ring that runs round the button until the change. */
    private final class Cover extends View {
        private final Bitmap p;
        private final Paint pen = new Paint(), line = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF ring = new RectF();
        private long from;

        Cover(android.content.Context c, Bitmap p) {
            super(c);
            this.p = p;
            line.setStyle(Paint.Style.STROKE);
            line.setStrokeCap(Paint.Cap.ROUND);
            line.setColor(accent);
        }
        @Override public boolean hasOverlappingRendering() { return false; }

        void run() { from = SystemClock.uptimeMillis(); invalidate(); }

        /** Any finger elsewhere: the pages may move under it. On the button, it is only someone in a hurry. */
        @Override public boolean onTouchEvent(MotionEvent e) {
            if (e.getActionMasked() == MotionEvent.ACTION_OUTSIDE && now == Turn.this && !(button != null && button.contains((int) e.getRawX(), (int) e.getRawY()))) { cut++; Ui.UI.post(() -> { if (now == Turn.this) Turn.stop(); }); }
            return false;
        }

        @Override protected void onDraw(Canvas c) {
            if (map == null) c.drawBitmap(p, 0, 0, null);
            else {
                c.save();
                c.clipOutRect(map);
                c.drawBitmap(p, 0, 0, null);
                c.restore();
                pen.setAlpha(THROUGH);
                c.drawBitmap(p, map, map, pen);
            }
            if (map == null || button == null || from == 0) return;
            float t = (SystemClock.uptimeMillis() - from) / (float) Math.max(300, aim()), done = 1 - (float) Math.exp(-2.6f * t), r = button.height() * .37f, w = button.height() / 26f;
            ring.set(button.exactCenterX() - r, button.exactCenterY() - r, button.exactCenterX() + r, button.exactCenterY() + r);
            line.setAlpha(Math.round(255 * Math.min(1, t * 6)));
            line.setStrokeWidth(w);
            c.drawArc(ring, -90, 360 * done, false, line);
            if (!fading) postInvalidateOnAnimation();
        }
    }

    private void end() {
        if (now == this) now = null;
        Ui.restSoon();
        Ui.UI.removeCallbacks(late);
        Ui.UI.removeCallbacks(off);
        if (v == null ? !decided : map != null && !fading) mapDay = null;      // nobody saw the map change
        decided = true;
        if (v == null) return;
        v.animate().cancel();
        try { wm.removeViewImmediate(v); } catch (Exception ignored) { }
        v = null;
        b.recycle();
    }
}
