package ma.passat.mib;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.view.animation.AnimationUtils;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * The round gauges, in two looks taken from the real Volkswagen screens: cut metal, and the white ring of the sport screen. Mockup: _maquette/jauges/v7 (j0.js, k.js).
 * What never moves on a gauge is painted once in a picture; only its needle, its scale and its digits are drawn each time.
 */
abstract class Dials extends Board {
    static final int METAL = 0, SPORT = 1;                   // preference mon_dial
    static final int NM = 0, G = 1, HP = 2, RPM = 3, CAP = 4, SLOPE = 5, ALT = 6;
    static final String[] NAMES = {"Couple \u2248", "Accélération", "Puissance \u2248", "Régime", "Boussole", "Pente \u2248", "Altitude"};
    private static final String[] UNITS = {"Nm", "g", "ch", "tr/min", "cap", "", "m"};
    private static final float[] FULL = {400, .6f, 160, 5000}, STEP = {5, .01f, 1, 50, 1, 1, 1};
    private static final int[] PLACES = {3, 4, 3, 4, 3, 2, 4};
    private static final int[][] MARKS = {{4, 5}, null, {4, 4}, {5, 5}}, SPORT_MARKS = {{8, 5}, null, {8, 4}, {5, 10}};   // large ones, small ones between two of them
    private static final float RED = 4500 / 5000f;

    int look;
    /** What is shown, NaN = nothing known: torque, g, power, rpm, heading, slope in %, altitude. */
    final float[] at = {Float.NaN, Float.NaN, Float.NaN, Float.NaN, Float.NaN, Float.NaN, Float.NaN};
    float zoom = 1;                                          // the gauges on the whole screen are larger
    boolean busy;                                            // digits are rolling: another picture is needed

    Dials(Context x, Drive drive) { super(x, drive); }

    /** Radius of a gauge at its place: on the sport screen, the middle one is larger. */
    int size(int place) { return look == SPORT ? place == 1 ? 138 : 128 : 136; }

    void dial(int kind, float x, float y, int radius) {
        float k = scale();
        c.save();
        c.translate(Math.round((x + left()) * k) / k - left(), Math.round((y + top()) * k) / k - top());   // on whole pixels: the picture stays sharp
        if (zoom != 1) c.scale(zoom, zoom);
        if (Ui.light == 0 || Ui.light == 1) {
            Bitmap b = face(kind, radius);
            float half = b.getWidth() / crisp() / 2;
            dye(Ui.WHITE);
            r.set(-half, -half, half, half);
            c.drawBitmap(b, null, r, p);
            p.setAlpha(255);
        } else still(kind, radius);   // day turns into night: every colour is on its way
        if (look == SPORT) sport(kind, radius); else metal(kind, radius);
        c.restore();
    }

    private final Map<Integer, Bitmap> faces = new HashMap<>();

    /** What never moves on that gauge. */
    Bitmap face(int kind, int radius) {
        float k = crisp();
        int key = (kind * 2 + look) * 400 + radius * 2 + (Ui.light > .5f ? 1 : 0), side = (int) Math.ceil((radius + 3) * k) * 2;
        Bitmap b = faces.get(key);
        if (b != null && b.getWidth() == side) return b;
        faces.put(key, b = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888));
        Canvas was = c;
        float v = veil;
        veil = 1;
        c = new Canvas(b);
        c.translate(side / 2f, side / 2f);
        c.scale(k, k);
        still(kind, radius);
        c = was;
        veil = v;
        b.prepareToDraw();   // sent to the graphics chip before it is needed
        return b;
    }

    private void still(int kind, int radius) { if (look == SPORT) sportFace(kind, radius); else metalFace(kind, radius); }

    // ---------------------------------------------------------------- strokes

    private static int two(int night, int byDay) { return Ui.blend(night, byDay); }
    private static double rad(double d) { return Math.toRadians(d); }

    private void round(float radius, int col) { dye(col); c.drawCircle(0, 0, radius, p); }
    private void hoop(float radius, int col, float w) { pencil(col, w); c.drawCircle(0, 0, radius, p); p.setStyle(Paint.Style.FILL); }
    private void pencil(int col, float w) { dye(col); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(w); }

    private void line(float x0, float y0, float x1, float y1, int col, float w) { dye(col); p.setStrokeWidth(w); c.drawLine(x0, y0, x1, y1, p); }
    private void ray(double deg, float r0, float r1, int col, float w) {
        float x = (float) Math.cos(rad(deg)), y = (float) Math.sin(rad(deg));
        line(x * r0, y * r0, x * r1, y * r1, col, w);
    }
    private void bow(float radius, float from, float sweep, int col, float w, boolean soft) {
        pencil(col, w);
        if (soft) p.setStrokeCap(Paint.Cap.ROUND);
        r.set(-radius, -radius, radius, radius);
        c.drawArc(r, from, sweep, false, p);
        p.setStrokeCap(Paint.Cap.BUTT);
        p.setStyle(Paint.Style.FILL);
    }
    private void poly(int col, float... q) { dye(col); trace(true, q); c.drawPath(path, p); }
    private void trace(boolean close, float... q) {
        path.rewind();
        path.moveTo(q[0], q[1]);
        for (int i = 2; i < q.length; i += 2) path.lineTo(q[i], q[i + 1]);
        if (close) path.close();
    }
    private void lit(Shader s) { dye(Ui.WHITE); p.setShader(s); }
    private static Shader down(float y0, float y1, int[] col, float[] stops) { return new LinearGradient(0, y0, 0, y1, col, stops, Shader.TileMode.CLAMP); }

    /** Text centred on x, y. */
    private void say(String s, float x, float y, float size, int weight, int col) {
        pen(size, weight);
        p.setLetterSpacing(0);
        centred(s, x, y + size * .355f, col);
    }

    // ---------------------------------------------------------------- digits

    /**
     * A figure always has the same number of places, and they never move: 87 is written 087, its first zero pale (the real screen writes 003 kW too). Read again four or five times a second;
     * only the digits that change roll, the last one first. The old one goes exactly as the new one comes: no flicker.
     */
    private static final class Digits {
        String said;
        long at, seen;
        char[] now, was;
        long[] from;
        float[] pale, waspale;
        int[] way;
    }

    /** The digits go on rolling on the other page. */
    void carry(Dials o) {
        System.arraycopy(o.digits, 0, digits, 0, 7);
        System.arraycopy(o.last, 0, last, 0, 7);
        side = o.side;
        way = o.way;
        turns.clear();
        turns.putAll(o.turns);
    }

    private static final int EVERY = 220, ROLL = 150;   // the last place to roll is done (150 + 3 x 22) before the next figure
    private final Digits[] digits = new Digits[7];
    private final float[] last = new float[7];
    { Arrays.fill(last, Float.NaN); }

    /** The figure of a gauge as it is written, "--" when nothing is known. It only changes when the value has really moved. */
    String shown(int kind) {
        float v = at[kind], s = STEP[kind];
        if (Float.isNaN(v)) { last[kind] = Float.NaN; return "--"; }
        v = kind == G || kind == SLOPE ? Math.abs(v) : kind == CAP ? (v % 360 + 360) % 360 : Math.max(0, v);
        if (Float.isNaN(last[kind]) || Math.abs(v - last[kind]) >= s * .7f || v == 0) last[kind] = Math.round(v / s) * s;
        if (kind == G) return n(last[kind], 2);
        int whole = Math.round(last[kind]);
        return String.valueOf(kind == CAP ? whole % 360 : whole);
    }

    private static boolean leads(String s, int j) {
        for (int i = 0; i <= j; i++) if (s.charAt(i) != '0' || i == s.length() - 1 || s.charAt(i + 1) == ',') return false;
        return true;
    }

    private void roll(int kind, float x, float y, float size, int col, String after) {
        String s = shown(kind);
        if (s.equals("--")) { digits[kind] = null; say(s, x, y, size, 600, col); return; }
        while (s.length() < PLACES[kind]) s = "0" + s;
        int n = s.length();
        long now = AnimationUtils.currentAnimationTimeMillis();
        Digits d = digits[kind];
        if (d == null || d.said.length() != n || now - d.seen > 500 || drive == null) {
            d = digits[kind] = new Digits();
            d.said = s;
            d.at = d.seen = now;
            d.now = s.toCharArray();
            d.was = s.toCharArray();
            d.from = new long[n];
            d.pale = new float[n];
            d.waspale = new float[n];
            d.way = new int[n];
            for (int j = 0; j < n; j++) d.pale[j] = leads(s, j) ? 1 : 0;
        }
        float gone = (now - d.seen) / 1000f;
        d.seen = now;
        if (!s.equals(d.said)) {
            if (now - d.at < EVERY) busy = true;
            else {
                float up = value(s) - value(d.said);
                if (kind == CAP) up = (up + 540) % 360 - 180;
                for (int j = 0; j < n; j++) if (s.charAt(j) != d.now[j]) {
                    d.was[j] = d.now[j];
                    d.now[j] = s.charAt(j);
                    d.waspale[j] = d.pale[j];
                    d.way[j] = up >= 0 ? 1 : -1;
                    d.from[j] = now + (n - 1 - j) * 22;
                }
                d.said = s;
                d.at = now;
            }
        }
        pen(size, 600);
        p.setLetterSpacing(0);
        float cw = p.measureText("0") * .97f, dw = p.measureText(",") * 1.05f, all = 0;
        for (int j = 0; j < n; j++) all += d.now[j] == ',' ? dw : cw;
        float px = x - all / 2, base = y + size * .355f;
        for (int j = 0; j < n; j++) {
            float w = d.now[j] == ',' ? dw : cw, m = px + w / 2, q = d.was[j] == d.now[j] || d.from[j] == 0 ? 1 : Math.max(0, Math.min(1, (now - d.from[j]) / (float) ROLL));
            px += w;
            float to = leads(d.said, j) ? 1 : 0;
            if (q < 1) { d.pale[j] = to; busy = true; }
            else if (d.pale[j] != to) { d.pale[j] += (to - d.pale[j]) * (1 - (float) Math.exp(-gone / .07f)); if (Math.abs(to - d.pale[j]) < .01f) d.pale[j] = to; else busy = true; }
            if (q >= 1) { digit(d.now[j], m, base, 1 - .8f * d.pale[j], col); d.was[j] = d.now[j]; continue; }
            q = q * q * q * (q * (6 * q - 15) + 10);
            float h = size * .78f * d.way[j], f = (float) Math.cos(q * Math.PI / 2);
            digit(d.was[j], m, base - h * q, f * f * (1 - .8f * d.waspale[j]), col);
            digit(d.now[j], m, base + h * (1 - q), (1 - f * f) * (1 - .8f * d.pale[j]), col);
        }
        if (after.equals("%")) say(after, x + all / 2 + size * .36f, y + size * .09f, size * .58f, 600, col);
        else if (!after.isEmpty()) say(after, x + all / 2 + size * .19f, y - size * .05f, size * .82f, 600, col);
    }

    private static float value(String s) { return Float.parseFloat(s.replace(',', '.')); }

    private static final String[] TEN = {"0", "1", "2", "3", "4", "5", "6", "7", "8", "9"};

    private void digit(char ch, float x, float y, float strong, int col) {
        if (strong < .01f) return;
        float v = veil;
        veil *= strong;
        centred(ch >= '0' && ch <= '9' ? TEN[ch - '0'] : String.valueOf(ch), x, y, col);
        veil = v;
    }

    /** The figure of a tile: when it changes, only the places that differ roll; all of it when it gets longer or shorter. */
    private static final class Turn { String now = "", was; long from, seen; }
    private final Map<String, Turn> turns = new HashMap<>();

    void turning(String name, String s, String unit, float size, float small, float mid, float y, int col) {
        long now = AnimationUtils.currentAnimationTimeMillis();
        Turn t = turns.get(name);
        if (t == null) turns.put(name, t = new Turn());
        if (!s.equals(t.now)) { t.was = now - t.seen > 500 || s.equals("--") || t.now.equals("--") ? null : t.now; t.now = s; t.from = now; }
        t.seen = now;
        float q = (now - t.from) / (float) ROLL;
        if (drive == null || t.was == null || q >= 1) { t.was = null; figure(s, unit, size, small, mid, y, col); return; }
        busy = true;
        q = soft(q, 0, 1);
        float in = (float) Math.sin(q * Math.PI / 2), v = veil, h = size * .6f;
        in *= in;
        if (t.was.length() != s.length()) {
            veil = v * (1 - in); figure(t.was, unit, size, small, mid, y - h * q, col);
            veil = v * in; figure(s, unit, size, small, mid, y + h * (1 - q), col);
            veil = v;
            return;
        }
        float left = mid - wide(s, unit, size, small) / 2;
        pen(size, 700);
        even(true);
        float w = p.measureText(s);
        for (int i = 0; i < s.length(); i++) {
            float x = left + p.measureText(s, 0, i);
            char a = t.was.charAt(i), b = s.charAt(i);
            if (a == b) { write(String.valueOf(b), x, y, col); continue; }
            veil = v * (1 - in); write(String.valueOf(a), x, y - h * q, col);
            veil = v * in; write(String.valueOf(b), x, y + h * (1 - q), col);
            veil = v;
        }
        even(false);
        pen(small, 700);
        write(unit, left + w + 5, y, mix(INK));
    }

    // ---------------------------------------------------------------- shared by both looks

    private static int blue() { int a = Ui.chosen(); return two(Ui.tone(0xFF2B84F2, a), Ui.tone(0xFF0A6FE0, a)); }
    private static int red() { return two(0xFFFF2A3C, 0xFFE0001F); }
    float grown = 1;                                         // the page has just come up: its needles rise from nothing to where they belong
    private float part(int kind) { return Math.max(0, Math.min(1, or0(at[kind]) / FULL[kind])) * grown; }

    // Acceleration: the mark goes down when the car pulls, up when it brakes, as the weight of the driver does
    private int side = 1;
    private int pull() { float g = or0(at[G]); if (g > .02f) side = 1; else if (g < -.02f) side = -1; return side * 90; }
    private float force() { return Math.min(1, Math.abs(or0(at[G])) / FULL[G]) * grown; }

    private void rays(float r0, float r1, int dir, float v) {
        int ink = two(0xFFFFFFFF, 0xFF0C1A23) & 0xFFFFFF;
        float low = .07f + .02f * Ui.light, more = .4f + .02f * Ui.light;
        for (int a = 0; a < 360; a += 3) {
            float close = Math.max(0, 1 - Math.abs((a - dir + 540) % 360 - 180) / 52f) * Math.min(1, v * 2.5f);
            ray(a, r0, r0 + (r1 - r0) * (.5f + .5f * close), Math.round(255 * (low + more * close)) << 24 | ink, 1.6f);
        }
    }

    private void mark(float radius, int dir, float v, float w) {
        float s = Math.min(1, v * 9);
        if (s <= 0) return;
        bow(radius, dir - 24, 48, Math.round(255 * s) << 24 | red() & 0xFFFFFF, w, true);
    }

    private int way;
    /** Where the road goes. */
    private String way() {
        float s = at[SLOPE];
        if (Float.isNaN(s)) return "GPS";
        if (Math.abs(s) < .5f) way = 0; else if (Math.abs(s) > .8f) way = s > 0 ? 1 : -1;
        return way > 0 ? "montée" : way < 0 ? "descente" : "plat";
    }

    /** The road crosses the gauge and leans; the right side is the front of the car. 15 % = 36 degrees here: the real 8.5 would hardly be seen. */
    private void road(float radius, float in, float out, int ink) {
        boolean none = Float.isNaN(at[SLOPE]);
        c.save();
        c.rotate(-Math.max(-15, Math.min(15, or0(at[SLOPE]))) * 2.4f);
        int a = none ? two(0x33FFFFFF, 0x260C1A23) : two(0x9E2B84F2, 0x6B0A6FE0), b = none ? two(0x1AFFFFFF, 0x140C1A23) : two(0x422B84F2, 0x330A6FE0), d = none ? two(0x0AFFFFFF, 0x080C1A23) : two(0x1A2B84F2, 0x140A6FE0);
        lit(down(0, out, new int[]{a, b, d}, new float[]{0, .55f, 1}));
        r.set(-out, -out, out, out);
        c.drawArc(r, 0, 180, false, p);
        p.setShader(null);
        if (none) ink = ink & 0xFFFFFF | 0x80000000;
        for (int z = -1; z < 2; z += 2) {
            line(z * (in - 2), 0, z * out * .86f, 0, two(0xFF0A0E12, 0xFFF4F9FC), radius * .075f);
            p.setStrokeCap(Paint.Cap.ROUND);
            line(z * (in - 2), 0, z * out * .85f, 0, ink, radius * .036f);
            p.setStrokeCap(Paint.Cap.BUTT);
        }
        c.restore();
    }

    private void roadMarks(float radius, float out, int ink, int small) {
        for (int z = 0; z < 360; z += 180) for (float s = -15; s <= 15; s += 2.5f) { boolean big = s % 5 == 0; ray(z + s * 2.4f, out * (big ? .88f : .93f), out, big ? ink : small, radius * (big ? .032f : .017f)); }
    }

    private void pointer(float x0, float x1, float half) {   // blue, on the left and on the right
        for (int z = -1; z < 2; z += 2) poly(blue(), z * x0, -half, z * x0, half, z * x1, 0);
    }

    // ---------------------------------------------------------------- sport

    private static int white() { return two(0xFFFFFFFF, 0xFF13212A); }
    private static final float HOLE = .585f;

    private void sportFace(int kind, float radius) {
        int ink = white(), faint = two(0x24FFFFFF, 0x210C1A23);
        lit(new RadialGradient(0, 0, radius, new int[]{two(0xFF0B0E11, 0xFFFFFFFF), two(0xFF0B0E11, 0xFFEEF4F8), two(0xFF0E1216, 0xFFE1EAF0), two(0xFF1B2026, 0xFFD3DFE7)}, new float[]{0, .58f, .8f, 1}, Shader.TileMode.CLAMP));
        c.drawCircle(0, 0, radius, p);
        p.setShader(null);
        hoop(radius * .79f, faint, 1.5f);
        hoop(radius - 2.5f, two(0xFFEDF0F3, 0xFF43555F), 5);
        hoop(radius - 6.5f, two(0x38FFFFFF, 0x29142834), 2);
        float in = radius * HOLE;
        if (kind == G) for (int i = 0; i < 4; i++) { c.save(); c.rotate(i * 90); needle(in, radius * .9f, ink); c.restore(); }
        else if (kind == SLOPE) roadMarks(radius, radius * .905f, ink, ink);
        else if (kind < CAP) {
            int[] m = SPORT_MARKS[kind];
            int all = m[0] * m[1];
            for (int i = 0; i <= all; i++) {
                boolean big = i % m[1] == 0;
                if (kind == RPM && i >= RED * all) continue;
                ray(150 + 240.0 * i / all, radius * (big ? .835f : .852f), radius * .905f, ink, radius * (big ? .036f : .017f));
            }
            if (kind == RPM) bow(radius * .873f, 150 + 240 * RED, 240.6f - 240 * RED, red(), radius * .066f, false);
        }
    }

    /** Comes out of the circle in the middle: a foot of two steps, then a point. */
    private void needle(float in, float end, int col) {
        poly(col, in - 1, -6.5f, in + 9, -5.2f, in + 9, 5.2f, in - 1, 6.5f);
        poly(col, in + 10, -4.4f, end, -1.3f, end, 1.3f, in + 10, 4.4f);
        line(in + 9.5f, -6, in + 9.5f, 6, two(0xFF0B0E11, 0xFFEEF4F8), 1.4f);
    }

    private void sport(int kind, float radius) {
        int ink = white();
        float in = radius * HOLE;
        if (kind == G) { float v = force(); int d = pull(); rays(radius * .62f, radius * .86f, d, v); mark(in + 7 + (radius * .86f - in - 7) * v, d, v, 8); }
        else if (kind == SLOPE) { road(radius, in, radius * .905f, ink); round(in, two(0xFF0B0E11, 0xFFFAFCFD)); }
        else if (kind == CAP) {   // the rose turns, the blue mark stays
            c.save();
            c.rotate(-or0(at[CAP]) - 90);
            for (int d = 0; d < 360; d += 5) {
                if (d % 90 == 0) { c.save(); c.rotate(d); c.translate(radius * .8f, 0); c.rotate(90); say("NESO".substring(d / 90, d / 90 + 1), 0, 0, radius * .15f, 700, ink); c.restore(); }
                else if (d % 90 > 5 && d % 90 < 85) { boolean big = d % 45 == 0; ray(d, radius * (big ? .79f : .85f), radius * .905f, ink, radius * (big ? .036f : .017f)); }
            }
            c.restore();
            poly(blue(), -radius * .085f, -radius * .985f, radius * .085f, -radius * .985f, 0, -radius * .86f);
        } else if (kind == ALT) {   // as on the real altimeter: the scale goes by on both sides, the blue marks stay
            if (!Float.isNaN(at[ALT])) {
                float h = at[ALT], v = veil;
                for (int m = (int) Math.floor((h - 70) / 10) * 10; m <= h + 70; m += 10) {
                    float y = (h - m) * radius * .0098f, f = 1 - Math.abs(y) / (radius * .64f);
                    if (f <= 0) continue;
                    boolean big = m % 50 == 0;
                    float far = (float) Math.sqrt(Math.max(0, radius * radius * .8f - y * y)), x1 = Math.min(radius * .8f, far), x0 = Math.max(radius * (big ? .64f : .69f), (float) Math.sqrt(Math.max(0, in * in - y * y)) + radius * .05f);
                    if (x1 - x0 < radius * .05f) continue;
                    veil = v * Math.min(1, f * 1.7f);
                    for (int z = -1; z < 2; z += 2) line(z * x0, y, z * x1, y, ink, radius * (big ? .036f : .017f));
                }
                veil = v;
            }
            pointer(radius * .985f, radius * .86f, radius * .085f);
        } else { c.save(); c.rotate(150 + 240 * part(kind)); needle(in, radius * .88f, ink); c.restore(); }
        String u = kind == SLOPE ? way() : UNITS[kind];
        boolean none = Float.isNaN(at[kind]);
        roll(kind, none ? 0 : kind == CAP ? -radius * .05f : kind == SLOPE ? -radius * .13f : 0, -radius * .055f, radius * (kind == RPM || kind == ALT ? .345f : kind == G ? .4f : kind == CAP ? .37f : .45f), ink, kind == CAP ? "°" : kind == SLOPE ? "%" : "");
        say(u, 0, radius * .3f, radius * (u.length() > 3 ? .13f : .155f), 700, ink);
        hoop(in, two(0xFFD5DADF, 0xFF6A7C87), 2.6f);
    }

    // ---------------------------------------------------------------- cut metal

    private static final float CORE = .46f, INNER = .835f;

    private static int ink() { return two(0xFFFFFFFF, 0xFF0F1D26); }
    private static int edge() { return two(0xFFDFE1E5, 0xFF4E616C); }
    private static int fine() { return two(0xFFC9C8CE, 0xFF3A4C57); }

    private Shader mesh;
    private float meshAt = -1;

    /** The fine weave in the middle of a gauge. */
    private Shader mesh() {
        if (meshAt != Ui.light) {
            int a = two(0xFF1B1A1E, 0xFFF4F8FB), b = two(0xFF0D0C0F, 0xFFDCE6ED);
            int[] q = new int[16];
            for (int i = 0; i < 16; i++) q[i] = i % 4 < 2 == i / 4 < 2 ? b : a;
            mesh = new BitmapShader(Bitmap.createBitmap(q, 4, 4, Bitmap.Config.ARGB_8888), Shader.TileMode.REPEAT, Shader.TileMode.REPEAT);
            meshAt = Ui.light;
        }
        return mesh;
    }

    /** Outline: whole, notched at the top (compass) or cut in two (altitude). */
    private static Path outline(int kind, float radius, float core) {
        Path q = new Path();
        android.graphics.RectF out = new android.graphics.RectF(-radius, -radius, radius, radius);
        if (kind == CAP) { q.arcTo(out, -80.5f, 341, true); q.lineTo(0, -radius * .79f); q.close(); }
        else if (kind == ALT) {
            float h = radius * .075f, i = (float) Math.toDegrees(Math.asin(h / core)), x = core * (float) Math.cos(rad(i));
            android.graphics.RectF in = new android.graphics.RectF(-core, -core, core, core);
            for (int s = -1; s < 2; s += 2) {
                q.arcTo(out, s < 0 ? 189.5f : 170.5f, s < 0 ? 161 : -161, true);
                q.lineTo(radius * .83f, s * h);
                q.lineTo(x, s * h);
                q.arcTo(in, s < 0 ? -i : i, s < 0 ? -(180 - 2 * i) : 180 - 2 * i, false);
                q.lineTo(-radius * .83f, s * h);
                q.close();
            }
        } else q.addCircle(0, 0, radius, Path.Direction.CW);
        return q;
    }

    private void boat(float r0, float r1, float w) {
        float m = r0 + (r1 - r0) * .3f;
        poly(ink(), r1, -w * .36f, m, -w / 2, m, w / 2, r1, w * .36f);
        poly(two(0xFFA9A7AE, 0xFF5F737F), m, -w / 2, r0, -w * .32f, r0, w * .32f, m, w / 2);
    }

    private void core(float core, boolean notch) {
        path.rewind();
        if (notch) { r.set(-core, -core, core, core); path.arcTo(r, -83, 346, true); path.lineTo(0, -core * .86f); path.close(); } else path.addCircle(0, 0, core, Path.Direction.CW);
        lit(mesh());
        c.drawPath(path, p);
        p.setShader(null);
        pencil(edge(), 2.8f);
        c.drawPath(path, p);
        p.setStyle(Paint.Style.FILL);
    }

    private void metalFace(int kind, float radius) {
        float core = radius * CORE, in = radius * INNER;
        Path shape = outline(kind, radius - 1.5f, core);
        c.save();
        c.clipPath(shape);
        round(radius, two(0xFF0A0A0C, 0xFFF7FAFC));
        lit(down(-radius * .945f, radius * .945f, new int[]{two(0xFF97939B, 0xFFFFFFFF), two(0xFF5D5961, 0xFFD9E3EA), two(0xFF39363C, 0xFFA9BBC7), two(0xFF514E55, 0xFFC2D0D9), two(0xFFB4B0B8, 0xFFF7FAFC)}, new float[]{0, .22f, .55f, .82f, 1}));
        c.drawCircle(0, 0, radius * .945f, p);
        lit(down(-in, in, new int[]{two(0xFF26242A, 0xFF8FA3B0), two(0xFF77737B, 0xFFC9D6DE), two(0xFFD8D5DC, 0xFFFFFFFF)}, null));
        c.drawCircle(0, 0, in + 2.5f, p);
        lit(new RadialGradient(0, 0, in, new int[]{two(0xFF121114, 0xFFFFFFFF), two(0xFF17161A, 0xFFFBFDFE), two(0xFF2A282D, 0xFFEDF3F7), two(0xFF565159, 0xFFCFDCE5), two(0xFF4A464D, 0xFFDCE6ED), two(0xFF1B1A1E, 0xFFB3C4CF)}, new float[]{0, .5f, .58f, .7f, .9f, 1}, Shader.TileMode.CLAMP));
        c.drawCircle(0, 0, in, p);
        p.setShader(null);
        c.restore();
        if (kind == ALT) {
            if (Ui.light < 1) {   // night: a dark window down the middle, as wide as the drums
                float v = veil, w = radius * .42f;
                veil = v * (1 - Ui.light);
                c.save();
                c.clipPath(shape);
                path.rewind();
                path.addCircle(0, 0, in, Path.Direction.CW);
                c.clipPath(path);
                dye(0xFF0C0B0E);
                c.drawRect(-radius, -radius, radius, radius, p);
                lit(mesh());
                c.drawRect(-w, -radius, w, radius, p);
                lit(new LinearGradient(-w, 0, w, 0, new int[]{0x99000000, 0, 0, 0x99000000}, new float[]{0, .14f, .86f, 1}, Shader.TileMode.CLAMP));
                c.drawRect(-w, -radius, w, radius, p);
                p.setShader(null);
                c.restore();
                veil = v;
            }
            round(core - 1, two(0xFF060608, 0xFFFAFCFD));
            float v = veil;
            if (Ui.light > 0) { veil = v * Ui.light; lit(mesh()); c.drawCircle(0, 0, core - 1, p); p.setShader(null); }
            if (Ui.light < 1) {
                veil = v * (1 - Ui.light);
                float w = radius * .155f, h = radius * .33f;
                lit(down(-h / 2, h / 2, new int[]{0xFF060608, 0xFF34323A, 0xFF060608}, null));
                for (int i = 0; i < 4; i++) c.drawRect((i - 2) * w + 1, -h / 2, (i - 1) * w - 1, h / 2, p);
                p.setShader(null);
            }
            veil = v;
            say("m", 0, radius * .62f, radius * .15f, 600, ink());
        } else if (kind == G) {
            for (int i = 0; i < 4; i++) { c.save(); c.rotate(i * 90); boat(radius * .54f, radius * .78f, radius * .05f); c.restore(); }
            core(core, false);
            say("g", 0, radius * .25f, radius * .16f, 600, ink());
        } else if (kind == SLOPE) roadMarks(radius, in, ink(), fine());
        else if (kind == CAP) core(core, true);
        else {
            int[] m = MARKS[kind];
            int all = m[0] * m[1];
            if (kind == RPM) {
                float f = 135 + 270 * RED;
                bow(radius * .7f, f + 1.15f, 270 * (1 - RED) - 4.3f, two(0xFFF5303F, 0xFFE0001F), radius * .075f, false);
                bow(radius * .785f, f, 270 * (1 - RED), two(0xFFF5303F, 0xFFE0001F), radius * .026f, false);
            }
            for (int i = 0; i <= all; i++) {
                c.save();
                c.rotate(135 + 270f * i / all);
                if (i % m[1] == 0) boat(radius * .54f, radius * .755f, radius * .05f);
                else if (kind != RPM || i <= RED * all) line(radius * .68f, 0, radius * .755f, 0, fine(), 2.2f);
                c.restore();
            }
            core(core, false);
            say(UNITS[kind], 0, radius * .64f, radius * .135f, 600, ink());
        }
        pencil(edge(), 3);
        c.drawPath(shape, p);
        p.setStyle(Paint.Style.FILL);
        if (kind == CAP) poly(blue(), -radius * .092f, -radius * .985f, radius * .092f, -radius * .985f, 0, -radius * .845f);
        if (kind == ALT) pointer(radius * .985f, radius * .845f, radius * .085f);
    }

    private void metal(int kind, float radius) {
        float core = radius * CORE, in = radius * INNER;
        int ink = ink();
        if (kind == G) { float v = force(); int d = pull(); rays(radius * .5f, radius * .8f, d, v); mark(core + 9 + (radius * .76f - core - 9) * v, d, v, 9); roll(G, 0, -radius * .05f, radius * .3f, ink, ""); }
        else if (kind == SLOPE) {
            road(radius, core, in, ink);
            core(core, false);
            roll(SLOPE, Float.isNaN(at[SLOPE]) ? 0 : -radius * .1f, -radius * .05f, radius * .32f, ink, "%");
            say(way(), 0, radius * .24f, radius * .115f, 600, ink);
        } else if (kind == CAP) {
            c.save();
            c.rotate(-or0(at[CAP]) - 90);
            for (int i = 0; i < 32; i++) {
                c.save();
                c.rotate(i * 11.25f);
                if (i % 16 == 0) { c.translate(radius * .665f, 0); c.rotate(90); say(i == 0 ? "N" : "S", 0, 0, radius * .155f, 600, ink); }
                else if (i % 8 == 0) boat(radius * .56f, radius * .78f, radius * .05f);
                else if (i % 4 == 0) for (int z = -1; z < 2; z += 2) line(radius * .56f, z * radius * .022f, radius * .78f, z * radius * .022f, ink, 2.4f);
                else line(radius * (i % 2 == 1 ? .68f : .62f), 0, radius * .78f, 0, fine(), 2);
                c.restore();
            }
            c.restore();
            roll(CAP, Float.isNaN(at[CAP]) ? 0 : -radius * .03f, 0, radius * .27f, ink, "°");
        } else if (kind == ALT) {
            if (Float.isNaN(at[ALT])) { say("--", 0, 0, radius * .225f, 600, ink); return; }
            float h = at[ALT], v = veil;
            for (int m = (int) Math.floor((h - 70) / 10) * 10; m <= h + 70; m += 10) {
                float y = (h - m) * radius * .0098f, f = 1 - Math.abs(y) / (radius * .6f);
                if (f <= 0 || m < -60) continue;
                boolean big = m % 50 == 0;
                float x0 = radius * (big ? .55f : .62f), x1 = Math.min(radius * .77f, (float) Math.sqrt(Math.max(0, in * in - y * y)) - radius * .05f);
                if (x1 - x0 < radius * .09f) continue;
                veil = v * Math.min(1, f * 1.5f);
                for (int z = -1; z < 2; z += 2) {
                    if (!big) { line(z * x0, y, z * x1, y, fine(), 1.8f); continue; }
                    c.save();
                    c.translate(0, y);
                    if (z < 0) c.scale(-1, 1);
                    boat(x0, x1, radius * .052f);
                    c.restore();
                }
            }
            veil = v;
            drums(radius, ink);
        } else {
            c.save();
            c.rotate(135 + 270 * part(kind));
            float w = radius * .046f, o = radius * .8f, q = core - radius * .03f, far = core + radius * .1f;   // cut in metal, in its own notch
            poly(two(0xFF1A191D, 0xFFE9F0F4), q - 6, -w - 5, far, -w - 5, o + 5, 0, far, w + 5, q - 6, w + 5);
            trace(false, core + radius * .05f, -w - 4.5f, q - 3, -w - 4.5f, q - 9, 0, q - 3, w + 4.5f, core + radius * .05f, w + 4.5f);
            pencil(edge(), 2.2f);
            c.drawPath(path, p);
            p.setStyle(Paint.Style.FILL);
            poly(ink, q, -w * .8f, core + radius * .14f, -w, o, 0, core + radius * .14f, w, q, w * .8f);
            c.restore();
            roll(kind, 0, -1, radius * (kind == RPM ? .29f : .35f), ink, "");
        }
    }

    /** Altitude: digits on drums, each one starts to turn when the one after it passes nine. */
    private void drums(float radius, int ink) {
        float w = radius * .155f, h = radius * .33f, size = radius * .225f, alt = Math.max(0, at[ALT]);
        c.save();
        c.clipRect(-2 * w - 3, -h * .62f, 2 * w + 3, h * .62f);
        pen(size, 600);
        p.setLetterSpacing(0);
        for (int i = 0, ten = 1000; i < 4; i++, ten /= 10) {
            float q = alt / ten, rest = q % 1, low = ten == 1 ? rest : Math.max(0, rest * ten - (ten - 1)), u = low * low * (3 - 2 * low);
            int d = (int) q % 10;
            for (int next = 0; next < 2; next++) {
                float o = next - u, f = (float) Math.cos(Math.min(1, Math.abs(o)) * Math.PI / 2);
                int g = (d + next) % 10;
                digit((char) ('0' + g), (i - 1.5f) * w, o * h * .78f + size * .355f, f * f * (g == 0 && i < 3 && alt < ten ? .22f : 1), ink);
            }
        }
        c.restore();
    }
}
