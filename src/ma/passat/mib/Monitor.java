package ma.passat.mib;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.AnimationUtils;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Third page of the home screen: the car and its figures, on three tabs. Drawn in one go, at the positions of the mockups (_maquette/moniteur, 1280x720),
 * so that a swipe only moves it. Without a Drive: made-up figures, for the settings.
 */
final class Monitor extends View {
    static final int DRIVING = 0, STATE = 1, POWER = 2;      // tabs
    static final int PLAIN = 0, COLOURS = 1;                 // preference mon_style
    static final int GLASS = 0, RELIEF = 1, BEVEL = 2;       // preference mon_tile

    private static final int[] FLOORS = {R.drawable.mo_floor_d, R.drawable.mo_floor_e, R.drawable.mo_floor_p};

    private static int tab;                                  // kept when the screen is rebuilt
    Runnable onState;                                        // the « État » tab comes on screen: the car has to be asked
    private final Drive drive;
    int style, tile, shownTab = -1;                          // shownTab: the settings show one tab, whatever the page is on
    boolean byDay;                                           // settings: their own mode and accent
    int accent;
    boolean near;                                            // settings: only two tiles and the front of the car, large enough to compare
    private Canvas c;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final RectF r = new RectF();
    private final Path path = new Path();

    // night, day
    private static final int[] BLUE = {0xFF1583C7, 0xFF0074B8}, INK = {Ui.WHITE, Ui.DARK}, TRACK = {0x26FFFFFF, 0x240C1A23}, DISC = {0xF207131B, 0xFFF6FAFC},
            YELLOW = {0xFFFFC233, 0xFF7A3300}, EDGE = {0xFFFFC233, 0xFFE08A00}, YELLOW_DISC = {0xF207131B, 0xFFFFD766}, PIP = {Ui.WHITE, 0xFF0074B8};
    private static final int[] CYAN = {0xFF30D0EE, 0xFF0092C4}, ORANGE = {0xFFFF9B3D, 0xFFE05A00}, GREEN = {0xFF4CD964, 0xFF00963A}, VIOLET = {0xFFB08CFF, 0xFF7A3FE0}, SKY = {0xFF5FB8FF, 0xFF0A63E0}, RED = {0xFFFF4B4B, 0xFFD3202A};

    Monitor(Context x, Drive drive) {
        super(x);
        this.drive = drive;
        Ui.live(this, o -> ((View) o).invalidate());
        if (drive == null) return;
        setContentDescription("Moniteur de performance");
        GestureDetector g = new GestureDetector(x, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onDown(MotionEvent e) { return true; }
            @Override public boolean onSingleTapUp(MotionEvent e) {
                int i = (int) Math.floor((x(e) - 340) / 200);
                if (y(e) > 156 || i < 0 || i > 2 || i == tab) return true;
                from = tab;
                tab = i;
                turnAt = AnimationUtils.currentAnimationTimeMillis();
                fresh();
                if (tab == STATE && onState != null) onState.run();
                return true;
            }
            @Override public void onLongPress(MotionEvent e) {
                if (tab != POWER || y(e) < 541 || y(e) > 627) return;
                if (x(e) < 336 || x(e) > 630 || Float.isNaN(drive.hundred.last)) return;
                drive.hundred.clear();
                Ui.toast(x, "Temps effacé");
                fresh();
            }
        });
        setOnTouchListener((v, e) -> {
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) g.setIsLongpressEnabled(tab == POWER && y(e) > 541);   // elsewhere, a slow moment would turn a tap into a long press, and lose it
            return g.onTouchEvent(e);
        });
    }

    // The mockup has its pages from 85 to 636. This one fills its own place: the unit keeps a strip for its bar, and Ui.scale shrinks with it.
    private float scale() { return near ? getWidth() / 480f : Math.min(getWidth() / 1280f, getHeight() / 551f); }
    private float x(MotionEvent e) { return e.getX() / scale() - left(); }
    private float y(MotionEvent e) { return e.getY() / scale() - top(); }
    private float left() { return near ? -800 : (getWidth() / scale() - 1280) / 2; }
    private float top() { return near ? -157 : (getHeight() / scale() - 551) / 2 - 85; }

    // ---------------------------------------------------------------- figures

    private String rpm, speed, gear, range, instant, average, hp, nm, maxHp, maxNm, maxRpm, g, hundred, mean, score, fuel, volts, km;
    private int belt, washer, brake;
    private boolean fuelBad, voltsBad, beltBad, runs1;
    // figures that run: rpm, speed, gear, range, fuel used, power, torque, g. Where they are (at), where they go (aim); the rings and the digits both show "at"
    private static final float[] FULL = {Drive.MAX_RPM, 240, 6, 1100, 20, Drive.MAX_HP, Drive.MAX_NM, 1};
    private final float[] aim = new float[8], at = new float[8];
    private long readAt;

    private boolean running;

    /** On screen: looks at every picture of the screen (60 a second) whether the car has said something, and draws only then. */
    void run(boolean on) {
        if (on == running) return;
        running = on;
        removeCallbacks(tick);
        if (on) { fresh(); postOnAnimation(tick); if (tab == STATE && onState != null) onState.run(); }
    }

    private void fresh() { readAt = 0; long now = SystemClock.elapsedRealtime(); aim(now); System.arraycopy(aim, 0, at, 0, at.length); read(now); invalidate(); }

    private long shownAt, newsAt;
    private int news = -1;
    private float gap = 100;                                 // ms between two messages of the car

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            postOnAnimation(this);
            long now = SystemClock.elapsedRealtime();
            if (drive.news != news) {
                if (now - newsAt < 1500) gap += (now - newsAt - gap) * .2f;
                news = drive.news;
                newsAt = now;
                readAt = 0;   // a new gear is shown on the very next picture
            }
            aim(now);
            boolean moved = read(now) | from >= 0;
            // between two messages the car goes on: the aim moves too (Drive.ahead), and the figures only have to soften what the next message sets right
            float step = 1 - (float) Math.exp(-Math.min(100, now - shownAt) / Math.max(25, Math.min(70, gap * .35f)));
            shownAt = now;
            for (int i = 0; i < at.length; i++) {
                float d = aim[i] - at[i];
                if (d == 0) continue;
                at[i] = Math.abs(d) < .002f * FULL[i] ? aim[i] : at[i] + d * step;
                moved = true;
            }
            if (moved) invalidate();
        }
    };

    /** Where the rings have to go. */
    private void aim(long now) {
        Drive d = drive;
        aim[0] = or0(d.rpmNow(now));
        aim[1] = or0(d.speedNow(now));
        aim[2] = d.gear(now);
        aim[3] = Math.max(0, d.range(now));
        aim[4] = or0(d.instant(now));
        aim[5] = or0(d.hp(now));
        aim[6] = or0(d.nm(now));
        aim[7] = or0(d.g(now));
    }

    private static float or0(float v) { return Float.isNaN(v) ? 0 : v; }
    /** How much of its ring a figure fills. */
    private float ring(int i) { return Math.max(0, Math.min(1, at[i] / FULL[i])); }

    private static String n(float v, int decimals) { return Float.isNaN(v) ? "--" : String.format(Locale.FRANCE, "%." + decimals + "f", v).replace("-", "\u2212"); }
    private static String thousands(int v) { return v < 1000 ? "" + v : v / 1000 + " " + String.format(Locale.ROOT, "%03d", v % 1000); }
    /** The running figure when the car has given one. */
    private float run(float said, int i) { return Float.isNaN(said) ? said : at[i]; }

    /** The running figure goes a little past the last one said by the car: the highest one is never shown below it. */
    private static float top(float max, float now) { return Float.isNaN(now) ? max : Math.max(max, now); }

    /** True when something to draw has changed. */
    private boolean read(long now) {
        if (drive == null) {
            if (rpm != null) return false;
            rpm = "2 150"; speed = "87"; gear = "5"; range = "650"; instant = "10,6"; average = "6,4"; hp = "45"; nm = "147"; maxHp = "118"; maxNm = "296"; maxRpm = "3 900"; g = "0,06";
            hundred = "10,4"; mean = "54,2"; score = "82"; fuel = "42 litres"; volts = "14,1 volts"; km = "142 380 km";
            belt = brake = 1;
            float[] a = {2150, 87, 5, 650, 10.6f, 45, 147, .06f};
            System.arraycopy(a, 0, at, 0, a.length);
            return true;
        }
        Drive d = drive;
        runs1 = d.hundred.running(now);
        if (now - readAt < 90) return false;   // ten times a second: faster, nobody can read a figure
        readAt = now;
        String was = said();
        float r = run(d.rpm(now), 0), v = run(d.speed(now), 1), i = run(d.instant(now), 4), h = run(d.hp(now), 5), t = run(d.nm(now), 6);
        int k = d.range(now), l = d.litres(now), dist = d.km(now), e = d.gear(now), s = d.score(now);
        rpm = Float.isNaN(r) ? "--" : thousands(Math.round(r / 10) * 10);
        speed = n(v, 0);
        gear = e == 0 ? "--" : "" + e;
        range = k < 0 ? "--" : thousands(k);
        instant = n(i, 1);
        average = n(d.average(), 1);
        hp = n(h, 0); nm = n(t, 0);
        maxHp = d.maxHp() < 1 ? "--" : n(top(d.maxHp(), h), 0);
        maxRpm = d.maxRpm() < 1 ? "--" : thousands(Math.round(top(d.maxRpm(), r) / 10) * 10);
        maxNm = d.maxNm() < 1 ? "--" : n(top(d.maxNm(), t), 0);
        float a = run(d.g(now), 7);
        g = n(Math.abs(a) < .005f ? 0 : a, 2);
        hundred = n(d.hundred.value(now), 1);
        mean = n(d.mean(now), 1);
        score = s < 0 ? "--" : "" + s;
        fuel = l < 0 ? "--" : l + (l < 2 ? " litre" : " litres");
        volts = Float.isNaN(d.volts(now)) ? "--" : n(d.volts(now), 1) + " volts";
        km = dist < 0 ? "--" : thousands(dist) + " km";
        belt = d.belt(now); washer = d.washer(now); brake = d.brake(now);
        fuelBad = d.fuelAlert(now); voltsBad = d.batteryAlert(now); beltBad = d.beltAlert(now);
        return !said().equals(was);
    }

    private String said() {
        return rpm + speed + gear + range + instant + average + hp + nm + maxHp + maxNm + maxRpm + g + hundred + mean + score + fuel + volts + km
                + belt + washer + brake + fuelBad + voltsBad + beltBad + runs1;
    }

    // ---------------------------------------------------------------- from one tab to another

    private static final int TURN = 760;                     // ms, all of it; the page can be read after half of that
    private int from = -1;                                   // tab being left, -1 = none
    private long turnAt;
    private float ms = TURN, fill = 1;                       // time since the tap; how much of their value the rings show
    private float leaving = 1;                               // how much is left of the page that goes
    private boolean turning;                                 // drawing the page that arrives

    private static float ease(float t) { t = 1 - Math.max(0, Math.min(1, t)); return 1 - t * t * t; }

    /** A piece of the page that arrives: its turn (0 = first), its place, how far it comes from, its size at the start. To be closed with end(). */
    private int begin(float turn, float x, float y, float w, float h, float dx, float dy, float size) {
        int n = c.save();
        veil = leaving;
        if (!turning) return n;
        float t = (ms - 70 - turn * 45) / 340, e = ease(t);
        fill = ease((ms - 130 - turn * 45) / 460);
        if (t >= 1) return n;
        if (t <= 0) { c.clipRect(0, 0, 0, 0); return n; }
        c.translate((tab > from ? dx : -dx) * (1 - e), dy * (1 - e));
        float k = size + (1 - size) * e;
        c.scale(k, k, x + w / 2, y + h / 2);
        veil = Math.min(1, t * 2);
        return n;
    }

    private void end(int n) { c.restoreToCount(n); fill = veil = 1; }

    private float veil = 1;                                  // fades what is drawn, stroke by stroke: no layer (saveLayer), for the small graphics chip of the unit

    private void dye(int col) { p.setColor(veil >= 1 ? col : col & 0xFFFFFF | Math.round((col >>> 24) * veil) << 24); }

    /** Turn of a column, 0 to 1: the side the page comes from is the last. */
    private float turn(float x) { return tab > from ? x / 1280 : 1 - x / 1280; }

    // ---------------------------------------------------------------- drawing

    private static int mix(int[] c) { return Ui.blend(c[0], c[1]); }
    private int[] colour(int[] own) { return style == COLOURS ? own : BLUE; }

    @Override protected void onDraw(Canvas canvas) {
        if (drive == null) Ui.inMode(byDay, accent, () -> paint(canvas)); else paint(canvas);   // the settings may have changed the mode, not yet the home screen
    }

    private void paint(Canvas canvas) {
        if (rpm == null) read(SystemClock.elapsedRealtime());
        c = canvas;
        float k = scale();
        if (k <= 0) return;
        c.save();
        c.scale(k, k);
        c.translate(left(), top());
        int now = shownTab < 0 ? tab : shownTab;
        if (from >= 0) ms = AnimationUtils.currentAnimationTimeMillis() - turnAt;
        if (ms >= TURN || shownTab >= 0) { from = -1; ms = TURN; }
        float slide = from < 0 ? 1 : ease(ms / 380);
        if (from >= 0) floor(from, k, 1 - slide);
        floor(now, k, slide);
        if (from >= 0 && ms < 150) {
            float out = ms / 150;
            int n = c.save();
            c.translate((now > from ? -46 : 46) * out * out, 0);
            leaving = 1 - out;
            page(from);
            leaving = 1;
            end(n);
        }
        turning = from >= 0;
        page(now);
        turning = false;
        String[] names = {"Conduite", "État", "Performance"};
        int[] icons = {R.drawable.mo_wheel, R.drawable.mo_state, R.drawable.mo_perf};
        float[] sizes = {26, 30, 28};
        int rest = Ui.blend(0xFF3A4A55, 0xFF8FA9B8), still = Ui.blend(0xFFDCEBF5, Ui.DARK), lit = Ui.col(Ui.ACCENT);
        box(340, 143, 600, 4, 0, rest);
        // the line slides, its front edge ahead of its back one
        float x0 = 340 + now * 200, x1 = x0 + 200;
        if (from >= 0) {
            float a = 340 + from * 200, lead = ease(ms / 260), trail = ease((ms - 50) / 330);
            x0 = a + (x0 - a) * (now > from ? trail : lead);
            x1 = a + 200 + (x1 - a - 200) * (now > from ? lead : trail);
        }
        box(x0, 143, x1 - x0, 4, 0, lit);
        for (int i = 0; i < 3; i++) {
            float on = i == now ? slide : i == from ? 1 - slide : 0;
            pen(23, 700);
            float[] in = ink(icons[i]);
            float w = p.measureText(names[i]), g = (in[1] - in[0]) * sizes[i], x = 340 + i * 200 + (200 - g - 13 - w) / 2;
            icon(icons[i], x, 119, sizes[i], on <= 0 ? still : on >= 1 ? lit : mixed(still, lit, on));
            pen(23, i == now ? 700 : 600);
            write(names[i], x + g + 13, 127, mix(INK));
        }
        c.restore();
    }

    private void page(int i) { if (i == DRIVING) driving(); else if (i == POWER) power(); else state(); }

    private void floor(int i, float k, float alpha) {
        if (Ui.light < 1 && alpha > 0) picture(FLOORS[i], near ? 0 : -left(), near ? 85 : -top(), near ? 1280 : getWidth() / k, near ? 551 : getHeight() / k, (1 - Ui.light) * alpha);
    }

    private static int mixed(int a, int b, float q) {
        int o = 0;
        for (int i = 0; i < 32; i += 8) o |= Math.round((a >>> i & 255) + ((b >>> i & 255) - (a >>> i & 255)) * q) << i;
        return o;
    }

    private void driving() {
        int[] a = colour(ORANGE), b = colour(GREEN), d = colour(VIOLET), e = colour(CYAN);
        int n = begin(0, 295, 300, 690, 295, 110, 0, .97f);
        picture(R.drawable.mo_face, 295, 300, 690, 295, 1);
        end(n);
        card(24, 225, R.drawable.mo_range, "Autonomie", range, "km", null, ring(3), a);
        card(24, 540, R.drawable.mo_drop, "Conso \u2248", instant, "l/100", "moyenne " + average, ring(4), b);
        card(1044, 225, R.drawable.mo_gear, "Rapport", gear, "sur 6", null, ring(2), d);
        card(1044, 540, R.drawable.mo_engine, "Régime", rpm, "tr/min", null, ring(0), e);
        link(236, 225, 347, 409, false, a);
        link(130, 494, 307, 440, true, b);
        link(1044, 225, 862, 392, false, d);
        link(1150, 494, 972, 440, true, e);
        n = begin(2, 598, 172, 84, 84, 0, 0, .8f);
        raised(598, 172, 84, 84, 42, 5, false, null);
        ring(640, 214, 38, 5, ring(1), colour(SKY));
        pen(29, 700); even(true); centred(speed, 640, 217, mix(INK)); even(false);
        pen(14, 700); centred("km/h", 640, 237.5f, mix(INK));
        end(n);
    }

    private void power() {
        dial(230, "Puissance \u2248", hp, "ch", maxHp, ring(5), colour(ORANGE), false);
        dial(640, "Régime", rpm, "tr/min", maxRpm, ring(0), colour(VIOLET), true);
        dial(1050, "Couple \u2248", nm, "Nm", maxNm, ring(6), colour(CYAN), false);
        small(24, R.drawable.mo_accel, "Accélération", g, "g", SKY, false);
        small(336, R.drawable.mo_chrono, "0 à 100 km/h", hundred, "s", VIOLET, runs1);
        small(648, R.drawable.mo_perf, "Vitesse moyenne", mean, "km/h", CYAN, false);
        small(960, R.drawable.mo_leaf, "Note de conduite", score, "sur 100", GREEN, false);
    }

    private void state() {
        int n = begin(0, 263, 196, 746, 421, 110, 0, .97f);
        picture(R.drawable.mo_top, 263, 196, 746, 421, 1);
        end(n);
        String b = belt < 0 ? "--" : belt == 1 ? "Attachée" : "Détachée", w = washer < 0 ? "--" : washer == 1 ? "Correct" : "À remplir", h = brake < 0 ? "--" : brake == 1 ? "Desserré" : "Serré";
        boolean dry = washer == 0;
        int l = 24, d = 1056;
        int[] p = brake < 0 ? null : brake == 0 ? GREEN : RED;   // handbrake: its sign alone, green when on, red when off
        line(l, 215, R.drawable.mo_belt, "Ceinture", b, beltBad, GREEN);
        line(l, 385, R.drawable.mo_fuel, "Carburant", fuel, fuelBad, GREEN);
        line(l, 555, R.drawable.mo_road, "Kilométrage", km, false, VIOLET);
        line(d, 215, R.drawable.mo_battery, "Batterie", volts, voltsBad, GREEN);
        line(d, 385, R.drawable.mo_washer, "Lave-glace", w, dry, GREEN);
        line(d, 555, R.drawable.mo_brake, "Frein à main", h, false, GREEN, p);
        mark(636, 330, R.drawable.mo_belt, 31, beltBad);
        mark(626, 541, R.drawable.mo_brake, 27.5f, false, p);
        mark(876, 321, R.drawable.mo_battery, 26, voltsBad);
        mark(890, 435, R.drawable.mo_washer, 25.5f, dry);
        mark(381, 468, R.drawable.mo_fuel, 29, fuelBad);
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
        int n = begin(1 + 2 * turn(x), x, cy - 46, 212, 92, 70, 0, 1);
        raised(x, cy - 46, 212, 92, 14, 6, false, col);
        ring(left + 27, cy, 25, 4, q, col);
        glyph(icon, left + 27, cy, 30, style == COLOURS ? mix(col) : mix(INK));
        pen(16, 600); centred(name, mid, two ? cy - 18 : longer ? cy - 8.5f : cy - 11.6f, mix(INK));
        figure(figure, unit, size, small, mid, two ? cy + 9.8f : longer ? cy + 19.4f : cy + 21.6f, mix(INK));
        if (two) { pen(15, 600); centred(more, mid, cy + 29.8f, mix(INK)); }
        end(n);
    }

    private void small(float x, int icon, String name, String figure, String unit, int[] own, boolean running) {
        int n = begin(3 + 3 * turn(x), x, 541, 294, 80, 0, 34, 1);
        raised(x, 541, 294, 80, 14, 6, false, own);
        // same columns in the four tiles: the icon, then the texts, with air all round
        glyph(icon, x + 58, 581, 42, running ? mix(BLUE) : style == COLOURS ? mix(own) : mix(INK));
        pen(17, 600); centred(name, x + 188, 567, mix(INK));
        figure(figure, unit, 28, 17, x + 188, 605, running ? mix(BLUE) : mix(INK));
        end(n);
    }

    private void line(float x, float cy, int icon, String name, String figure, boolean bad, int[] own) { line(x, cy, icon, name, figure, bad, own, null); }

    /** sign: colour of the icon alone. */
    private void line(float x, float cy, int icon, String name, String figure, boolean bad, int[] own, int[] sign) {
        int s = begin(1 + (cy - 215) / 170 + turn(x), x, cy - 46, 200, 92, 70, 0, 1);
        raised(x, cy - 46, 200, 92, 14, 6, bad, own);
        int col = bad ? mix(YELLOW) : sign != null ? mix(sign) : style == COLOURS ? mix(figure.equals("--") ? INK : own) : mix(INK);
        pen(16, 600);
        float n = p.measureText(name);
        pen(22, 700);
        float[] in = ink(icon);
        float g = (in[1] - in[0]) * 40, most = 200 - 24 - 16 - g, f = p.measureText(figure), size = f > most ? 22 * most / f : 22, w = Math.max(n, Math.min(f, most)), left = x + (200 - g - 16 - w) / 2, mid = left + g + 16 + w / 2;
        icon(icon, left, cy, 40, col);
        pen(16, 600); centred(name, mid, cy - 8.2f, mix(INK));
        pen(size, 700); centred(figure, mid, cy + 19, bad ? mix(YELLOW) : mix(INK));
        end(s);
    }

    private void mark(float x, float y, int icon, float size, boolean bad) { mark(x, y, icon, size, bad, null); }

    private void mark(float x, float y, int icon, float size, boolean bad, int[] sign) {
        int n = begin(4 + 2 * turn(x), x - 24, y - 24, 48, 48, 0, 0, .5f);
        dye(mix(bad ? YELLOW_DISC : DISC));
        c.drawCircle(x, y, 23, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(3);
        dye(mix(bad ? EDGE : sign != null ? sign : colour(GREEN)));
        c.drawCircle(x, y, 21.5f, p);
        p.setStyle(Paint.Style.FILL);
        glyph(icon, x, y, size, bad ? mix(YELLOW) : sign != null ? mix(sign) : style == COLOURS ? mix(GREEN) : mix(INK));
        end(n);
    }

    /** Large dial. revs: thousands written round it. */
    private void dial(float cx, String name, String figure, String unit, String most, float q, int[] col, boolean revs) {
        float cy = 340;
        int n = begin(3 * turn(cx), cx - 150, cy - 150, 300, 300, 60, 0, .9f);
        raised(cx - 150, cy - 150, 300, 300, 150, 6, false, null);
        ring(cx, cy, 135, 12, 0, col);
        int parts = revs ? 5 : 4, each = revs ? 2 : 4;
        for (int i = 0; i <= parts * each; i++) {
            boolean big = i % each == 0;
            double a = Math.toRadians(135 + 270.0 * i / (parts * each));
            float x = (float) Math.cos(a), y = (float) Math.sin(a);
            p.setStrokeWidth(big ? 3 : 2);
            dye(mix(big ? INK : TRACK));
            c.drawLine(cx + x * 120, cy + y * 120, cx + x * (big ? 104 : 112), cy + y * (big ? 104 : 112), p);
            if (revs && big) { pen(15, 700); centred("" + i / each, cx + x * 90, cy + y * 90 + 5.3f, mix(INK)); }
        }
        if (q * fill > .004f) arc(cx, cy, 135, 12, 0, q * fill, mix(col));
        boolean longer = figure.length() > 4;
        pen(19, 600); centred(name, cx, cy - 48, mix(INK));
        pen(longer ? 49 : 66, 700); even(true); centred(figure, cx, cy + (longer ? 11.5f : 17), mix(INK)); even(false);
        pen(20, 700); centred(unit, cx, cy + (longer ? 47.5f : 50), mix(INK));
        pen(17, 600); centred("max " + most, cx, cy + 126, mix(INK));
        end(n);
    }

    // Face from, face to, then thickness and pale line (glass, relief) or top, right, bottom, left edges (bevel); each night, day. Second row: something to see to.
    private static final int[][][][] TILES = {
            {{{0xFF22303A, 0xFFFFFFFF}, {0xFF0C151B, 0xFFDFE9F0}, {0xFF03080B, 0xFF9FB6C4}, {0x80FFFFFF, 0xFFFFFFFF}},
             {{0xFF5A4205, 0xFFFFF0BF}, {0xFF241900, 0xFFFFCB4D}, {0xFF120C00, 0xFFC98A00}, {0x8CFFE7A6, 0xFFFFFFFF}}},
            {{{0xFF17415C, 0xFFE9F5FC}, {0xFF0A2030, 0xFFA9CFE6}, {0xFF061722, 0xFF6F9FBC}, {0x8CFFFFFF, 0xD9FFFFFF}},
             {{0xFF8A6100, 0xFFFFE9A6}, {0xFF3A2700, 0xFFFFC23A}, {0xFF241800, 0xFFC98A00}, {0x8CFFE7A6, 0xD9FFFFFF}}},
            {{{0xFF0B1319, 0xFFD6EAF6}, {0xFF0B1319, 0xFFA6CCE2}, {0xFF1F6F94, 0xFFE8F2F8}, {0xFF0A3244, 0xFF7FB0CB}, {0xFF06212E, 0xFF5A93B3}, {0xFF14546F, 0xFFC3E0EF}},
             {{0xFF231900, 0xFFFFEBAE}, {0xFF231900, 0xFFFFC94E}, {0xFFD9A322, 0xFFFFF6DA}, {0xFF8A6100, 0xFFD79A17}, {0xFF4A3400, 0xFFB87B00}, {0xFFB98718, 0xFFFFE39A}}}};
    private static final int[][] TINTED = {{0xFF16364A, 0xFFFFFFFF}, {0xFF0A1722, 0xFFDFE9F0}, {0xFF050C12, 0xFF9FB6C4}};   // glass, with the colours

    /** A tile (or a dial, when round) in the chosen look. Yellow when there is something to see to. */
    private void raised(float x, float y, float w, float h, float radius, float deep, boolean bad, int[] own) {
        boolean col = style == COLOURS && !bad, round = radius > 20;
        int[][] t = TILES[tile][bad ? 1 : 0], face = col && tile == GLASS ? TINTED : t;
        if (tile != BEVEL) box(x, y + deep, w, h, radius, mix(face[2]));
        double a = Math.toRadians(tile == GLASS ? 180 : tile == RELIEF ? 150 : 165);   // the way the light falls, as in the mockups
        float sin = (float) Math.sin(a), cos = (float) Math.cos(a), half = (Math.abs(w * sin) + Math.abs(h * cos)) / 2, cx = x + w / 2, cy = y + h / 2;
        dye(Ui.WHITE);
        p.setShader(new LinearGradient(cx - sin * half, cy + cos * half, cx + sin * half, cy - cos * half, mix(face[0]), mix(face[1]), Shader.TileMode.CLAMP));
        r.set(x, y, x + w, y + h);
        c.drawRoundRect(r, radius, radius, p);
        p.setShader(null);
        if (tile == BEVEL) bevel(x, y, w, h, radius, t, round);
        if (round) return;
        if (col && own != null) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1.5f);
            dye(mix(own) & 0xFFFFFF | 0x80000000);
            r.set(x + .75f, y + .75f, x + w - .75f, y + h - .75f);
            c.drawRoundRect(r, radius, radius, p);
            p.setStyle(Paint.Style.FILL);
        } else if (tile != BEVEL) box(x + 14, y, w - 28, 3, 1.5f, mix(t[3]));
    }

    /** Four cut edges, each in its colour, met on the diagonal of the corners; a dial goes from the pale one to the dark one. */
    private void bevel(float x, float y, float w, float h, float radius, int[][] t, boolean round) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(3);
        r.set(x + 1.5f, y + 1.5f, x + w - 1.5f, y + h - 1.5f);
        if (round) {
            dye(Ui.WHITE);
            p.setShader(new LinearGradient(x + w * .15f, y, x + w * .85f, y + h, mix(t[2]), mix(t[4]), Shader.TileMode.CLAMP));
            c.drawRoundRect(r, radius - 1.5f, radius - 1.5f, p);
            p.setShader(null);
        } else {
            float m = Math.min(w, h) / 2, e = x + w, b = y + h;
            float[][] sides = {{x, y, e, y, e - m, y + m, x + m, y + m}, {e, y, e, b, e - m, b - m, e - m, y + m}, {e, b, x, b, x + m, b - m, e - m, b - m}, {x, b, x, y, x + m, y + m, x + m, b - m}};
            for (int i = 0; i < 4; i++) {
                float[] q = sides[i];
                path.rewind();
                path.moveTo(q[0], q[1]);
                for (int j = 2; j < 8; j += 2) path.lineTo(q[j], q[j + 1]);
                path.close();
                c.save();
                c.clipPath(path);
                dye(mix(t[2 + i]));
                c.drawRoundRect(r, radius - 1.5f, radius - 1.5f, p);
                c.restore();
            }
        }
        p.setStyle(Paint.Style.FILL);
    }

    private void box(float x, float y, float w, float h, float radius, int col) { dye(col); c.drawRoundRect(x, y, x + w, y + h, radius, radius, p); }

    private void ring(float cx, float cy, float radius, float w, float q, int[] col) {
        arc(cx, cy, radius, w, 0, 1, mix(TRACK));
        if (q * fill > .004f) arc(cx, cy, radius, w, 0, q * fill, mix(col));
    }

    /** Part of a ring, 0 to 1 over its 270 degrees. */
    private void arc(float cx, float cy, float radius, float w, float from, float to, int col) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(w);
        dye(col);
        r.set(cx - radius, cy - radius, cx + radius, cy + radius);
        c.drawArc(r, 135 + 270 * from, 270 * (to - from), false, p);
        p.setStrokeCap(Paint.Cap.BUTT);
        p.setStyle(Paint.Style.FILL);
    }

    /** From the edge of a tile to its point on the car, with one rounded corner. up: leaves by the top of the tile, else by its side. */
    private void link(float x0, float y0, float x, float y, boolean up, int[] col) {
        float q = turning ? ease((ms - 330) / 300) : 1, dot = turning ? ease((ms - 520) / 220) : 1;   // the line runs to the car, then its point opens
        if (q <= 0) return;
        veil = leaving;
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
        if (q < 1) {
            PathMeasure m = new PathMeasure(path, false);
            Path part = new Path();
            m.getSegment(0, m.getLength() * q, part, true);
            c.drawPath(part, p);
        } else c.drawPath(path, p);
        p.setStyle(Paint.Style.FILL);
        if (dot <= 0) { veil = 1; return; }
        dye(mix(DISC));
        c.drawCircle(x, y, 8 * dot, p);
        p.setStyle(Paint.Style.STROKE);
        dye(mix(col));
        c.drawCircle(x, y, 8 * dot, p);
        p.setStyle(Paint.Style.FILL);
        dye(mix(style == COLOURS ? col : PIP));
        c.drawCircle(x, y, 3.5f * dot, p);
        veil = 1;
    }

    private void pen(float size, int weight) {
        p.setTextSize(size);
        p.setTypeface(Ui.montserrat(getContext(), weight));
        p.setLetterSpacing(size > 24 ? size > 50 ? -.035f : -.03f : 0);
        p.setTextAlign(Paint.Align.LEFT);
    }

    private void write(String s, float x, float y, int col) { dye(col); c.drawText(s, x, y, p); }
    private void centred(String s, float x, float y, int col) { p.setTextAlign(Paint.Align.CENTER); write(s, x, y, col); }

    /** A figure and its unit, together in the middle. */
    private void figure(String s, String unit, float size, float small, float mid, float y, int col) {
        float all = wide(s, unit, size, small);
        pen(size, 700);
        even(true);
        float w = p.measureText(s);
        write(s, mid - all / 2, y, col);
        even(false);
        if (s.equals("--")) return;
        pen(small, 700);
        write(unit, mid - all / 2 + w + 5, y, mix(INK));
    }

    private float wide(String s, String unit, float size, float small) {
        pen(size, 700);
        even(true);
        float w = p.measureText(s);
        even(false);
        if (s.equals("--")) return w;
        pen(small, 700);
        return w + 5 + p.measureText(unit);
    }

    /** Digits all as wide: a figure that runs must not shake. */
    private void even(boolean on) { p.setFontFeatureSettings(on ? "tnum" : null); }

    // ---------------------------------------------------------------- pictures

    private static final Map<Integer, Bitmap> PICTURES = new HashMap<>(), GLYPHS = new HashMap<>();
    private static final java.util.Set<Integer> ASKED = new java.util.HashSet<>();
    private static final java.util.concurrent.ExecutorService READER = java.util.concurrent.Executors.newSingleThreadExecutor();

    /** Read ahead and away from the screen: the first swipe must not wait for them. */
    void prepare() {
        for (int i : new int[]{R.drawable.mo_face, R.drawable.mo_top, FLOORS[0], FLOORS[1], FLOORS[2]}) load(i);
    }

    private void load(int res) {
        if (!ASKED.add(res)) return;
        android.content.res.Resources rs = getContext().getApplicationContext().getResources();
        READER.execute(() -> {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inScaled = false;
            Bitmap b = BitmapFactory.decodeResource(rs, res, o);
            if (b != null) b.setHasMipMap(true);
            Ui.UI.post(() -> { if (b == null) ASKED.remove(res); else { PICTURES.put(res, b); for (Monitor m : WAITING.toArray(new Monitor[0])) if (m != null) m.invalidate(); WAITING.clear(); } });
        });
    }

    private static final java.util.Set<Monitor> WAITING = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());

    private void picture(int res, float x, float y, float w, float h, float alpha) {
        Bitmap b = PICTURES.get(res);
        if (b == null) { WAITING.add(this); load(res); return; }
        dye(Ui.WHITE);
        p.setAlpha(Math.round(255 * alpha * veil));
        r.set(x, y, x + w, y + h);
        c.drawBitmap(b, null, r, p);
        p.setAlpha(255);
    }

    /** Icon as a stencil, drawn once at its size on the screen and coloured by the pen. */
    private void glyph(int res, float cx, float cy, float size, int col) {
        float k = scale();
        int side = Math.max(1, Math.round(size * k)), key = (res & 0xFFFF) << 12 | side;   // never the same for two icons, whatever their sizes
        Bitmap b = GLYPHS.get(key);
        if (b == null) {
            Bitmap full = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888);
            Drawable d = getContext().getDrawable(res);
            d.setBounds(0, 0, side, side);
            d.draw(new Canvas(full));
            b = full.extractAlpha();
            GLYPHS.put(key, b);
        }
        dye(col);
        r.set(cx - side / k / 2, cy - side / k / 2, cx + side / k / 2, cy + side / k / 2);
        c.drawBitmap(b, null, r, p);
    }

    private static final Map<Integer, float[]> INKS = new HashMap<>();

    /** Where an icon really starts and stops in its square, 0 to 1: the space before the text is then the same for all. */
    private float[] ink(int res) {
        float[] f = INKS.get(res);
        if (f != null) return f;
        int n = 72, first = n, last = 0;
        Bitmap b = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888);
        Drawable d = getContext().getDrawable(res);
        d.setBounds(0, 0, n, n);
        d.draw(new Canvas(b));
        for (int x = 0; x < n; x++) for (int y = 0; y < n; y++) if (b.getPixel(x, y) >>> 24 > 100) { first = Math.min(first, x); last = Math.max(last, x + 1); }
        b.recycle();
        INKS.put(res, f = new float[]{(float) first / n, (float) last / n});
        return f;
    }

    /** Icon whose drawing itself starts at x. */
    private void icon(int res, float x, float cy, float size, int col) { glyph(res, x + size * (.5f - ink(res)[0]), cy, size, col); }

    /** In the settings: the shape of the page. */
    @Override protected void onMeasure(int w, int h) {
        if (drive != null) { super.onMeasure(w, h); return; }
        int wide = MeasureSpec.getSize(w);
        setMeasuredDimension(wide, Math.round(near ? wide * 304f / 480 : wide * 551f / 1280));
    }
}
