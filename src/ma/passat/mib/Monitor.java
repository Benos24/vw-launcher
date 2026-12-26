package ma.passat.mib;

import android.content.Context;
import android.graphics.Paint;
import android.os.SystemClock;
import android.view.GestureDetector;
import android.view.MotionEvent;

/** Third page of the home screen: the car and its figures, on two tabs. Positions of the mockups (_maquette/moniteur), tabs of _maquette/jauges/v7. */
final class Monitor extends Board {
    static final int DRIVING = 0, STATE = 1;                 // tabs

    private static int tab;                                  // kept when the screen is rebuilt
    Runnable onState;                                        // the « État » tab comes on screen: the car has to be asked
    int shownTab = -1;                                       // the settings show one tab, whatever the page is on
    private final Slide slide = new Slide(10);
    private final Kept[] kept = {new Kept(), new Kept()};    // both pages, while one takes the place of the other

    Monitor(Context x, Drive drive) {
        super(x, drive);
        slide.set(tab);
        if (drive == null) return;
        setContentDescription("Conduite et état de la voiture");
        GestureDetector g = new GestureDetector(x, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onDown(MotionEvent e) { return true; }
            @Override public boolean onSingleTapUp(MotionEvent e) {
                int i = tabAt(x(e), y(e));
                if (i < 0 || i == tab) return true;
                fresh();
                if (slide.still()) for (Kept k : kept) k.old();
                slide.to = tab = i;
                if (tab == STATE && onState != null) onState.run();
                return true;
            }
        });
        g.setIsLongpressEnabled(false);   // a slow moment would turn a tap into a long press, and lose it
        setOnTouchListener((v, e) -> g.onTouchEvent(e));
    }

    // ---------------------------------------------------------------- figures

    private String rpm, speed, gear, range, instant, average, fuel, volts, km;
    private int belt, washer, brake;
    private boolean fuelBad, voltsBad, beltBad;
    // figures that run: rpm, speed, gear, range, fuel used. Where they are (at), where they go (aim); the rings and the digits both show "at"
    private static final float[] FULL = {Drive.MAX_RPM, 240, 6, 1100, 20};
    private final float[] aim = new float[5], at = new float[5];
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
            boolean moved = read(now) | slide.step((now - shownAt) / 1000f);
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
    }

    /** How much of its ring a figure fills. */
    private float ring(int i) { return Math.max(0, Math.min(1, at[i] / FULL[i])); }
    /** The running figure when the car has given one. */
    private float run(float said, int i) { return Float.isNaN(said) ? said : at[i]; }

    /** True when something to draw has changed. */
    private boolean read(long now) {
        if (drive == null) {
            if (rpm != null) return false;
            rpm = "2 150"; speed = "87"; gear = "5"; range = "650"; instant = "10,6"; average = "6,4";
            fuel = "42 litres"; volts = "14,1 volts"; km = "142 380 km";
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
        int k = d.range(now), l = d.litres(now), dist = d.km(now), e = d.gear(now);
        rpm = Float.isNaN(r) ? "--" : thousands(Math.round(r / 10) * 10);
        speed = n(v, 0);
        gear = e == 0 ? "--" : "" + e;
        range = k < 0 ? "--" : thousands(k);
        instant = n(i, 1);
        average = n(d.average(), 1);
        fuel = l < 0 ? "--" : l + (l < 2 ? " litre" : " litres");
        volts = Float.isNaN(d.volts(now)) ? "--" : n(d.volts(now), 1) + " volts";
        km = dist < 0 ? "--" : thousands(dist) + " km";
        belt = d.belt(now); washer = d.washer(now); brake = d.brake(now);
        fuelBad = d.fuelAlert(now); voltsBad = d.batteryAlert(now); beltBad = d.beltAlert(now);
        return !said().equals(was);
    }

    private String said() {
        return rpm + speed + gear + range + instant + average + fuel + volts + km
                + belt + washer + brake + fuelBad + voltsBad + beltBad;
    }
    // ---------------------------------------------------------------- drawing

    @Override void paint(float k) {
        if (rpm == null) read(SystemClock.elapsedRealtime());
        float at = shownTab < 0 ? slide.p : shownTab;
        for (int i = 0; i < 2; i++) floor(i, k, i == 0 ? 1 - at : at);
        // each page glides in one piece, one fades while the other comes
        if (at == 0) driving(); else if (at == 1) state();
        else {
            kept[0].draw(0, -at * 120, 1 - soft(at, .15f, .85f), this::driving);
            kept[1].draw(0, (1 - at) * 120, soft(at, .15f, .9f), this::state);
        }
        tabs(new String[]{"Conduite", "État"}, new int[]{R.drawable.mo_wheel, R.drawable.mo_state}, new float[]{26, 30}, at);
    }

    private void driving() {
        int[] a = colour(ORANGE), b = colour(GREEN), d = colour(VIOLET), e = colour(CYAN);
        picture(R.drawable.mo_face, 295, 300, 690, 295, 1);
        card(24, 225, R.drawable.mo_range, "Autonomie", range, "km", null, ring(3), a);
        card(24, 540, R.drawable.mo_drop, "Conso \u2248", instant, "l/100", "moyenne " + average, ring(4), b);
        card(1044, 225, R.drawable.mo_gear, "Rapport", gear, "sur 6", null, ring(2), d);
        card(1044, 540, R.drawable.mo_engine, "Régime", rpm, "tr/min", null, ring(0), e);
        link(236, 225, 347, 409, false, a);
        link(130, 494, 307, 440, true, b);
        link(1044, 225, 862, 392, false, d);
        link(1150, 494, 972, 440, true, e);
        raised(598, 172, 84, 84, 42, 5, false, null);
        ring(640, 214, 38, 5, ring(1), colour(SKY));
        pen(29, 700); even(true); centred(speed, 640, 217, mix(INK)); even(false);
        pen(14, 700); centred("km/h", 640, 237.5f, mix(INK));
    }

    private void state() {
        picture(R.drawable.mo_top, 263, 196, 746, 421, 1);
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
        mark(636, 330, R.drawable.mo_belt, 31, beltBad, belt < 0 ? INK : null);   // nothing said yet: neither good nor bad
        mark(626, 541, R.drawable.mo_brake, 27.5f, false, p == null ? INK : p);
        mark(876, 321, R.drawable.mo_battery, 26, voltsBad, volts.equals("--") ? INK : null);
        mark(890, 435, R.drawable.mo_washer, 25.5f, dry, washer < 0 ? INK : null);
        mark(381, 468, R.drawable.mo_fuel, 29, fuelBad, fuel.equals("--") ? INK : null);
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
        figure(figure, unit, size, small, mid, two ? cy + 9.8f : longer ? cy + 19.4f : cy + 21.6f, mix(INK));
        if (two) { pen(15, 600); centred(more, mid, cy + 29.8f, mix(INK)); }
    }

    private void line(float x, float cy, int icon, String name, String figure, boolean bad, int[] own) { line(x, cy, icon, name, figure, bad, own, null); }

    /** sign: colour of the icon alone. */
    private void line(float x, float cy, int icon, String name, String figure, boolean bad, int[] own, int[] sign) {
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
    }

    private void mark(float x, float y, int icon, float size, boolean bad, int[] sign) {
        dye(mix(bad ? YELLOW_DISC : DISC));
        c.drawCircle(x, y, 23, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(3);
        dye(mix(bad ? EDGE : sign != null && sign != INK ? sign : colour(sign == INK ? CYAN : GREEN)));
        c.drawCircle(x, y, 21.5f, p);
        p.setStyle(Paint.Style.FILL);
        glyph(icon, x, y, size, bad ? mix(YELLOW) : sign != null ? mix(sign) : style == COLOURS ? mix(GREEN) : mix(INK));
    }

    /** From the edge of a tile to its point on the car, with one rounded corner. up: leaves by the top of the tile, else by its side. */
    private void link(float x0, float y0, float x, float y, boolean up, int[] col) {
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
        c.drawPath(path, p);
        p.setStyle(Paint.Style.FILL);
        dye(mix(DISC));
        c.drawCircle(x, y, 8, p);
        p.setStyle(Paint.Style.STROKE);
        dye(mix(col));
        c.drawCircle(x, y, 8, p);
        p.setStyle(Paint.Style.FILL);
        dye(mix(style == COLOURS ? col : PIP));
        c.drawCircle(x, y, 3.5f, p);
    }
}
