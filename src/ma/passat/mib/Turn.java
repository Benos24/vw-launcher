package ma.passat.mib;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;

/**
 * Day to night without a jerk: the screen as it was, map included, is laid over everything; the colours change once, unseen, under it; then it fades.
 * Only one picture moves, by the graphics chip alone. Painting every view again at each step of the fade is what jerked (30 December 2026).
 * The map app takes about a second to follow (seen in the car, 31 December 2026: the screen had changed long before it). Its place then fades, with all the rest,
 * to the same picture in the colours it is about to have, and that one melts into the real map as soon as it has changed.
 * The window exists only during the change and lets the fingers through.
 */
final class Turn {
    private static final int WAIT = 220, FADE = 260, MELT = 220, MOST = 2600;
    private static final int THROUGH = 234;          // of 255: the little of the real map that shows through tells when it has changed
    private static Turn now;
    private static long shotAt;

    private WindowManager wm;
    private Cover v;
    private Bitmap b;
    private final boolean day;
    private Rect map;                                // place of the map that is going to change, null = none
    private final Runnable late, off = this::end;
    private final Runnable plain;
    private final java.util.function.BooleanSupplier bare;   // true: the map is on the screen with nothing over it
    private boolean decided, changed, melting;
    private long changedAt;

    /** change: the new colours, in one go. Without a picture (service off, Android refuses, slow unit) it is done at once: seen in the car, waiting for one took over a second (31 December 2026). */
    static void run(boolean day, Rect map, java.util.function.BooleanSupplier bare, Runnable change) {
        stop();
        if (slow()) { mapDay = null; change.run(); return; }
        now = new Turn(day, map, bare, change);
    }

    private static long took;      // ms Android needs for a picture on this unit, lately
    private static int asks, plains;
    static void pictureCame() { if (now != null && now.changed) return; long t = SystemClock.elapsedRealtime() - shotAt; took = took == 0 ? t : (took * 2 + t) / 3; }
    private static boolean slow() { asks++; if (took <= 180) return false; plains++; took -= 10; return true; }   // tried again after a while: it may have been a busy moment
    static String report() {
        return "Nuit / jour : photo de l'écran en " + took + " ms, " + asks + " passages dont " + plains + " sans fondu\nCarte : " + (mapTimes.isEmpty() ? "pas encore suivie" : "suit en " + mapTimes + " ms") + (stuck == 0 ? "" : ", n'a pas suivi " + stuck + " fois");
    }

    private static final java.util.ArrayDeque<Long> mapTimes = new java.util.ArrayDeque<>();
    private static int left;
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

    private Turn(boolean day, Rect map, java.util.function.BooleanSupplier bare, Runnable change) {
        this.day = day;
        if (map != null && stuck >= 2) { if (++left < 6) map = null; else { left = 0; stuck = 1; } }   // tried again now and then: its setting may have changed
        if (mapDay != null && mapDay == day) map = null;                                               // it has these colours already
        this.map = map;
        this.bare = bare;
        plain = change;
        late = () -> { if (!decided) { end(); plains++; if (!changed) { changed = true; plain.run(); } } };
        long wait = Math.max(0, shotAt + 350 - SystemClock.elapsedRealtime());   // Android 13 refuses two pictures within a third of a second, and the home screen takes one now and then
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
        if (map != null && !map.intersect(0, 0, p.getWidth(), p.getHeight())) map = null;
        if (map != null) v.tint(day);
        boolean[] once = {false};
        Runnable covered = () -> {
            if (once[0] || now != this) return;
            once[0] = true;
            changed = true;
            changedAt = SystemClock.elapsedRealtime();
            change.run();
            // the one heavy picture is drawn under the old one; the fade starts after it
            v.postDelayed(() -> {
                if (now != this) return;
                android.animation.ValueAnimator a = android.animation.ValueAnimator.ofFloat(1, 0).setDuration(FADE);
                a.addUpdateListener(x -> { if (v != null) { v.old = (float) x.getAnimatedValue(); v.invalidate(); } });
                a.addListener(new android.animation.AnimatorListenerAdapter() { @Override public void onAnimationEnd(android.animation.Animator x) { if (now != Turn.this) return; if (map == null) end(); else measure(); } });
                a.start();
            }, 50);
        };
        v.getViewTreeObserver().registerFrameCommitCallback(() -> Ui.UI.postDelayed(covered, 20));
        Ui.UI.postDelayed(covered, 120);        // whatever happens
        Ui.UI.postDelayed(off, map == null ? 2500 : MOST + 1500);
    }

    // ---------------------------------------------------------------- the map

    /** How bright our own map really is on average: what shows through is told from it, a small error there would hide it. */
    private void measure() {
        float[] line = v.line;
        Bitmap p = b;
        behind.execute(() -> {
            float[] c = null;
            try { c = read(p, map, line); } catch (Exception ignored) { }   // over already
            float[] f = c;
            Ui.UI.post(() -> { if (now != this) return; if (f == null) { end(); return; } v.was = bright(f); v.will = f[4]; watch(); });
        });
    }

    /** Has the real map, seen through ours, changed? Asked again until it has. */
    private void watch() {
        if (now != this || melting) return;
        long since = SystemClock.elapsedRealtime() - changedAt;
        if (since > MOST) { stuck++; mapDay = !day; melt(); return; }
        long wait = shotAt + 350 - SystemClock.elapsedRealtime();
        if (wait > 0) { Ui.UI.postDelayed(this::watch, wait); return; }
        HomeService.picture(p -> {
            if (p == null) { if (now == this) Ui.UI.postDelayed(this::watch, 200); return; }
            if (now != this || melting) { p.recycle(); return; }
            look(p, map, this::judge);
        });
    }

    private void judge(float[] s) {
        if (now != this || melting) return;
        float a = THROUGH / 255f, seen = s == null ? 0 : bright(s), under = (seen - a * v.will) / (1 - a);
        if (s != null && Math.abs(under - v.will) < Math.abs(under - v.was)) {
            stuck = 0;
            mapDay = day;
            mapTimes.add(SystemClock.elapsedRealtime() - changedAt);
            if (mapTimes.size() > 4) mapTimes.remove();
            melt();
        } else Ui.UI.postDelayed(this::watch, 60);
    }

    private void melt() {
        melting = true;
        android.animation.ValueAnimator a = android.animation.ValueAnimator.ofFloat(1, 0).setDuration(MELT);
        a.addUpdateListener(x -> { if (v != null) { v.next = (float) x.getAnimatedValue(); v.invalidate(); } });
        a.addListener(new android.animation.AnimatorListenerAdapter() { @Override public void onAnimationEnd(android.animation.Animator x) { if (now != Turn.this) return; end(); if (stuck == 0) Ui.UI.postDelayed(() -> learn(day, map, bare), 900); } });
        a.start();
    }

    private static final java.util.concurrent.ExecutorService behind = java.util.concurrent.Executors.newSingleThreadExecutor();

    /** The same, away from the screen: reading a picture back takes long. The picture is given up. */
    private static void look(Bitmap p, Rect part, java.util.function.Consumer<float[]> then) {
        behind.execute(() -> {
            float[] c = null;
            try { c = read(p, part, null); } catch (Exception ignored) { }
            p.recycle();
            float[] f = c;
            Ui.UI.post(() -> then.accept(f));
        });
    }

    /** Red, green, blue on average, 0 to 255, then the spread of the brightness, then its average once changed by that line: 48 x 32 points of that part. */
    private static float[] read(Bitmap p, Rect part, float[] line) {
        Bitmap cut = Bitmap.createBitmap(p, part.left, part.top, part.width(), part.height()), soft = cut.copy(Bitmap.Config.ARGB_8888, false);
        if (cut != p) cut.recycle();
        double r = 0, g = 0, b = 0, q = 0, k = 0;
        int w = 48, h = 32, n = w * h;
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            int c = soft.getPixel((2 * x + 1) * soft.getWidth() / (2 * w), (2 * y + 1) * soft.getHeight() / (2 * h));
            r += c >> 16 & 255; g += c >> 8 & 255; b += c & 255;
            double l = .3 * (c >> 16 & 255) + .59 * (c >> 8 & 255) + .11 * (c & 255);
            q += l * l;
            if (line != null) k += .3 * in(line[0] * (c >> 16 & 255) + line[1]) + .59 * in(line[0] * (c >> 8 & 255) + line[2]) + .11 * in(line[0] * (c & 255) + line[3]);
        }
        soft.recycle();
        r /= n; g /= n; b /= n;
        double m = .3 * r + .59 * g + .11 * b;
        return new float[]{(float) r, (float) g, (float) b, (float) Math.sqrt(Math.max(0, q / n - m * m)), (float) (k / n)};
    }

    private static float in(float v) { return Math.max(0, Math.min(255, v)); }

    private static float bright(float[] c) { return .3f * c[0] + .59f * c[1] + .11f * c[2]; }

    // The colours of the map, by day and by night: guessed from the film of 23 December 2026, then learnt from the real one after each change.
    private static float[] colours(boolean day) {
        float[] c = day ? new float[]{232, 236, 238, 18} : new float[]{40, 50, 78, 20};
        try {
            String[] s = HomeService.here().getSharedPreferences("turn", 0).getString(day ? "day" : "night", "").split(" ");
            if (s.length == 4) { float[] l = new float[4]; for (int i = 0; i < 4; i++) l[i] = Float.parseFloat(s[i]); if (day == bright(l) > 128) c = l; }
        } catch (Exception ignored) { }
        return c;
    }

    private static void learn(boolean day, Rect map, java.util.function.BooleanSupplier bare) {
        if (now != null || !bare.getAsBoolean() || shotAt + 350 > SystemClock.elapsedRealtime()) return;
        HomeService.picture(p -> {
            if (p == null) return;
            if (now == null && bare.getAsBoolean() && new Rect(0, 0, p.getWidth(), p.getHeight()).contains(map)) {
                look(p, map, c -> { if (c != null && day == bright(c) > 128) HomeService.here().getSharedPreferences("turn", 0).edit().putString(day ? "day" : "night", c[0] + " " + c[1] + " " + c[2] + " " + c[3]).apply(); });
            } else p.recycle();
        });
    }

    /** The picture of the screen: all of it as it was, going; over the map, below that, the same map in its next colours. */
    private final class Cover extends View {
        private final Bitmap p;
        private final Paint pen = new Paint(), tint = new Paint();
        float old = 1, next = 1;      // how much is left of each
        float[] line;
        float was, will;              // brightness of the map before, and of ours

        Cover(android.content.Context c, Bitmap p) { super(c); this.p = p; }
        @Override public boolean hasOverlappingRendering() { return false; }

        void tint(boolean day) {
            float[] s = colours(!day), to = colours(day);
            float gain = Math.max(.5f, Math.min(1.6f, to[3] / Math.max(4, s[3])));
            line = new float[]{gain, to[0] - gain * s[0], to[1] - gain * s[1], to[2] - gain * s[2]};
            tint.setColorFilter(new ColorMatrixColorFilter(new ColorMatrix(new float[]{gain, 0, 0, 0, line[1], 0, gain, 0, 0, line[2], 0, 0, gain, 0, line[3], 0, 0, 0, 1, 0})));
        }

        @Override protected void onDraw(Canvas c) {
            if (map != null && next > 0 && old < 1) { tint.setAlpha(Math.round(THROUGH * next)); c.drawBitmap(p, map, map, tint); }
            if (old > 0) { pen.setAlpha(Math.round(255 * old)); c.drawBitmap(p, 0, 0, pen); }
        }
    }

    private void end() {
        if (now == this) now = null;
        Ui.UI.removeCallbacks(late);
        Ui.UI.removeCallbacks(off);
        if (v == null ? !decided : map != null && !melting) mapDay = null;      // nobody saw the map change
        decided = true;
        if (v == null) return;
        try { wm.removeViewImmediate(v); } catch (Exception ignored) { }
        v = null;
        b.recycle();
    }
}
