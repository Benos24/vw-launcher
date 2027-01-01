package ma.passat.mib;

import android.content.Context;
import android.graphics.Paint;
import android.os.SystemClock;
import android.view.GestureDetector;
import android.view.MotionEvent;

/** Third page of the home screen: the car and its figures, on two tabs. Positions of the mockups (_maquette/moniteur), tabs of _maquette/jauges/v7. */
class Monitor extends Board {
    static final int DRIVING = 0, STATE = 1;                 // tabs

    private static int tab;                                  // kept when the screen is rebuilt
    Runnable onService;                                      // long press on the « Service » tile
    Runnable onTrip;                                         // touched: the trip and its average
    private static final float SERVICE_Y = 215;
    Runnable onState;                                        // the « État » tab comes on screen: the car has to be asked
    int shownTab = -1;                                       // the settings show one tab, whatever the page is on
    private final Slide slide = new Slide(10);
    private final Kept[] kept = {new Kept(), new Kept()};    // both pages, while one takes the place of the other

    Monitor(Context x, Drive drive) {
        super(x, drive);
        slide.set(tab);
        if (drive == null) return;
        setContentDescription("Conduite et statut de la voiture");
        GestureDetector g = new GestureDetector(x, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onDown(MotionEvent e) { return true; }
            @Override public void onLongPress(MotionEvent e) { if (onService != null) { performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS); onService.run(); } }
            @Override public boolean onSingleTapUp(MotionEvent e) {
                int i = tabAt(x(e), y(e));
                if (i < 0 || i == tab) return true;
                fresh();
                if (slide.still()) { for (Kept k : kept) k.old(); open[i] = 0; }
                slide.to = tab = i;
                if (tab == STATE && onState != null) onState.run();
                return true;
            }
        });
        g.setOnDoubleTapListener(null);   // two tabs touched quickly are two taps: Android took them for a double tap and lost the second
        setOnTouchListener((v, e) -> {
            // only there: elsewhere a slow moment would turn a tap into a long press, and lose it
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) g.setIsLongpressEnabled(tab == STATE && slide.still() && x(e) > 24 && x(e) < 224 && Math.abs(y(e) - SERVICE_Y) < 50);
            return g.onTouchEvent(e);
        });
    }

    // ---------------------------------------------------------------- finger: the home pages own the swipe (HomePager) and lend it when there is a tab on that side

    private float from;

    /** dx: which way the finger goes. False: no tab there, the page itself moves. */
    boolean take(float dx) {
        if (drive == null || (dx < 0 ? tab == STATE : tab == DRIVING)) return false;
        fresh();
        if (slide.still()) { for (Kept k : kept) k.old(); open[1 - tab] = 0; }
        slide.take();
        from = slide.p;
        return true;
    }

    /** q: part of the screen the finger has gone over since it took the tab. */
    void drag(float q) { if (slide.held) { slide.p = Math.max(0, Math.min(1, from - q * 1.15f)); invalidate(); } }

    /** fling: 1 thrown to the left, -1 to the right, 0 let go. */
    void drop(int fling) {
        if (!slide.held) return;
        int was = tab;
        float gone = slide.p - tab;
        tab = fling != 0 ? fling > 0 ? STATE : DRIVING : Math.abs(gone) > .15f ? 1 - tab : tab;
        slide.drop(tab);
        if (running && tab != was && tab == STATE && onState != null) onState.run();
    }

    // ---------------------------------------------------------------- figures

    String rpm, speed, gear, range, instant, average, trip, fuel, volts, service;
    int belt, washer, brake;
    boolean fuelBad, voltsBad, beltBad, soon, late;
    // figures that run: rpm, speed, gear, range, fuel used. Where they are (at), where they go (aim); the rings and the digits both show "at"
    private static final float[] FULL = {Drive.MAX_RPM, 240, 6, 1100, 20};
    final float[] aim = new float[5], at = new float[5];
    private long readAt;

    boolean running;

    /** On screen: looks at every picture of the screen (60 a second) whether the car has said something, and draws only then. */
    void run(boolean on) {
        if (on == running) return;
        running = on;
        if (!on) drop(0);   // the camera, or an app, under the finger
        removeCallbacks(tick);
        if (on) { fresh(); if (slide.still()) open[tab] = 0; postOnAnimation(tick); if (tab == STATE && onState != null) onState.run(); }
    }

    /** Goes on moving while the page slides; otherwise it is one still picture. */
    boolean lively() { return false; }

    /** About to come down: true figures, nothing drawn yet around them; the rest starts once it is there (run). */
    void rise() { fresh(); if (slide.still()) open[tab] = 0; }

    void fresh() { readAt = 0; long now = SystemClock.elapsedRealtime(); aim(now); System.arraycopy(aim, 0, at, 0, at.length); read(now); invalidate(); }

    private long shownAt, newsAt;
    private int news = -1;
    private float gap = 100;                                 // ms between two messages of the car

    static boolean under;                                    // a window of ours hides the whole page

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            postOnAnimation(this);
            if (under) return;
            if (frame(SystemClock.elapsedRealtime())) invalidate();
        }
    };

    /** One picture of the screen later. True when there is something to draw. */
    boolean frame(long now) {
            if (drive.news != news) {
                if (now - newsAt < 1500) gap += (now - newsAt - gap) * .2f;
                news = drive.news;
                newsAt = now;
                readAt = 0;   // a new gear is shown on the very next picture
            }
            aim(now);
            boolean said = read(now), moved = said | slide.step((now - shownAt) / 1000f);
            if (said && slide.held) for (Kept k : kept) k.old();   // a finger may stay there: the figures go on
            // between two messages the car goes on: the aim moves too (Drive.ahead), and the figures only have to soften what the next message sets right
            float step = 1 - (float) Math.exp(-Math.min(100, now - shownAt) / Math.max(25, Math.min(70, gap * .35f)));
            int seen = slide.p < .5f ? DRIVING : STATE;
            if (open[seen] < 1) { open[seen] = Math.min(1, open[seen] + Math.min(50, now - shownAt) / 750f); moved = true; }
            if (now < busy) moved = true;
            shownAt = now;
            for (int i = 0; i < at.length; i++) {
                float d = aim[i] - at[i];
                if (d == 0) continue;
                at[i] = Math.abs(d) < .002f * FULL[i] ? aim[i] : at[i] + d * step;
                moved = true;
            }
            return moved;
    }

    /** Where the rings have to go. */
    private void aim(long now) {
        Drive d = drive;
        aim[0] = or0(d.rpmNow(now));
        aim[1] = or0(d.speedNow(now));
        aim[2] = d.gear(now);
        aim[3] = Math.max(0, d.range(now));
        aim[4] = or0(d.instant(now));
    }

    /** How much of its ring a figure fills. */
    private float ring(int i) { return Math.max(0, Math.min(1, at[i] / FULL[i])); }
    /** The running figure when the car has given one. */
    private float run(float said, int i) { return Float.isNaN(said) ? said : at[i]; }

    /** True when something to draw has changed. */
    private boolean read(long now) {
        if (drive == null) {
            if (rpm != null) return false;
            rpm = "2 150"; speed = "87"; gear = "5"; range = "650"; instant = "10,6"; average = "6,4"; trip = "36";
            fuel = "42 litres"; volts = "14,1 volts"; service = "5 430 km";
            belt = brake = 1;
            float[] a = {2150, 87, 5, 650, 10.6f};
            System.arraycopy(a, 0, at, 0, a.length);
            return true;
        }
        Drive d = drive;
        if (now - readAt < 90) return false;   // ten times a second: faster, nobody can read a figure
        readAt = now;
        String was = said();
        float r = run(d.rpm(now), 0), v = run(d.speed(now), 1), i = run(d.instant(now), 4);
        int k = d.range(now), l = d.litres(now), e = d.gear(now);
        rpm = Float.isNaN(r) ? "--" : thousands(Math.round(r / 10) * 10);
        speed = n(v, 0);
        gear = e == 0 ? "--" : "" + e;
        range = k < 0 ? "--" : thousands(k);
        instant = n(i, 1);
        average = n(d.tripAverage(), 1);
        trip = n(d.trip(), 1);
        fuel = l < 0 ? "--" : l + (l < 2 ? " litre" : " litres");
        volts = Float.isNaN(d.volts(now)) ? "--" : n(d.volts(now), 1) + " volts";
        service = d.service.known() ? thousands(Math.max(0, d.service.left())) + " km" : "À régler";
        soon = d.service.soon(); late = d.service.now();
        belt = d.belt(now); washer = d.washer(now); brake = d.brake(now);
        fuelBad = d.fuelAlert(now); voltsBad = d.batteryAlert(now); beltBad = d.beltAlert(now);
        return !said().equals(was);
    }

    private String said() {
        return rpm + speed + gear + range + instant + average + trip + fuel + volts + service
                + belt + washer + brake + fuelBad + voltsBad + beltBad + soon + late;
    }
    // ---------------------------------------------------------------- drawing

    @Override void paint(float k) {
        if (rpm == null) read(SystemClock.elapsedRealtime());
        float at = shownTab < 0 ? slide.p : shownTab;
        for (int i = 0; i < 2; i++) floor(i, k, i == 0 ? 1 - at : at);
        // each page glides in one piece, one fades while the other comes
        if (at == 0) driving(); else if (at == 1) state();
        else {
            kept[0].draw(Math.round(open[0] * 1000), -at * 120, 1 - soft(at, .15f, .85f), this::driving);
            kept[1].draw(Math.round(open[1] * 1000), (1 - at) * 120, soft(at, .15f, .9f), this::state);
        }
        tabs(new String[]{"Conduite", "Statut"}, new int[]{R.drawable.mo_wheel, R.drawable.mo_state}, new float[]{26, 30}, at);
    }

    // ---------------------------------------------------------------- what moves: the figures say the truth at once, the rest comes to them

    private final float[] open = {1, 1};                     // each page, 0 = it has just come up
    private long busy;                                       // something is moving until then
    private static final android.graphics.PathMeasure MEASURE = new android.graphics.PathMeasure();
    private final android.graphics.Path piece = new android.graphics.Path();

    /** A word or a figure that has just changed: what it said before, since when. */
    private static final class Turn { String now, was; boolean bad, wasBad, warn; long at = -9999; }
    private final Turn[] turns = {new Turn(), new Turn(), new Turn(), new Turn(), new Turn(), new Turn(), new Turn()};

    /** Ms since it changed. */
    private long since(int i, String s, boolean bad, boolean words) {
        Turn t = turns[i];
        long n = SystemClock.elapsedRealtime();
        if (drive == null) return 9999;
        if (t.now == null) { t.now = t.was = s; t.bad = t.wasBad = bad; }
        if (!s.equals(t.now) || bad != t.bad) {
            boolean tell = i != 2 && (words || bad != t.bad) && !t.now.equals("--");
            t.was = t.now; t.wasBad = t.bad; t.warn = bad && !t.bad; t.now = s; t.bad = bad;
            t.at = tell ? n : -9999;
            if (tell) busy = Math.max(busy, n + 1400);
        }
        return n - t.at;
    }

    /** Soft light on the floor under the car, without which a shadow would not show: the colour chosen at night, white by day. */
    private void ground(float x, float y, float rx, float ry) {
        float n = (1 - Ui.light) * veil, d = Ui.light * veil;
        int a = Ui.air(Ui.chosen());
        if (n > 0) Stage.light(c, x, y, rx, ry, n, new int[]{a, a, a}, new float[]{.34f, .16f, 0}, new float[]{0, .55f, 1});
        if (d > 0) Stage.light(c, x, y, rx, ry, d, new int[]{0xFFFFFF, 0xFFFFFF, 0xFFFFFF}, new float[]{.5f, .22f, 0}, new float[]{0, .55f, 1});
    }

    private void driving() {
        float o = drive == null ? 1 : open[0], up = soft(o, .1f, 1);
        long g = since(6, gear, false, true);
        int[] a = colour(ORANGE), b = colour(GREEN), d = colour(VIOLET), e = colour(CYAN);
        ground(640, 575, 440, 62);
        picture(R.drawable.mo_ombre_f, 295 - 60 * .9287f, 300 + 180 * .9277f, 863 * .9287f, 220 * .9277f, Ui.blend(255, 185) / 255f);
        picture(R.drawable.mo_face, 295, 300, 690, 295, 1);
        card(24, 225, R.drawable.mo_range, "Autonomie", range, "km", null, ring(3) * up, a);
        card(24, 540, R.drawable.mo_drop, "Conso \u2248", instant, "l/100", "moyenne " + average, ring(4) * up, b);
        card(1044, 225, R.drawable.mo_gear, "Rapport", gear, "sur 6", null, ring(2) * up, d);
        card(1044, 540, R.drawable.mo_engine, "Régime", rpm, "tr/min", null, ring(0) * up, e);
        link(236, 225, 347, 409, false, a, o, 0);
        link(130, 494, 307, 440, true, b, o, 0);
        link(1044, 225, 862, 392, false, d, o, g < 450 ? g / 450f : 0);
        link(1150, 494, 972, 440, true, e, o, 0);
        raised(598, 172, 84, 84, 42, 5, false, null);
        ring(640, 214, 38, 5, ring(1) * up, colour(SKY));
        pen(29, 700); even(true); centred(speed, 640, 217, mix(INK)); even(false);
        pen(14, 700); centred("km/h", 640, 237.5f, mix(INK));
    }

    private void state() {
        quiet = true;   // frames and signs: never the red or the yellow of an alert because it is the colour chosen
        ground(636, 480, 480, 150);
        picture(R.drawable.mo_ombre_t, 203, 176, 866, 500, Ui.blend(255, 160) / 255f);
        picture(R.drawable.mo_top, 263, 196, 746, 421, 1);
        String b = belt < 0 ? "--" : belt == 1 ? "Attachée" : "Détachée", w = washer < 0 ? "--" : washer == 1 ? "Correct" : "À remplir", h = brake < 0 ? "--" : brake == 1 ? "Desserré" : "Serré";
        boolean dry = washer == 0;
        int l = 24, d = 1056;
        int[] p = brake < 0 ? null : brake == 0 ? GREEN : RED;   // handbrake: its sign alone, green when on, red when off
        line(0, d, 385, R.drawable.mo_belt, "Ceinture", b, beltBad, GREEN);
        line(1, l, 385, R.drawable.mo_fuel, "Carburant", fuel, fuelBad, GREEN);
        red = late;
        line(2, l, SERVICE_Y, R.drawable.mo_service, "Service", service, soon, VIOLET);
        red = false;
        line(3, l, 555, R.drawable.mo_battery, "Batterie", volts, voltsBad, GREEN);
        line(4, d, 555, R.drawable.mo_washer, "Lave-glace", w, dry, GREEN);
        line(5, d, 215, R.drawable.mo_brake, "Frein à main", h, false, GREEN, p);
        mark(0, 1, 636, 330, R.drawable.mo_belt, 31, beltBad, belt < 0 ? INK : null);   // nothing said yet: neither good nor bad
        mark(5, 2, 626, 541, R.drawable.mo_brake, 27.5f, false, p == null ? INK : p);
        mark(3, 3, 876, 321, R.drawable.mo_battery, 26, voltsBad, volts.equals("--") ? INK : null);
        mark(4, 4, 890, 435, R.drawable.mo_washer, 25.5f, dry, washer < 0 ? INK : null);
        mark(1, 0, 381, 468, R.drawable.mo_fuel, 29, fuelBad, fuel.equals("--") ? INK : null);
        quiet = false;
    }

    /** Tile of the driving tab: ring, name, figure, and a second line when there is one. All of it in the middle of the tile. */
    private void card(float x, float cy, int icon, String name, String figure, String unit, String more, float q, int[] col) {
        boolean two = more != null, longer = two || figure.length() > 4 || icon == R.drawable.mo_engine;
        boolean engine = icon == R.drawable.mo_engine;   // the longest: four digits and "tr/min"
        float size = engine ? 25 : longer ? 27 : 33, small = engine ? 12 : longer ? 13 : 15;
        pen(16, 600);
        float w = Math.max(p.measureText(name), wide(figure, unit, size, small));
        if (two) { pen(15, 600); w = Math.max(w, p.measureText("moyenne 8,8")); }
        if (engine) w = wide("8 888", unit, size, small);   // under or over 1000, the rest stays where it is
        float left = x + (212 - 54 - 18 - w) / 2, mid = left + 54 + 18 + w / 2;
        raised(x, cy - 46, 212, 92, 14, 6, false, col);
        ring(left + 27, cy, 25, 4, q, col);
        glyph(icon, left + 27, cy, 30, style == COLOURS ? mix(col) : mix(INK));
        pen(16, 600); centred(name, mid, two ? cy - 18 : longer ? cy - 8.5f : cy - 11.6f, mix(INK));
        float base = two ? cy + 9.8f : longer ? cy + 19.4f : cy + 21.6f;
        long g = icon == R.drawable.mo_gear && drive != null ? SystemClock.elapsedRealtime() - turns[6].at : 9999;
        if (g < 170 && figure.length() == 1 && turns[6].was.length() == 1) {
            float e = soft(g / 170f, 0, 1), way = figure.compareTo(turns[6].was) > 0 ? 1 : -1, all = wide(figure, unit, size, small), v = veil;
            pen(size, 700); even(true);
            float wide = p.measureText(figure);
            veil = v * (1 - e); write(turns[6].was, mid - all / 2, base - way * 20 * e, mix(INK));
            veil = v * e; write(figure, mid - all / 2, base + way * 20 * (1 - e), mix(INK));
            veil = v; even(false);
            pen(small, 700); write(unit, mid - all / 2 + wide + 5, base, mix(INK));
        } else figure(figure, unit, size, small, mid, base, mix(INK));
        if (two) { pen(15, 600); centred(more, mid, cy + 29.8f, mix(INK)); }
    }

    private void line(int i, float x, float cy, int icon, String name, String figure, boolean bad, int[] own) { line(i, x, cy, icon, name, figure, bad, own, null); }

    /** sign: colour of the icon alone. */
    private void line(int i, float x, float cy, int icon, String name, String figure, boolean bad, int[] own, int[] sign) {
        long t = since(i, figure, bad, i == 0 || i > 3);
        if (t >= 260) { tile(x, cy, icon, name, figure, bad, own, sign); return; }
        // the new one comes over the old one: never an empty tile
        float v = veil;
        tile(x, cy, icon, name, turns[i].was, turns[i].wasBad, own, sign);
        veil = v * soft(t / 260f, 0, 1);
        tile(x, cy, icon, name, figure, bad, own, sign);
        veil = v;
    }

    private void tile(float x, float cy, int icon, String name, String figure, boolean bad, int[] own, int[] sign) {
        raised(x, cy - 46, 200, 92, 14, 6, bad, own);
        int col = bad ? mix(alert()) : sign != null ? mix(sign) : style == COLOURS ? mix(figure.equals("--") ? INK : own) : mix(INK);
        pen(16, 600);
        float n = p.measureText(name);
        pen(22, 700);
        float[] in = ink(icon);
        float g = (in[1] - in[0]) * 40, most = 200 - 24 - 16 - g, f = p.measureText(figure), size = f > most ? 22 * most / f : 22, w = Math.max(n, Math.min(f, most)), left = x + (200 - g - 16 - w) / 2, mid = left + g + 16 + w / 2;
        icon(icon, left, cy, 40, col);
        pen(16, 600); centred(name, mid, cy - 8.2f, mix(INK));
        pen(size, 700); centred(figure, mid, cy + 19, bad ? mix(alert()) : mix(INK));
    }

    private void mark(int i, int turn, float x, float y, int icon, float size, boolean bad, int[] sign) {
        float o = drive == null ? 1 : open[1], q = soft(o, turn * .13f, turn * .13f + .45f), v = veil;
        long t = drive == null ? 9999 : SystemClock.elapsedRealtime() - turns[i].at;
        if (q <= 0) return;
        int[] tint = bad ? EDGE : sign != null && sign != INK ? sign : fine(sign);
        // a wave when it lights up, one when its state changes, two when something is to be seen to
        if (q < 1) wave(x, y, q, tint);
        if (t < 650) wave(x, y, t / 650f, tint);
        if (turns[i].warn && t > 600 && t < 1250) wave(x, y, (t - 600) / 650f, tint);
        c.save();
        float k = (.55f + .45f * q) * (t < 300 ? 1 + .16f * (float) Math.sin(Math.PI * t / 300) : 1);
        c.scale(k, k, x, y);
        veil = v * q;
        disc(x, y, icon, size, bad, sign);
        veil = v;
        c.restore();
    }

    /** All right, or not known yet (INK). */
    private int[] fine(int[] sign) { return style != COLOURS ? calm : sign == INK ? CYAN : GREEN; }

    private void wave(float x, float y, float q, int[] col) {
        float v = veil;
        veil = v * (1 - q) * .8f;
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(3.5f - 2 * q);
        dye(mix(col));
        c.drawCircle(x, y, 22 + 26 * ease(q), p);
        p.setStyle(Paint.Style.FILL);
        veil = v;
    }

    private void disc(float x, float y, int icon, float size, boolean bad, int[] sign) {
        dye(mix(bad ? YELLOW_DISC : DISC));
        c.drawCircle(x, y, 23, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(3);
        dye(mix(bad ? EDGE : sign != null && sign != INK ? sign : fine(sign)));
        c.drawCircle(x, y, 21.5f, p);
        p.setStyle(Paint.Style.FILL);
        glyph(icon, x, y, size, bad ? mix(YELLOW) : sign != null ? mix(sign) : style == COLOURS ? mix(GREEN) : mix(INK));
    }

    /** From the edge of a tile to its point on the car, with one rounded corner. up: leaves by the top of the tile, else by its side. */
    private void link(float x0, float y0, float x, float y, boolean up, int[] col, float o, float light) {
        float h = x > x0 ? 14 : -14, v = y > y0 ? 14 : -14;
        path.rewind();
        path.moveTo(x0, y0);
        if (up) {
            path.lineTo(x0, y - v);
            path.quadTo(x0, y, x0 + h, y);
            path.lineTo(x - h * 8 / 14, y);
        } else {
            path.lineTo(x - h, y0);
            path.quadTo(x, y0, x, y0 + v);
            path.lineTo(x, y - v * 8 / 14);
        }
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2);
        dye(mix(col));
        float q = soft(o, 0, .62f), pop = soft(o, .52f, .75f);
        MEASURE.setPath(path, false);
        float all = MEASURE.getLength();
        if (q >= 1) c.drawPath(path, p);
        else if (q > 0) { piece.rewind(); MEASURE.getSegment(0, all * q, piece, true); c.drawPath(piece, p); }
        if (q > 0 && q < 1 || light > 0) {   // the head of the stroke, or the light that runs to the car on a new gear
            float at = q < 1 ? q : soft(light, 0, 1), old = veil;
            piece.rewind();
            MEASURE.getSegment(Math.max(0, all * at - 34), all * at, piece, true);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeWidth(9); veil = old * .35f; dye(mix(col)); c.drawPath(piece, p);
            p.setStrokeWidth(4); veil = old; dye(mix(INK)); c.drawPath(piece, p);
            p.setStrokeCap(Paint.Cap.BUTT); p.setStrokeWidth(2);
        }
        p.setStyle(Paint.Style.FILL);
        if (pop <= 0) return;
        c.save();
        c.scale(pop, pop, x, y);
        dye(mix(DISC));
        c.drawCircle(x, y, 8, p);
        p.setStyle(Paint.Style.STROKE);
        dye(mix(col));
        c.drawCircle(x, y, 8, p);
        p.setStyle(Paint.Style.FILL);
        dye(mix(style == COLOURS ? col : pip));
        c.drawCircle(x, y, 3.5f, p);
        c.restore();
    }
}
