package ma.passat.mib;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.animation.AnimationUtils;

/**
 * Page of the « Performance » button, over the home pages: engine, then off-road. Mockup: _maquette/jauges/v7 (p.js).
 * Engine: four figures for three gauges. A gauge slid up or down takes the one that is missing, which is always in the first tile: a plain exchange, never the same twice.
 */
final class Performance extends Dials {
    interface Host {
        boolean open();
        /** 0 = this page, 1 = the home page with the car, under the finger. */
        void homeAt(float q);
        void home();
        void gauges(String order);
    }

    static final String ORDER = "0123";                      // preference perf_gauges: three gauges, then the tile
    private static final int[] OFF = {CAP, SLOPE, ALT}, PLACES = {235, 640, 1045};
    private static final int CY = 322, FAR = 372, TOP = 152, BOTTOM = 534;

    Host host;
    int shownPage = -1;                                      // settings: one page, not moving
    private final int[] order = {NM, G, HP, RPM};
    private int page;                                        // 0 engine, 1 off-road
    private final Slide pages = new Slide(11);               // -1 home, 0 engine, 1 off-road
    private final Slide[] swap = {new Slide(12), new Slide(12), new Slide(12)};

    Performance(Context x, Drive drive) {
        super(x, drive);
        if (drive == null) {
            System.arraycopy(new float[]{235, .12f, 87, 2150, 135, 5, 486}, 0, at, 0, 7);
            return;
        }
        setContentDescription("Performance");
        // the time from 0 to 100 is rubbed out by a long press on its tile
        press = new GestureDetector(x, new GestureDetector.SimpleOnGestureListener() {
            @Override public void onLongPress(MotionEvent e) {
                if (moved != null || page != 0 || !pages.still() || y(e) < 541 || y(e) > 621 || x(e) < 336 || x(e) > 630) return;
                drive.hundred.clear();
                Ui.toast(getContext(), "Temps effacé");
            }
        });
    }

    void order(String s) {
        int seen = 0;
        for (int i = 0; i < s.length(); i++) if (s.charAt(i) >= '0' && s.charAt(i) <= '3') seen |= 1 << s.charAt(i) - '0';
        if (s.length() != 4 || seen != 15) s = ORDER;
        for (int i = 0; i < 4; i++) order[i] = s.charAt(i) - '0';
    }

    // ---------------------------------------------------------------- finger

    private GestureDetector press;
    private Slide moved;                                     // what the finger holds
    private boolean mine;                                    // this finger may still take something
    private float x0, y0, p0;
    private int finger, under;

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (drive == null || e.getActionMasked() == MotionEvent.ACTION_DOWN && !host.open()) return false;
        press.onTouchEvent(e);
        // the page itself moves under the finger: places are those on the screen
        float x = e.getRawX() / scale(), y = e.getRawY() / scale();
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                if (moved != null) drop(false);
                x0 = x; y0 = y; mine = true; finger = e.getPointerId(0);
                under = -1;
                for (int i = 0; i < 3; i++) if (Math.abs(x(e) - PLACES[i]) < 170 && y(e) > 154 && y(e) < BOTTOM) under = i;
                break;
            case MotionEvent.ACTION_MOVE:
                if (e.getPointerId(0) == finger) drag(x - x0, y - y0, x, y);
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (moved == null && mine && e.getActionMasked() == MotionEvent.ACTION_UP) {
                    if (Math.hypot(x - x0, y - y0) >= 24) flick(x - x0, y - y0);   // too quick to send any move
                    else { int i = tabAt(x(e), y(e)); if (i >= 0) tap(i); }
                }
                if (moved != null && e.getActionMasked() == MotionEvent.ACTION_UP && e.getPointerId(0) == finger) drag(x - x0, y - y0, x, y);   // a quick one may be over before its next move
                if (moved != null) drop(e.getActionMasked() == MotionEvent.ACTION_UP);
                mine = false;
                break;
        }
        return true;
    }

    private void drag(float dx, float dy, float x, float y) {
        if (!mine) return;
        if (moved == null) {
            if (Math.hypot(dx, dy) < 12) return;
            if (Math.abs(dy) > Math.abs(dx)) {
                if (page != 0 || under < 0 || pages.p > .02f || pages.p < -.02f) { mine = false; return; }
                for (int i = 0; i < 3; i++) if (!swap[i].still()) settle(i);   // one at a time: there is only one figure left over
                moved = swap[under];
            } else moved = pages;
            moved.take();
            p0 = moved.p;
            if (dx * dx + dy * dy < 40 * 40) { x0 = x; y0 = y; return; }   // starts from here, without a jump; a quick one has already gone far
        }
        if (moved != pages) moved.p = Math.max(-1, Math.min(1, -dy / FAR));
        else {
            float q = p0 - dx / 1280 * 1.15f;
            pages.p = Math.max(-1, q > 1 ? 1 + (q - 1) * .25f : q);
        }
    }

    private void drop(boolean thrown) {
        Slide s = moved;
        moved = null;
        float to = thrown ? s.thrown() : s.p;
        if (s != pages) { s.drop(Math.abs(to) > .18f ? to > 0 ? 1 : -1 : 0); return; }
        int was = page;
        go(to > was + .15f ? Math.min(1, was + 1) : to < was - .15f ? was - 1 : was);
    }

    private void flick(float dx, float dy) {
        if (Math.abs(dx) >= Math.abs(dy)) { go(dx < 0 ? 1 : page - 1); return; }
        if (page != 0 || under < 0 || pages.p != 0) return;
        for (int i = 0; i < 3; i++) if (!swap[i].still()) settle(i);
        swap[under].to = dy < 0 ? 1 : -1;
    }

    private void go(int to) { page = Math.max(0, to); pages.drop(to); }
    private void tap(int to) { page = to; pages.to = to; }

    /** The gauge and the tile have exchanged their figures. */
    private void settle(int i) {
        Slide s = swap[i];
        boolean change = s.to != 0;
        s.set(0);
        if (!change) return;
        int k = order[i];
        order[i] = order[3];
        order[3] = k;
        StringBuilder b = new StringBuilder();
        for (int o : order) b.append(o);
        host.gauges(b.toString());
    }

    /** Opened: always on the engine. */
    /** Page to show at once: the home screen was drawn again under it. */
    void at(int p) { page = p; pages.set(p); }
    int page() { return page; }
    void first() { page = 0; pages.set(0); toHome = 0; moved = null; mine = false; for (int i = 0; i < 3; i++) if (!swap[i].still()) settle(i); }

    // ---------------------------------------------------------------- figures

    private static float heading = Float.NaN, height = Float.NaN;   // from the GPS
    private static long heightAt;
    static void heading(float deg) { heading = deg; }
    static void height(float metres) { height = metres; heightAt = SystemClock.elapsedRealtime(); }

    private static final float[] SLOW = {.18f, .12f, .18f, .08f, .3f, .7f, .6f};   // seconds each needle takes to follow
    private boolean running;
    private float toHome;                                    // last place told to the home screen
    private long drawnAt, readAt, slowAt;
    private String hundred = "--", mean = "--", score = "--", speed = "--", up = "--", down = "--", top = "--";
    private boolean timing;
    private final String[] slow = {"--", "--", "--", "--"};

    void run(boolean on) {
        if (on == running) return;
        running = on;
        removeCallbacks(tick);
        if (!on) return;
        now();
        postOnAnimation(tick);
    }

    private float rose = 1;
    /** It comes up with its needles down: they rise once it is in place. */
    void rise() { rose = grown = 0; }

    /** Everything as it is at this moment. */
    void now() {
        aim(1000);
        drawnAt = AnimationUtils.currentAnimationTimeMillis();
        readAt = slowAt = 0;
        read();
        invalidate();
    }

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            postOnAnimation(this);
            long now = AnimationUtils.currentAnimationTimeMillis();
            float s = Math.max(0, now - drawnAt) / 1000f;
            drawnAt = now;
            boolean change = busy | aim(s) | read();
            if (rose < 1) { rose = Math.min(1, rose + Math.min(s, .05f) / .7f); grown = soft(rose, 0, 1); change = true; }
            if (pages.step(s)) change = true;
            float q = Math.max(0, -pages.p);
            if (q != toHome) host.homeAt(toHome = q);   // compared with what was said last: the finger may have moved it since
            if (pages.still() && pages.p < 0) { host.home(); return; }
            for (int i = 0; i < 3; i++) if (swap[i].step(s)) { change = true; if (swap[i].still() && swap[i].to != 0) settle(i); }
            if (change) invalidate();
        }
    };

    private boolean aim(float s) {
        long now = SystemClock.elapsedRealtime();
        Drive d = drive;
        boolean change = false;
        for (int i = 0; i < 7; i++) {
            float to = i == NM ? d.nm(now) : i == G ? d.g(now) : i == HP ? d.hp(now) : i == RPM ? d.rpmNow(now) : i == CAP ? heading : i == SLOPE ? d.slope(now) : now - heightAt < 30_000 ? Math.round(height) : Float.NaN;   // whole metres: the last drum comes to rest on a digit
            float was = at[i];
            if (Float.isNaN(to) || Float.isNaN(was)) at[i] = to;
            else {
                float gap = to - was;
                if (i == CAP) gap = ((gap + 540) % 360 + 360) % 360 - 180;
                float near = i == G || i == SLOPE ? .002f : i == RPM ? 2 : .05f;
                at[i] = Math.abs(gap) < near ? to : was + gap * (1 - (float) Math.exp(-s / SLOW[i]));
            }
            change |= Float.compare(was, at[i]) != 0;
        }
        return change;
    }

    private boolean read() {
        long now = SystemClock.elapsedRealtime();
        if (now - readAt < 100) return false;
        readAt = now;
        String was = said();
        Drive d = drive;
        hundred = n(d.hundred.value(now), 1);
        timing = d.hundred.running(now);
        mean = n(d.mean(now), 1);
        score = d.score(now) < 0 ? "--" : "" + d.score(now);
        if (now - slowAt >= 300) {
            slowAt = now;
            speed = n(d.speedNow(now), 0);
            up = n(d.climbed(now), 0);
            down = n(d.descended(now), 0);
            top = n(sea(d.highest(now)), 0);
            for (int i = 0; i < 4; i++) slow[i] = i == G ? n(Math.abs(at[G]) < .005f ? 0 : at[G], 2) : shown(i);
        }
        return !said().equals(was);
    }

    private String said() { return hundred + timing + mean + score + speed + up + down + top + slow[0] + slow[1] + slow[2] + slow[3]; }

    /** From the altitude of the GPS to the one above the sea. */
    static float sea(float metres) { return metres - MainActivity.geoid; }

    // ---------------------------------------------------------------- drawing

    @Override void paint(float k) {
        busy = false;
        if (drive == null) sample();
        float q = Math.max(0, shownPage < 0 ? pages.p : shownPage);
        floor(2, k, 1);
        boolean moving = false;
        c.save();
        c.clipRect(-left(), TOP, getWidth() / k - left(), BOTTOM);
        if (q < 1) for (int i = 0; i < 3; i++) {
            float s = swap[i].p, dx = -q * 1280, sign = Math.signum(s);
            if (s != 0) { moving = true; gauge(order[3], i, dx, (sign - s) * FAR); }
            gauge(order[i], i, dx, -s * FAR);
        }
        if (q > 0) for (int i = 0; i < 3; i++) gauge(OFF[i], i, (1 - q) * 1280, 0);
        if (moving) edges(k);
        if (q < 1 && drive != null) for (int i = 0; i < 3; i++) arrows(i, -q * 1280);
        c.restore();
        // tiles stay, their contents follow
        float[] x = {24, 336, 648, 960};
        for (float v : x) raised(v, 541, 294, 80, 14, 6, false, colour(SKY));
        float one = 1 - soft(q, .05f, .5f), two = soft(q, .5f, .95f), out = -10 * soft(q, .05f, .5f);
        if (one > 0) {
            int s = -1;
            for (int i = 0; i < 3; i++) if (swap[i].p != 0) s = i;
            float w = s < 0 ? 0 : Math.abs(swap[s].p), a = soft(w, .08f, .52f), b = soft(w, .48f, .92f);
            fourth(order[3], one * (1 - a), out - 10 * a);
            if (s >= 0) fourth(order[s], one * b, out + 10 * (1 - b));
            tile(1, R.drawable.mo_chrono, "0 à 100 km/h", hundred, "s", VIOLET, one, out, timing);
            tile(2, R.drawable.mo_perf, "Vitesse moyenne", mean, "km/h", CYAN, one, out, false);
            tile(3, R.drawable.mo_leaf, "Note de conduite", score, "sur 100", GREEN, one, out, false);
        }
        if (two > 0) {
            float in = 10 * (1 - two);
            tile(0, R.drawable.mo_perf, "Vitesse", speed, "km/h", CYAN, two, in, false);
            tile(1, R.drawable.mo_rise, "Montée du trajet", up, "m", ORANGE, two, in, false);
            tile(2, R.drawable.mo_fall, "Descente du trajet", down, "m", SKY, two, in, false);
            tile(3, R.drawable.mo_peak, "Point le plus haut", top, "m", GREEN, two, in, false);
        }
        tabs(new String[]{"Moteur", "Off-road"}, new int[]{R.drawable.mo_engine, R.drawable.mo_mount}, new float[]{28, 28}, q);
    }

    private void gauge(int kind, int place, float dx, float dy) {
        float x = PLACES[place] + dx;
        if (dx != 0 && (x < -150 - left() || x > 1430 + left())) return;   // out of sight
        veil = 1 - .8f * soft(Math.abs(dy) / FAR, .05f, .85f);
        dial(kind, x, CY + dy, size(place));
        pen(21, 600);
        centred(NAMES[kind], x, CY + dy + 177 + 7.4f, mix(INK));
        veil = 1;
    }

    /** This gauge can be changed. Always as far from its rim, whatever its size; hidden while it moves. */
    private void arrows(int i, float dx) {
        float x = PLACES[i] + dx, w = Math.abs(swap[i].p), on = 1 - soft(Math.min(w, 1 - w), .01f, .12f);
        if (on <= 0) return;
        veil = on;
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(3.2f);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        dye(Ui.blend(0xFFAEBBC4, 0xFF4A5D69));
        for (int z = -1; z < 2; z += 2) {
            float y = CY + z * (size(i) + 11);
            path.rewind();
            path.moveTo(x - 14, y);
            path.lineTo(x, y + z * 8);
            path.lineTo(x + 14, y);
            c.drawPath(path, p);
        }
        p.setStrokeCap(Paint.Cap.BUTT);
        p.setStrokeJoin(Paint.Join.MITER);
        p.setStyle(Paint.Style.FILL);
        veil = 1;
    }

    private void fourth(int kind, float strong, float dy) {
        int[] icons = {R.drawable.mo_torque, R.drawable.mo_accel, R.drawable.mo_power, R.drawable.mo_engine};
        tile(0, icons[kind], NAMES[kind], slow[kind], new String[]{"Nm", "g", "ch", "tr/min"}[kind], new int[][]{CYAN, SKY, ORANGE, VIOLET}[kind], strong, dy, false);
    }

    private void tile(int i, int icon, String name, String figure, String unit, int[] own, float strong, float dy, boolean runs) {
        if (strong <= .004f) return;
        float x = 24 + 312 * i;
        veil = strong;
        glyph(icon, x + 58, 581 + dy, 42, runs ? mix(blue) : style == COLOURS ? mix(own) : mix(INK));
        pen(17, 600); centred(name, x + 188, 567 + dy, mix(INK));
        if (runs) figure(figure, unit, 28, 17, x + 188, 605 + dy, mix(blue));   // a stopwatch does not roll
        else turning(name, figure, unit, 28, 17, x + 188, 605 + dy, mix(INK));
        veil = 1;
    }

    // the gauges that move melt into the page at the top and at the bottom of their strip, instead of being cut
    private Bitmap above, below;
    private String edgesFor = "";

    private void edges(float k) {
        String key = getWidth() + "x" + getHeight() + ":" + Ui.light + Ui.chosen();
        if (Ui.light != 0 && Ui.light != 1 && above == null) return;
        if (!key.equals(edgesFor) && (Ui.light == 0 || Ui.light == 1)) {
            edgesFor = key;
            if (Ui.light < 1 && PICTURES.get(FLOORS[2]) == null) edgesFor = "";   // not read yet: made again next time
            above = strip(k, TOP, 34, true);
            below = strip(k, BOTTOM - 18, 18, false);
        }
        dye(Ui.WHITE);
        r.set(-left(), TOP, getWidth() / k - left(), TOP + above.getHeight() / k);
        c.drawBitmap(above, null, r, p);
        r.set(-left(), BOTTOM - 18, getWidth() / k - left(), BOTTOM - 18 + below.getHeight() / k);
        c.drawBitmap(below, null, r, p);
    }

    private Bitmap strip(float k, float y, float h, boolean up) {
        int w = getWidth(), high = (int) Math.ceil(h * k);
        Bitmap b = Bitmap.createBitmap(w, high, Bitmap.Config.ARGB_8888);
        Canvas was = c;
        c = new Canvas(b);
        c.translate(0, -(y - top0()) * k);
        if (getBackground() != null) getBackground().draw(c);
        c.scale(k, k);
        c.translate(left(), top());
        floor(2, k, 1);
        Paint m = new Paint();
        m.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
        m.setShader(new LinearGradient(0, y, 0, y + h, up ? 0xFF000000 : 0, up ? 0 : 0xFF000000, Shader.TileMode.CLAMP));
        c.drawRect(-left() - 1, y - 2, w / k + 1, y + h + 2, m);
        c = was;
        return b;
    }

    private float top0() { return -top(); }

    private void sample() {
        hundred = "10,4"; mean = "54,2"; score = "82"; speed = "87"; up = "120"; down = "45"; top = "512";
        for (int i = 0; i < 4; i++) slow[i] = shown(i);
    }

    // ---------------------------------------------------------------- ahead of time

    /** The still part of each gauge, one at a time while nothing else is going on: the page then opens at once. */
    void warm() {
        if (drive == null || getWidth() == 0) return;
        warmed = 0;
        android.os.Looper.myQueue().addIdleHandler(() -> {
            if (!isAttachedToWindow() || warmed >= 9 || Ui.light != 0 && Ui.light != 1) return false;
            int n = warmed++;
            if (n < 4) face(n, size(0)); else if (n < 7) face(OFF[n - 4], size(n - 4));
            else if (look == SPORT) { if (n == 7) for (int i = 0; i < 2; i++) face(i, size(1)); else for (int i = 2; i < 4; i++) face(i, size(1)); }
            return true;
        });
    }
    private int warmed;

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) { super.onSizeChanged(w, h, ow, oh); if (drive != null) postDelayed(this::warm, 2500); }
}
