package ma.passat.mib;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;

/**
 * What the car says (frame 65 of its box, read as the stock Car info app does), and what can be worked out of it: gear, power, torque, fuel used,
 * range, timers, driving score. For a Passat CC 2.0 TDI 140 hp, 6-speed DSG. NaN or -1: not known, shown as « -- ».
 * No Android in this class: checked by DriveCheck in tools/StyleCheck.java. Times in ms, any clock that never goes back.
 */
final class Drive {
    private static final int RESERVE = 8;             // litres, out of 70
    private static final long SAME_TRIP = 7_200_000;  // the car's own computer: stopped for less than 2 hours, the trip goes on
    static final float MAX_HP = 140, MAX_NM = 320, MAX_RPM = 5000;
    private static final long SILENT = 5000;          // nothing for that long: the figures are not shown any more
    private static final float G = 9.81f, MASS = 1650, DRAG = .5f * .64f, ROLL = .011f;   // 1550 kg empty, driver and some fuel; frontal area x drag
    /** Engine turns for one turn of the wheel: gearbox DQ250 of the 2.0 TDI, then what it makes in rpm for 1 km/h with 235/40 R18. */
    private static final float[] RATIO = {14.26f, 8.44f, 5.35f, 3.71f, 2.78f, 2.30f};
    private static final float RPM_KMH = 8.475f;
    private static final float DIESEL = 35.8e6f;      // joules in a litre

    // ---------------------------------------------------------------- what is received

    private long engineAt = -SILENT - 1, stateAt = engineAt, alertAt = engineAt;
    private float rpm, speed, volts;
    private int km = -1, litres = -1;
    final Service service = new Service();
    private boolean beltOff, washerEmpty, brakeOff, fuelLow, batteryLow;
    private final int[] heard = new int[4];           // frames of each kind, for the diagnostic
    private final ArrayDeque<Integer> gaps = new ArrayDeque<>();   // ms between two engine frames

    // The unit only tells that the key is off once its screen is dark: the engine tells it before.
    private boolean ran;                              // the engine has turned since the last stop
    private long stillAt;                             // first frame of an engine that does not turn any more, 0 = it turns
    private static final int TURNS = 400, MUTE = 3000, MUTE_STILL = 1800, GONE = 6000;   // rpm; silence of the box in ms (1.7 s at most was seen while driving)

    boolean ran() { return ran; }

    /**
     * The driver has just stopped the engine to leave; said once. Two ways, as nothing tells what this box does then: it goes on with an engine at 0, or it goes quiet, standing.
     * This car has no Start-Stop (said by the owner): at 0 for a moment is enough.
     */
    boolean stopped(long now) {
        if (!ran || speed >= 1) return false;
        if (now - engineAt > GONE) { ran = false; return false; }   // seen long after: the unit slept meanwhile, nobody is leaving any more
        boolean quiet = now - engineAt > (rpm < TURNS ? MUTE_STILL : MUTE);
        if (!quiet && (stillAt == 0 || now - stillAt < 900)) return false;
        ran = false;
        return true;
    }

    /** Goes up with every engine frame: the screen knows there is something new. */
    int news;
    private int grain;                                // the speeds are all multiples of this, in hundredths of km/h: how finely the car tells them

    /** One frame, as received. */
    void frame(byte[] b, long now) {
        if (b == null || b.length < 2 || b[0] < 1 || b[0] > 3) return;
        heard[b[0]]++;
        if (b[0] == 1) { beltOff = (b[1] & 128) != 0; washerEmpty = (b[1] & 64) != 0; brakeOff = (b[1] & 32) != 0; stateAt = now; return; }
        if (b[0] == 3) { fuelLow = (b[1] & 128) != 0; batteryLow = (b[1] & 64) != 0; alertAt = now; return; }
        if (b.length < 13) return;
        int r = u(b, 1), v = u(b, 3), dist = (b[9] & 255) << 16 | u(b, 10), fuel = b[12] & 255;
        if (r > 8000 || v > 30000 || dist == 0 || dist == 0xFFFFFF) return;   // nothing measured yet
        if (engineAt > 0 && now - engineAt < 3000) { gaps.add((int) (now - engineAt)); every += (now - engineAt - every) * .2f; if (gaps.size() > 60) gaps.remove(); }
        engine(r, v / 100f, u(b, 5) / 100f, dist, fuel > 100 ? -1 : fuel, now);
    }

    /** A car at 87 km/h in fifth, for the picture in the settings. */
    static Drive example(long now) {
        Drive d = new Drive();
        d.service.set(5430);
        d.frame(new byte[]{1, 32}, now);
        for (int i = 12; i >= 0; i--) d.frame(new byte[]{2, 2050 >> 8, (byte) 2050, 8700 >> 8, (byte) 8700, 1410 >> 8, (byte) 1410, 0, 0, 2, (byte) 0xD0, 0, 42}, now - i * 600);
        d.sumK = 500; d.sumU = 32;                              // 6.4 litres for 100 km
        d.odo += 36_000; d.tripK = 36; d.tripL = 2.3;
        return d;
    }

    private static int u(byte[] b, int i) { return (b[i] & 255) << 8 | b[i + 1] & 255; }

    private float every = 600;                        // ms between two engine frames, lately

    /**
     * Seconds to add to the last frame: the car only speaks about twice a second, and what it does goes on in between. Never further than one frame, nothing
     * when it hardly gains or loses speed.
     */
    private float ahead(long now) { return Math.abs(accel) < .15f ? 0 : Math.max(0, Math.min(now - engineAt, Math.min(800, every * 1.1f))) / 1000; }

    /** Speed and engine speed at this very moment, worked out from the last frame. */
    float speedNow(long now) { return !live(now) ? Float.NaN : ahead(now) == 0 ? speed : Math.max(0, exact + accel * 3.6f * ahead(now)); }
    float rpmNow(long now) {
        float s = ahead(now);
        return !live(now) ? Float.NaN : s == 0 || !locked ? rpm : Math.max(Math.min(rpm, 800), rpm + accel * 3.6f * s * rpm / Math.max(1, speed));
    }

    private boolean live(long now) { return now - engineAt <= SILENT; }
    boolean on(long now) { return live(now); }

    float rpm(long now) { return live(now) ? rpm : Float.NaN; }
    float speed(long now) { return live(now) ? speed : Float.NaN; }
    float volts(long now) { return live(now) && volts > 5 && volts < 20 ? volts : Float.NaN; }
    int km(long now) { return live(now) ? km : -1; }
    int litres(long now) { return live(now) ? litres : -1; }

    /** Belt, washer, brake: 1 = fine, 0 = to be seen to, -1 = the car has not said. Sent on a change perhaps, so kept as long as the engine frames come. */
    int belt(long now) { return said(now, !beltOff); }
    int washer(long now) { return said(now, !washerEmpty); }
    int brake(long now) { return said(now, brakeOff); }
    private int said(long now, boolean fine) { return stateAt < 0 || !live(now) && now - stateAt > SILENT ? -1 : fine ? 1 : 0; }

    /** Things to look at, on the driver's terms: the reserve as in the owner's manual (8 litres), a weak battery, the belt only while driving. */
    boolean fuelAlert(long now) { return litres(now) >= 0 && litres <= RESERVE || alertAt >= 0 && live(now) && fuelLow; }
    boolean batteryAlert(long now) { float v = volts(now); return v < 11.8f || alertAt >= 0 && live(now) && batteryLow; }
    boolean beltAlert(long now) { return belt(now) == 0 && speed(now) > 5; }

    // ---------------------------------------------------------------- what is worked out

    private final ArrayDeque<float[]> speeds = new ArrayDeque<>();   // {ms since base, m/s as said, m/s by the engine, 1 = that one can be trusted}
    private long base;
    private float exact;            // km/h: the car rounds its speed, the engine speed in a known gear tells it better
    private boolean locked;         // this frame is right on a gear: engine and wheels turn together
    private float accel;            // m/s²
    private float hp, nm, maxHp, maxNm, maxRpm, flow;   // at the wheels; litres a second
    private float shownFlow;        // smoothed for the display
    private int gear;
    private final float[] learnt = new float[6];      // rpm for 1 km/h really seen in each gear, 0 = not yet
    private float steady; private long steadyAt;
    private float score = 100;
    boolean changed;                // something worth saving

    // ---- the trip: the same as in the dashboard, put back to 0 or taken over from it by the driver
    /*
     * The car's odometer only comes in whole km, but the moment it goes up is known: « odo » is that odometer to the metre, filled in between with the speed and set right at every
     * km. A trip is the distance between two places of it, so its error does not grow with the distance, and what was driven while this app was away is in it.
     */
    private double odo, zero;       // metres; zero: where the trip begins
    private boolean sure;           // odo has been set by a km going up: before that the metres within the km are unknown
    private boolean ticked;         // and every frame has been heard since
    private double since;           // metres by the speed alone since that km
    private double scale = 1; private int scales;   // what the speed told is worth against the odometer
    private int oddKm = -1;
    private static final int PART = 30;                        // seconds of each stretch whose mean speed is shown
    private double partT, partD;
    private float part = Float.NaN;
    private double tripTime, timed; // seconds with the engine running, and the metres driven meanwhile
    private double tripL, tripRaw, tripK;   // litres, litres by our own reckoning alone, and the km driven meanwhile
    private float cal;              // the dashboard's litres against our own, from what the driver typed; 0 = not typed
    private boolean mine;           // the driver has set this trip: only the driver ends it
    private static final double START_K = 30, START_U = 1.8;   // before this reckoning has seen enough: 6.0 litres, said by the owner (1 January 2027)

    private double metres() { return odo - zero; }

    private void move(double step, int dist, boolean follows) {
        int was = km;
        if (was > 0 && dist != was && dist != was + 1 && dist != oddKm) { oddKm = dist; dist = was; } else oddKm = -1;   // one frame alone may be wrong
        if (was <= 0 || dist < was) { double m = metres(); odo = dist * 1000. + 500; zero = odo - m; sure = ticked = false; since = 0; km = dist; }
        odo += step * scale;
        since += step;
        if (dist != km) {
            boolean tick = follows && dist == km + 1;
            if (tick) {
                double k = 1000 / since;
                if (ticked && k > .85 && k < 1.15) scale += (k - scale) / Math.min(20, ++scales);
                double off = dist * 1000. - odo;
                odo += off;
                if (!sure) { zero += off; sure = true; }
            } else if (odo < dist * 1000.) odo = dist * 1000. + 500;   // driven without us: right to half a km, and to the metre again at the next one
            ticked = tick;
            since = 0;
            km = dist;
        } else if (!follows) ticked = false;
        double over = odo - ((km + 1) * 1000. - 1);
        if (over > 0) { odo -= over; if (!sure) zero -= over; }
    }

    /** From now on, a trip of the driver's own: nothing but the driver puts it back to 0. */
    void newTrip() { fresh(); mine = changed = true; }

    /** Takes over the trip of the dashboard: km, litres for 100 km and km/h, NaN for what was not typed. */
    void takeTrip(float kms, float per100, float kmh) {
        if (!Float.isNaN(per100) && per100 > 0) {
            double own = tripK >= 20 && Math.abs(kms - tripK) < Math.max(2, .05 * tripK) ? 100 * tripRaw / tripK : sumK >= START_K + 60 ? 100 * sumU / sumK : 0;   // the same km when this trip has them, else the last hundreds; never the made-up first ones
            if (own > 1 && kms >= 10) cal = (float) Math.max(.6, Math.min(1.6, per100 / own));
            tripRaw = cal > 0 ? kms * per100 / 100 / cal : kms * per100 / 100;
            tripL = kms * per100 / 100;
            tripK = kms;
        }
        if (!Float.isNaN(kmh) && kmh > 0) { timed = kms * 1000.; tripTime = timed / kmh * 3.6; }
        zero = odo - kms * 1000.;
        mine = changed = true;
    }
    boolean mine() { return mine; }
    /** false: a stop of two hours starts another trip, as the first memory of the car's own computer does. */
    void mine(boolean m) { mine = m; changed = true; }

    private void engine(float r, float v, float bat, int dist, int fuel, long now) {
        float dt = live(now) ? (now - engineAt) / 1000f : 0;
        if (dt == 0 && now - engineAt > SILENT) { speeds.clear(); accel = 0; shownFlow = 0; }
        if (speeds.isEmpty()) base = now;
        if (now - engineAt > GONE) { ran = false; stillAt = 0; }   // another start: that stop is over
        if (r >= 500) { ran = true; stillAt = 0; } else if (r < TURNS && stillAt == 0) stillAt = now;
        rpm = r; volts = bat; service.odometer(dist);
        if (r > maxRpm) maxRpm = r;
        for (int x = Math.round(v * 100); x != 0; ) { int rest = grain % x; grain = x; x = rest; }
        findGear(v, now);
        exact = locked && speed > 0 && v > 8 ? Math.max(v - .6f, Math.min(v + .6f, r / turns(gear - 1))) : v;
        speeds.add(new float[]{now - base, v / 3.6f, exact / 3.6f, exact == v ? 0 : 1});
        faster(now, dt);
        timers(speed, v, engineAt, now, dt > 0);
        double step = (speed + v) / 7.2 * dt;
        move(step, dist, dt > 0);
        if (step > 0 || timed > 0 && r >= TURNS) { timed += step * scale; tripTime += dt; stretch(step * scale, dt); }   // from the first turn of the wheels; stops count, a parked car does not
        speed = v;
        engineAt = now;
        force();
        consume(dt);
        tank(fuel, dt, now);
        score(dt);
        news++;
    }

    /** Gain of speed, as soon as can be: over 0.4 s, or the last two frames when they are further apart. Without a gear to tell it finely, a whole second and three frames. */
    private void faster(long now, float dt) {
        if (dt == 0) { speeds.clear(); accel = 0; return; }
        while (speeds.size() > 2 && now - base - speeds.peek()[0] > 2500) speeds.remove();
        ArrayList<float[]> fine = new ArrayList<>(), said = new ArrayList<>();
        boolean good = true, small = grain > 0 && grain < 15;
        for (Iterator<float[]> i = speeds.descendingIterator(); i.hasNext(); ) {
            float[] q = i.next();
            float age = now - base - q[0];
            good &= q[3] == 1;
            if (good && (fine.size() < 2 || age <= 400)) fine.add(new float[]{q[0], q[2]});
            if (said.size() < 3 || age <= (small ? 400 : 1000)) said.add(q);
        }
        boolean two = fine.size() > 1 && fine.get(0)[0] - fine.get(fine.size() - 1)[0] >= 300;
        float a = two ? slopeOf(fine, 2) : slopeOf(said, 3);
        accel += (a - accel) * Math.max(two ? .4f : 1, Math.min(1, Math.abs(a - accel) / .5f));   // a real change at once, the shivers of a steady speed calmed
        if (speed == 0 && said.get(0)[1] == 0) accel = 0;
    }

    /** Straight line through the points, {x, y}: how much y moves for 1000 of x. 0 with less than "least" points. */
    private static float slopeOf(Iterable<float[]> pts, int least) {
        double n = 0, sx = 0, sy = 0, sxx = 0, sxy = 0;
        for (float[] p : pts) { n++; sx += p[0]; sy += p[1]; sxx += (double) p[0] * p[0]; sxy += (double) p[0] * p[1]; }
        double d = n * sxx - sx * sx;
        return n < least || d <= 0 ? 0 : (float) (1000 * (n * sxy - sx * sy) / d);
    }

    private int left, asked;        // gear just left; the one the last frame spoke for
    private float lastRpm, lastV;

    /**
     * Which gear gives this engine speed at this road speed. The figures of the makers are a start; a steady one is then learnt, tyres and dashboard included.
     * Between two gears the figure may stay for a second (a clutch that slips, an engine speed told twice): the gear shown must not go to and fro (seen in the car, 1 January 2027).
     * So it changes once the way to the next one is well under way, at once when the engine speed alone jumps as it does in a shift, else when two frames say so;
     * and it only goes back to the gear it has just left when the engine is really on it again.
     */
    private void findGear(float v, long now) {
        float r0 = lastRpm, v0 = lastV;
        lastRpm = rpm; lastV = v;
        locked = false;
        if (v < (gear == 0 ? 3 : 1) || rpm < 500) { gear = left = asked = 0; steadyAt = 0; return; }
        float n = rpm / v, loose = .05f + .7f / v;              // the speed is rounded: worth more at low speed
        if (gear == 0 && v < 15 || n > turns(0)) { if (gear != 1) { left = asked = 0; gear = 1; } steadyAt = 0; if (n > turns(0) * (1 + loose)) return; }   // pulling away, the clutch slips
        int to = gear == 0 ? 1 : gear;
        float jump = r0 < 500 || v0 < 1 ? 0 : (float) Math.log(rpm / r0 * v0 / v);   // engine against wheels since the last frame: below 0 in an upshift
        while (to < 6 && way(n, to) > (to + 1 == left ? .85f : jump < -.06f && rpm < r0 ? .35f : .6f)) to++;
        if (to == gear || gear == 0) while (to > 1 && way(n, to - 1) < (to - 1 == left ? .15f : jump > .06f && rpm > r0 && v > 15 ? .65f : .4f)) to--;   // slower, the clutch may simply be opening
        if (gear == 0) gear = to;
        else if (to != gear) {
            boolean sudden = Math.abs(jump) > .06f && jump < 0 == to > gear && (to > gear ? rpm < r0 : rpm > r0);
            if (sudden || asked == (to > gear ? 1 : -1)) { left = gear; gear = to; asked = 0; } else asked = to > gear ? 1 : -1;
        } else asked = 0;
        float off = Math.abs((float) Math.log(n / turns(gear - 1)));
        locked = off < loose;
        if (!locked || off > .13f) { steadyAt = 0; return; }
        if (steadyAt == 0 || Math.abs(n / steady - 1) > .015f) { steady = n; steadyAt = now; return; }
        if (now - steadyAt > 1500) left = 0;                    // settled: what comes next is another shift
        if (v > 12 && now - steadyAt > 1500 && Math.abs(n / (RATIO[gear - 1] * RPM_KMH) - 1) < .1f)
            learnt[gear - 1] = learnt[gear - 1] == 0 ? n : learnt[gear - 1] + (n - learnt[gear - 1]) * .02f;
    }

    /** How far from gear g (0) to the one above (1). */
    private float way(float n, int g) { return (float) (Math.log(turns(g - 1) / n) / Math.log(turns(g - 1) / turns(g))); }

    private float turns(int i) {
        if (learnt[i] > 0) return learnt[i];
        float k = 0;   // the gears already seen tell the size of the tyres for the others
        int n = 0;
        for (int j = 0; j < 6; j++) if (learnt[j] > 0) { k += learnt[j] / (RATIO[j] * RPM_KMH); n++; }
        return RATIO[i] * RPM_KMH * (n == 0 ? 1 : k / n);
    }

    /** Push needed at the wheels: to gain speed, against the air, the tyres and the slope. */
    private void force() {
        if (engineAt - heightAt > 10_000) slope = 0;   // tunnel
        float v = speed / 3.6f, turn = gear == 0 ? 1.04f : 1.04f + .0025f * RATIO[gear - 1] * RATIO[gear - 1];   // wheels and engine have to spin up too
        float push = v < .5f ? 0 : MASS * turn * accel + 1.2f * DRAG * v * v + MASS * G * (ROLL + slope);
        float watts = push * v;
        float limit = Math.min(MAX_HP, rpm < 600 ? 0 : MAX_NM * rpm / 7024f);   // no more than this engine can give: the rest is noise
        hp = Math.max(0, Math.min(limit, watts / 735.5f));
        nm = rpm < 600 ? 0 : Math.min(MAX_NM, hp * 7024f / rpm);
        if (hp > maxHp) maxHp = hp;
        if (nm > maxNm) maxNm = nm;
        coasting = watts < -1500 && rpm > 1100;
    }

    private boolean coasting;       // foot off, engine turned by the wheels: no fuel at all

    private float blockT, blockV, blockR; private double lost;   // the stretch under way: seconds, m/s where it began, engine turns, work against air, tyres and slope

    /**
     * Diesel: what is asked, plus the engine's own friction, at 46 %. « flow » is for the eye, at this moment. What is counted goes by stretches of some seconds and the work really done
     * over them: an engine never gives diesel back, so the shivers of a rounded speed, taken frame by frame, only ever add litres (2 to 3 % on a made-up road).
     */
    private void consume(float dt) {
        float own = 147 * rpm / 60 + 500, v = exact / 3.6f;
        flow = rpm < 300 || coasting ? 0 : (hp * 735.5f / .92f + own) / .46f / DIESEL;
        shownFlow += (flow - shownFlow) * Math.min(1, dt / (coasting ? .2f : .4f));
        if (dt == 0) { blockT = blockR = 0; lost = 0; blockV = v; return; }
        lost += (1.2f * DRAG * v * v + (v < .5f ? 0 : MASS * G * (ROLL + slope))) * v * dt;
        blockT += dt; blockR += rpm * dt;
        double k = speed / 3600 * dt * scale;
        gone += k; sumK = sumK * Math.exp(-k / FAR) + k; sumU *= Math.exp(-k / FAR); tripK += k;
        if (blockT < 2.4f) return;
        double work = lost + .5 * MASS * (gear == 0 ? 1.04f : 1.04f + .0025f * RATIO[gear - 1] * RATIO[gear - 1]) * (v * v - blockV * blockV), turns = blockR / blockT;
        double l = turns < 300 || work < -1500 * blockT && turns > 1100 ? 0 : (Math.max(0, Math.min(work, MAX_HP * 735.5 * blockT)) / .92 + (147 * turns / 60 + 500) * blockT) / .46 / DIESEL;
        used += l; sumU += l; level -= l * factor();
        if (tripK > 0) { tripRaw += l; tripL += l * factor(); }
        blockT = blockR = 0; lost = 0; blockV = v;
    }

    /** From our own litres to those of the dashboard when the driver has typed them, else to those of the tank. */
    private float factor() { return cal > 0 ? cal : trust(); }

    private final ArrayDeque<float[]> heights = new ArrayDeque<>();   // {metres driven, altitude}
    private float slope, driven;
    private long heightAt;
    private float shownSlope = Float.NaN;             // the same over a shorter stretch, livelier: for the eye only, the power keeps the calm one

    /** Altitude of the GPS: the slope of the last 300 m, when they are enough to believe it. */
    void altitude(double metres, long now) {
        if (!live(now)) { heights.clear(); slope = 0; shownSlope = Float.NaN; return; }
        float dt = heightAt == 0 ? 0 : (now - heightAt) / 1000f;
        if (heightAt != 0 && Math.abs(metres - lastHeight) > 20 + 10 * dt) {   // no road does that: the GPS finding its place, the slope starts again and nothing is climbed
            heights.clear(); shownSlope = Float.NaN;
            if (!Float.isNaN(calm)) { from += metres - calm; calm = (float) metres; }
        }
        lastHeight = metres;
        climb((float) metres, now);
        heightAt = now;
        if (dt > 10) { heights.clear(); shownSlope = Float.NaN; }
        driven += speed / 3.6f * Math.min(dt, 10);
        if (!heights.isEmpty() && driven - heights.peekLast()[0] < 5) return;   // standing: the altitude wanders
        heights.add(new float[]{driven, (float) metres});
        while (heights.size() > 2 && driven - heights.peek()[0] > 300) heights.remove();
        float s = driven - heights.peek()[0] < 150 ? 0 : slopeOf(heights, 5) / 1000;
        slope = Math.max(-.12f, Math.min(.12f, s));
        ArrayList<float[]> last = new ArrayList<>();
        for (Iterator<float[]> i = heights.descendingIterator(); i.hasNext(); ) { float[] q = i.next(); if (driven - q[0] > 150 && last.size() > 3) break; last.add(q); }
        if (last.get(0)[0] - last.get(last.size() - 1)[0] >= 75) shownSlope = Math.max(-.15f, Math.min(.15f, slopeOf(last, 4) / 1000));
    }

    /** Slope in %, to be shown; NaN before 75 m, or 10 s after the last position. */
    float slope(long now) { return live(now) && now - heightAt < 10_000 ? shownSlope * 100 : Float.NaN; }

    // What was climbed and gone down since the start, and the highest point. The altitude wanders by a few metres: it is calmed first, and only counts by steps of 4 m.
    private static final float STEP = 4;
    private float calm = Float.NaN, from = Float.NaN, highest = Float.NaN;
    private double up, down;
    private long calmAt;
    private double lastHeight;

    private void climb(float h, long now) {
        if (Float.isNaN(calm)) { calm = h; calmAt = now; if (Float.isNaN(from)) from = h; }
        if (speed < 3) { from += h - calm; calm = h; calmAt = now; return; }   // standing: whatever it does is not the road
        calm += (h - calm) * Math.min(1, (now - calmAt) / 4000f);
        calmAt = now;
        if (Float.isNaN(highest) || calm > highest) highest = calm;
        if (calm - from >= STEP) { up += calm - from; from = calm; } else if (from - calm >= STEP) { down += from - calm; from = calm; }
    }

    /** Metres since the start of the trip; NaN as long as the GPS has not said any altitude on the way. */
    float climbed(long now) { return !live(now) || Float.isNaN(highest) ? Float.NaN : (float) up; }
    float descended(long now) { return !live(now) || Float.isNaN(highest) ? Float.NaN : (float) down; }
    /** As the GPS counts it, like the altitudes received (see above()). */
    float highest(long now) { return live(now) ? highest : Float.NaN; }

    /** Altitude above the sea in a GGA sentence of the GPS, NaN when it has none. The one Android gives is counted from a smooth model of the Earth, tens of metres away. */
    static float sea(String nmea) {
        if (nmea == null || nmea.length() < 7 || nmea.charAt(0) != '$' || !nmea.startsWith("GGA", 3)) return Float.NaN;
        String[] p = nmea.split(",", -1);
        try { return p.length < 11 || p[6].isEmpty() || p[6].equals("0") || !p[10].equals("M") ? Float.NaN : Float.parseFloat(p[9]); }
        catch (NumberFormatException e) { return Float.NaN; }
    }

    // ---------------------------------------------------------------- tank

    /*
     * The car only tells whole litres, and the float moves by several of them on a slope, in a bend or parked askew: adding up each litre gone counted the swings (58 litres
     * in 229 km, seen in the car). So nothing is added up: the level is averaged over each kilometre, and a straight line through these averages tells how fast the tank goes
     * down against our own reckoning (used). A fill-up starts another line, with the same slope. Far apart, the swings weigh nothing.
     */
    private static final double FAR = 600;            // km remembered
    private double used, gone;                        // litres by our own reckoning, km, both since the car was first heard
    private double sumU, sumK;                        // the same, the older the lighter
    private double n, midU, midL, uu, ul, ll, all;    // the line under way: points, middle; then all the lines together, and their points
    private double goneAt, sum, time;                 // the kilometre under way
    private double level = Double.NaN;                // litres left, swings taken out
    private int next = -1;
    private long nextAt;
    private boolean halted;                           // a stop long enough for a fill-up since the last point

    private void tank(int fuel, float dt, long now) {
        if (dt == 0 || rpm < 300) { halted = true; sum = time = 0; goneAt = gone; }   // the kilometre under way may hold two levels: dropped
        if (fuel <= 0) return;
        if (litres < 0) litres = fuel;
        if (fuel != next) { next = fuel; nextAt = now; }
        if (now - nextAt >= 20_000) {                                // shown, and looked at for the reserve
            litres = fuel;
            if (!Double.isNaN(level) && Math.abs(fuel + .5 - level) > 8) { level = fuel + .5; n = 0; }   // no slope does that: filled up
        }
        if (Double.isNaN(level)) level = fuel + .5;
        if (speed < 5 || dt == 0) return;                            // parked askew, the float says nothing
        sum += (fuel + .5) * dt;
        time += dt;
        if (gone - goneAt < 1) return;
        double l = sum / time, off = l - level, keep = Math.exp(-(gone - goneAt) / FAR);
        goneAt = gone; sum = time = 0;
        if (Math.abs(off) > (halted ? 3.5 : 7)) { n = 0; level = l; } else level += off * .12;
        halted = false;
        n *= keep; uu *= keep; ul *= keep; ll *= keep; all *= keep;
        double du = used - midU, dl = l - midL;
        if (n == 0) { midU = used; midL = l; } else { midU += du / (n + 1); midL += dl / (n + 1); uu += du * du * n / (n + 1); ul += du * dl * n / (n + 1); ll += dl * dl * n / (n + 1); all++; }
        n++;
    }

    /**
     * How far our reckoning is from the tank: nothing at first, then what the line says, the sooner as the points keep close to it. Our own reckoning is held for right
     * within 26 % (.07 = .26 squared), and a slope lasts some kilometres: five neighbouring points are worth one.
     */
    private float trust() {
        double swing = all < 12 || uu <= 0 ? 16 : 5 * Math.max(.1, (ll - ul * ul / uu) / all), doubt = swing / .07;
        return (float) Math.max(.65, Math.min(1.8, (doubt - ul) / (doubt + uu)));
    }

    /** Litres for 100 km over the last hundreds of km, from 10 km on; NaN when it cannot be true for this engine. */
    float average() {
        double a = sumK < 10 ? 0 : 100 * sumU * factor() / sumK;
        return a < 3 || a > 16 ? Float.NaN : (float) a;
    }

    /** Litres for 100 km since the start of the trip, as on the dashboard; after half a km. */
    float tripAverage() { return tripK < .5 || tripL <= 0 ? Float.NaN : (float) Math.min(30, 100 * tripL / tripK); }

    /** Litres for 100 km right now; NaN when nearly standing, where it means nothing. */
    float instant(long now) { return !live(now) || speed < 10 ? Float.NaN : Math.min(30, shownFlow * factor() / (speed / 3.6f) * 100_000); }

    /** Kilometres left. */
    int range(long now) {
        float a = average();
        return Float.isNaN(a) || litres(now) < 0 || Double.isNaN(level) ? -1 : (int) Math.round(Math.max(0, level) * 100 / a);
    }

    /** 1 to 6, 0 when standing or not known. */
    int gear(long now) { return live(now) ? gear : 0; }
    float g(long now) { return live(now) ? accel / G : Float.NaN; }
    float hp(long now) { return live(now) ? hp : Float.NaN; }
    float nm(long now) { return live(now) ? nm : Float.NaN; }
    float maxHp() { return maxHp; }
    float maxNm() { return maxNm; }
    float maxRpm() { return maxRpm; }
    /** Kilometres since the start of this trip. */
    float trip() { return (float) (Math.max(0, metres()) / 1000); }

    /** km/h since the start of this trip, stops included, up to this very moment; after 100 m, before that it means nothing. */
    float recent(long now) { return live(now) ? part : Float.NaN; }

    /** One figure for thirty seconds of driving, stops on the way included, then the next one. All of it spent standing says nothing: the last one stays. */
    private void stretch(double metres, float dt) {
        partT += dt; partD += metres;
        if (partT < PART) return;
        if (partD >= 10) part = (float) (partD / partT * 3.6);
        partT = partD = 0;
    }

    float mean(long now) {
        if (!live(now) || timed < 100 || tripTime <= 0) return Float.NaN;
        double more = Math.min(now - engineAt, 1000) / 1000.;
        return (float) ((timed + speed / 3.6 * more) / (tripTime + more) * 3.6);
    }

    // ---------------------------------------------------------------- score

    /**
     * 100 at each start, then how the last minutes were driven. Every moment has its own mark: 100 when smooth, less for speeding up beyond 1 m/s2, braking beyond 1.2,
     * an engine over 2500 rpm (this diesel is at its best around 1500 to 2200) and a speed over 125 km/h. The note goes to that mark, quickly down, slowly up; standing, it waits.
     */
    private void score(float dt) {
        if (speed < 3 || dt == 0) return;
        float lose = Math.min(80, Math.max(0, accel - 1) * 32) + Math.min(90, Math.max(0, -accel - 1.2f) * 32) + Math.min(40, Math.max(0, rpm - 2500) / 25) + Math.min(30, Math.max(0, speed - 125) * 1.5f);
        float mark = Math.max(0, 100 - lose);
        score += (mark - score) * Math.min(1, dt / (mark < score ? 14 : 100));
    }

    int score(long now) { return live(now) ? Math.round(score) : -1; }

    // ---------------------------------------------------------------- timers

    /** From one speed to another. Runs by itself at every try, shown only when it is a real one; a try given up brings the last time back. */
    final class Timer {
        final float from, to, hard;    // km/h; hard: m/s² under which it is ordinary driving
        float last = Float.NaN;        // seconds
        private double start;
        private float top;
        private boolean running, shown;

        Timer(float from, float to, float hard) { this.from = from; this.to = to; this.hard = hard; }

        void step(float was, float is, long t0, long t1) {
            if (!running) {
                if (from == 0 ? was >= .5f || is < .5f : was >= from || is < from) return;
                // leaves the start speed somewhere between the two frames
                double gone = from == 0 ? Math.min(t1 - t0, is / 3.6 / 3 * 1000) : (t1 - t0) * (is - from) / (is - was);
                start = t1 - gone;
                top = is;
                running = true;
                shown = false;
            }
            float s = (float) (t1 - start) / 1000;
            top = Math.max(top, is);
            if (is < top - 5 || s > 30) { running = shown = false; return; }
            if (is >= to) {
                last = (float) (t1 - (is == was ? 0 : (t1 - t0) * (is - to) / (is - was)) - start) / 1000;
                running = shown = false;
                changed = true;
                return;
            }
            if (s > .8f && (is - from) / 3.6f / s >= hard) shown = true;
        }

        boolean running(long now) { return shown && live(now); }
        /** Seconds to show: the try under way, else the last one. */
        float value(long now) { return running(now) ? (float) (now - start) / 1000 : last; }
        void clear() { last = Float.NaN; running = shown = false; changed = true; }
    }

    final Timer hundred = new Timer(0, 100, 1);

    private void timers(float was, float is, long t0, long t1, boolean follows) {
        if (follows) hundred.step(was, is, t0, t1); else hundred.running = hundred.shown = false;
    }

    // ---------------------------------------------------------------- key, memory, diagnostic

    private long tripAt;            // time of day of the last thing known of this trip, 0 = none

    private boolean same(long clock, long then) { return then != 0 && Math.abs(clock - then) < SAME_TRIP; }

    /** Key turned; clock: the time of day in ms. What the car said before the unit slept may have changed since: to be asked again. */
    void start(long clock) {
        stateAt = alertAt = -SILENT - 1;
        calm = from = Float.NaN;    // the GPS finds its height again: what it wanders meanwhile is not climbed
        if (same(clock, tripAt)) return;
        partT = partD = 0; part = Float.NaN;
        if (mine) { score = 100; maxHp = maxNm = maxRpm = 0; } else fresh();
    }

    private void fresh() { score = 100; maxHp = maxNm = maxRpm = 0; zero = odo; tripTime = timed = tripL = tripRaw = tripK = 0; up = down = 0; highest = Float.NaN; }

    void stop() { ran = false; engineAt = stateAt = alertAt = -SILENT - 1; gear = 0; heights.clear(); slope = 0; shownSlope = Float.NaN; heightAt = 0; next = -1; }

    /** clock: the time of day in ms, to know how old this trip is when it is read again. */
    String save(long clock) {
        changed = false;
        tripAt = clock;
        StringBuilder s = new StringBuilder("5;").append(hundred.last).append(";;;;;");   // four places of the former reckoning of the tank
        for (int i = 0; i < 6; i++) s.append(i == 0 ? "" : ",").append(learnt[i]);
        s.append(';');
        for (double x : new double[]{used, gone, sumU, sumK, n, midU, midL, uu, ul, level, ll, all}) s.append(x).append(',');
        s.append(';').append(clock).append(';').append(metres()).append(';').append(tripTime).append(';').append(score).append(';').append(maxHp).append(';').append(maxNm).append(';').append(maxRpm).append(';').append(up).append(';').append(down).append(';').append(highest).append(';');
        for (double x : new double[]{odo, scale, scales, km, sure ? 1 : 0, timed, tripL, tripRaw, tripK, cal, mine ? 1 : 0}) s.append(x).append(',');
        return s.toString();
    }

    /** The trip goes on after a stop of less than two hours; later it is another one. */
    void load(String s, long clock) {
        if (s == null || !s.startsWith("2;") && !s.startsWith("3;") && !s.startsWith("4;") && !s.startsWith("5;")) return;
        try {
            String[] p = s.split(";", -1);
            float[] l = new float[6];
            String[] g = p[6].split(",");
            for (int i = 0; i < 6; i++) l[i] = Float.parseFloat(g[i]);
            double[] x = new double[12];
            x[9] = Double.NaN;
            String[] q = p[7].trim().split(s.charAt(0) >= '4' ? "," : " ");
            if (s.charAt(0) >= '4') for (int i = 0; i < 12; i++) { x[i] = Double.parseDouble(q[i]); if (i != 9 && (Double.isNaN(x[i]) || Double.isInfinite(x[i]))) return; }
            if (s.charAt(0) < '5') { double l0 = x[9]; x = new double[12]; x[9] = l0; x[2] = START_U; x[3] = START_K; }   // kept until 5.5.4 with a tank believed too soon: 7.6 litres shown for 6.0 on the dashboard
            double[] o = null;
            if (s.charAt(0) >= '5') {
                String[] e = p[18].split(",");
                o = new double[11];
                for (int i = 0; i < 11; i++) { o[i] = Double.parseDouble(e[i]); if (Double.isNaN(o[i]) || Double.isInfinite(o[i])) return; }
            }
            hundred.last = Float.parseFloat(p[1]);
            System.arraycopy(l, 0, learnt, 0, 6);
            used = x[0]; gone = goneAt = x[1]; sumU = x[2]; sumK = x[3]; n = x[4]; midU = x[5]; midL = x[6]; uu = x[7]; ul = x[8]; level = x[9]; ll = x[10]; all = x[11];
            sum = time = 0;
            halted = true;
            if (o != null) { odo = zero = o[0]; scale = o[1]; scales = (int) o[2]; km = (int) o[3]; sure = o[4] > 0; cal = (float) o[9]; mine = o[10] > 0; }
            boolean goes = p.length >= 15 && same(clock, Long.parseLong(p[8]));
            if (p.length < 15 || !goes && !mine) return;
            double m = Double.parseDouble(p[9]), sec = Double.parseDouble(p[10]);
            float n = Float.parseFloat(p[11]), w = Float.parseFloat(p[12]), c = Float.parseFloat(p[13]), e = Float.parseFloat(p[14]);
            tripAt = Long.parseLong(p[8]);
            zero = odo - m;
            if (o != null) { tripTime = sec; timed = o[5]; tripL = o[6]; tripRaw = o[7]; tripK = o[8]; } else { tripTime = sec; timed = m; }
            if (goes) { score = n; maxHp = w; maxNm = c; maxRpm = e; }
            if (p.length < 18) return;
            double climbed = Double.parseDouble(p[15]), gone = Double.parseDouble(p[16]);
            highest = Float.parseFloat(p[17]); up = climbed; down = gone;
        } catch (RuntimeException ignored) { }   // damaged: starts again from nothing
    }

    String report(long now) {
        int n = gaps.size(), sum = 0, longest = 0;
        for (Iterator<Integer> i = gaps.iterator(); i.hasNext(); ) { int g = i.next(); sum += g; longest = Math.max(longest, g); }
        StringBuilder s = new StringBuilder("Vitesse par pas de " + grain / 100f + " km/h. Messages reçus : moteur " + heard[2] + ", état " + heard[1] + ", alertes " + heard[3]);
        s.append("\nRythme : ").append(n == 0 ? "inconnu" : String.format(Locale.ROOT, "un toutes les %d ms, au plus %d ms", sum / n, longest));
        s.append("\nRapports appris (tr/min pour 1 km/h) :");
        for (int i = 0; i < 6; i++) s.append("  ").append(i + 1).append(" = ").append(learnt[i] == 0 ? "--" : String.format(Locale.ROOT, "%.1f", learnt[i]));
        s.append(String.format(Locale.ROOT, "\nEn ce moment : %.0f tr/min, %.1f km/h, %d L, pente %.1f %%, affichée %s, montée %.0f m, descente %.0f m", rpm, speed, litres, slope * 100, Double.isNaN(shownSlope) ? "--" : String.format(Locale.ROOT, "%.1f %%", shownSlope * 100), up, down));
        s.append(String.format(Locale.ROOT, "\nRéservoir : %.1f l, moyenne %.1f sur %.0f km (calcul seul %.1f, correction %.2f, réservoir %.2f, poids %.0f)", level, average(), sumK, sumK == 0 ? 0 : 100 * sumU / sumK, factor(), trust(), uu));
        s.append(String.format(Locale.ROOT, "\nTrajet : %.2f km%s, %.1f l/100, %.0f min moteur, vitesse x %.3f (%d km)%s", trip(), sure ? "" : " ≈", tripAverage(), tripTime / 60, scale, scales, mine ? ", réglé par vous" : ""));
        return s.toString();
    }
}
