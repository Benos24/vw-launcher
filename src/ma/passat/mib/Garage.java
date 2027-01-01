package ma.passat.mib;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * The car itself in the windows for the doors and the parking sensors: real pictures, on a ground drawn here with the camera of each picture.
 * As approved on 30 December 2026: v30 (doors: close in the whole middle, whole car in the window) and v33 (sensors).
 */
final class Garage {
    /** Behind the car: nearly black at night, the pale blue-grey of the car page by day. */
    static int back() { return Ui.blend(0xFF08080B, 0xFFDFE8EF); }
    private static Film doors, radar;
    private static boolean tried;
    private static final java.util.Set<Popup> SEEN = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());

    /** Slow (a long table): on another thread. */
    static void load(Context c) {
        synchronized (Garage.class) { if (tried) return; tried = true; }
        Pack d = Pack.open(c, "portes"), r = Pack.open(c, "radar");
        if (d == null || r == null || d.cams == null || r.cams == null) return;
        Runnable news = () -> { for (Popup v : SEEN) if (v != null) v.invalidate(); };
        Film fd = new Film(d, news, 12), fr = new Film(r, news, 10);
        fd.keep(Arrays.asList("C00000", "F00000"));
        fr.keep(Arrays.asList("co", "cf"));
        synchronized (Garage.class) { doors = fd; radar = fr; }
        Ui.UI.post(news);
    }
    static synchronized boolean here() { return doors != null; }
    static synchronized void again() { if (doors == null) tried = false; }

    private final Popup of;
    private final Film f;
    private final boolean sensors, small, bare;
    private final char view;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Path path = new Path();
    private final Matrix m = new Matrix();
    private Canvas c;
    private float[] cam;
    private final float[] q = new float[2];
    private float sx, sy, depth;
    private String shown;                                    // last picture that was there

    Garage(Popup v) {
        of = v;
        sensors = v.what == Popup.SENSORS;
        f = sensors ? radar : doors;
        small = v.style == Popup.SMALL;
        bare = v.style == Popup.BARE;
        view = small ? 'F' : 'C';
        SEEN.add(v);
    }

    // ---------------------------------------------------------------- what moves

    final Swing swing = new Swing();
    private final Swing next = new Swing();
    private float side = 1, stuck;                           // sensors: 0 seen from behind, 1 whole car, 2 from the front
    private int to = 1, asked = 1;
    private float askedFor;

    private static int mask(boolean[] open) { int s = 0; for (int i = 0; i < 5; i++) if (open[i]) s |= 1 << i; return s; }

    /** Comes on the screen: the door that brought it opens before the eyes. */
    void wake(Cabin cabin) { if (!sensors) { int s = mask(cabin.open); swing.jump(s & s - 1); } else { asked = -1; to = -1; } stuck = 0; }
    /** Leaves it: its pictures are given back. */
    void rest() { f.empty(); shown = null; if (!sensors) swing.jump(0); }

    boolean step(float dt, boolean first, Cabin cabin, int[] near) {
        if (sensors) return turn(dt, first, near);
        int want = mask(cabin.open);
        if (first) { if (of.sample) swing.jump(want); return swing.state() != want; }
        next.copy(swing);
        boolean moves = next.step(dt, want, f.pack.table::containsKey);
        String n = next.name(view);
        if (moves && !f.has(n) && stuck < .4f) { stuck += dt; return true; }   // never a jump: the movement waits for its first pictures
        stuck = 0;
        swing.copy(next);
        return moves;
    }

    int shutting() {
        next.copy(swing);
        int t = 0;
        while (t < 6000 && next.step(.02f, 0, f.pack.table::containsKey)) t += 20;
        return t;
    }

    private boolean turn(float dt, boolean first, int[] near) {
        if (small || bare) return false;
        boolean a = near[0] + near[1] + near[2] + near[3] > 0, b = near[4] + near[5] + near[6] + near[7] > 0;
        int t = a && b ? 1 : a ? 2 : b ? 0 : to < 0 ? 1 : to;
        if (first || to < 0) { side = to = asked = t; return false; }
        if (t != asked) { asked = t; askedFor = 0; } else askedFor += dt;
        if (asked != to && askedFor > .4f) to = asked;       // one that hesitates does not turn the car about
        if (side == to) return asked != to;
        float s = side < to ? Math.min(to, side + dt) : Math.max(to, side - dt);
        if (!f.has(name(s)) && stuck < .4f) { stuck += dt; return true; }
        stuck = 0;
        side = s;
        return true;
    }

    private String name(float s) {
        if (small) return "cf";
        if (bare) return "cs";
        int i = (int) Math.floor(s * 30 + .51f);
        return i <= 0 ? "ar" : i == 30 ? "co" : i >= 60 ? "av" : i < 30 ? "arco" + (i < 10 ? "0" : "") + i : "coav" + (i < 40 ? "0" : "") + (i - 30);
    }

    private void ahead(Cabin cabin) {
        List<String> l = new ArrayList<>();
        if (sensors) {
            l.add(name(side));
            if (to >= 0 && side != to) for (int i = 1; i < 6; i++) l.add(name(side < to ? Math.min(to, side + i / 30f) : Math.max(to, side - i / 30f)));
            else if (!small && !bare) { if (side < 1) { l.add("arco01"); l.add("arco02"); } else if (side > 1) { l.add("coav29"); l.add("coav28"); } else { l.add("arco29"); l.add("arco28"); l.add("coav01"); l.add("coav02"); } }
        } else {
            l.add(swing.name(view));
            next.copy(swing);
            int want = mask(cabin.open);
            for (int i = 0; i < 20 && l.size() < 8 && next.step(.95f / Swing.PACE / next.pace(want), want, f.pack.table::containsKey); i++) { String n = next.name(view); if (!l.contains(n)) l.add(n); }
        }
        f.frame(l);
    }

    // ---------------------------------------------------------------- drawing, on 1280 x 720

    /** Place on the screen of a point of the car, in metres: x to its left, y backwards, z up. */
    static float on(float[] cam, float x, float y, float z, float[] q) {
        float vx = cam[0] * x + cam[1] * y + cam[2] * z + cam[3], vy = cam[4] * x + cam[5] * y + cam[6] * z + cam[7], vz = cam[8] * x + cam[9] * y + cam[10] * z + cam[11], k = 272 * cam[12] / -vz;
        q[0] = 640 + k * vx - cam[13] * 544;
        q[1] = 360 - k * vy + cam[14] * 544;
        return -vz;
    }
    private void at(float x, float y) { depth = on(cam, x, y, 0, q); sx = q[0]; sy = q[1]; }

    private static int see(int col, float a) { return Math.round(255 * Math.max(0, Math.min(1, a))) << 24 | col & 0xFFFFFF; }

    void draw(Canvas canvas, Cabin cabin, float[] far, float[] there, int accent) {
        c = canvas;
        ahead(cabin);
        String n = sensors ? name(side) : swing.name(view);
        Bitmap b = f.get(n);
        if (b == null) { if (shown != null && (b = f.get(shown)) != null) n = shown; } else shown = n;
        int[] v = f.pack.table.get(n);
        if (v == null) return;
        cam = f.pack.camera(v[6]);
        if (sensors) {
            float k = cam[15], s = small || bare ? 1 : n.startsWith("arco") ? k : n.startsWith("coav") ? 1 + k : n.equals("ar") ? 0 : n.equals("av") ? 2 : 1;
            at(0, s < 1 ? 2.6f * (1 - s) : -2.4f * (s - 1));
            m.setScale(small ? 520 : 600, small ? 270 : 330);
            m.postTranslate(sx, sy);
            ground(8, 10);
            at(0, 0); float x = sx, y = sy;
            at(1, 0);
            float metre = (float) Math.hypot(sx - x, sy - y);
            soft(bumpers(.02f), .10f * metre, .55f);
            soft(bumpers(-.05f), .05f * metre, .7f);
            if (s > 0) wave.draw(c, cam, s, true, far, there, 0);
            if (s < 2) wave.draw(c, cam, s, false, far, there, 4);
        } else {
            at(0, .1f); float x = sx, y = sy;
            at(3.4f, .1f); float ax = sx - x, ay = sy - y;
            at(0, 3.9f);
            m.setValues(new float[]{ax, sx - x, x, ay, sy - y, y, 0, 0, 1});
            ground(6, 8);
            soft(BODY, 7, .85f);
            for (int i = 0; i < 4; i++) if (swing.open(i) > .02f) leaf(i, swing.open(i));
            for (int i = 0; i < 4; i++) if (swing.open(i) > .02f) swept(i, swing.open(i), accent);
            if (swing.open(4) > .02f) boot(swing.open(4), accent);
        }
        if (b != null) { p.setShader(null); p.setColor(0xFF000000); c.drawBitmap(b, v[0], 88 + v[1], p); }
    }

    private final Wave wave = new Wave();
    private static final Shader LIGHT = new RadialGradient(0, 0, 1, new int[]{0x9E686C7E, 0x5C505464, 0x003C3E4C}, new float[]{0, .45f, 1}, Shader.TileMode.CLAMP);
    private final Shader net = new RadialGradient(0, 0, 1.05f, 0x10FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP);

    private static final Shader SUN = new RadialGradient(0, 0, 1, new int[]{0xE6FFFFFF, 0x8CFFFFFF, 0x00FFFFFF}, new float[]{0, .45f, 1}, Shader.TileMode.CLAMP);
    private final Shader mesh = new RadialGradient(0, 0, 1.05f, 0x2410202E, 0x0010202E, Shader.TileMode.CLAMP);

    /** Light on the ground around the car, and its squares, that fade with it. */
    private void ground(int wide, int deep) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFFFFFFFF);
        c.save();
        c.concat(m);
        for (int i = 0; i < 2; i++) {
            float k = i == 0 ? 1 - Ui.light : Ui.light;
            if (k <= 0) continue;
            p.setAlpha(Math.round(255 * k));
            p.setShader(i == 0 ? LIGHT : SUN);
            c.drawRect(-1, -1, 1, 1, p);
        }
        c.restore();
        Shader lines = Ui.light < .5f ? net : mesh;
        lines.setLocalMatrix(m);
        p.setShader(lines);
        p.setAlpha(Math.round(255 * Math.abs(1 - 2 * Ui.light)));
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.BUTT);
        p.setStrokeWidth(1.2f);
        for (int i = -wide; i <= wide; i++) for (int w = 0; w < 2; w++) {
            float x = 0, y = 0;
            boolean from = false;
            int last = 0;
            for (int j = -deep; j <= deep; j++) {            // what is behind the camera is left out
                if (w == 0) at(i * .8f, j * .7f); else at(j * .7f, i * .8f);
                if (depth < .5f) continue;
                if (!from) { x = sx; y = sy; from = true; } else last = j;
            }
            if (last == 0 && !from) continue;
            if (w == 0) at(i * .8f, last * .7f); else at(last * .7f, i * .8f);
            if (depth >= .5f) c.drawLine(x, y, sx, sy, p);
        }
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
    }

    private static final float[] BODY = {.9f, 2.3f, .93f, 0, .88f, -2.2f, -.88f, -2.2f, -.93f, 0, -.9f, 2.3f};
    /** Outline of the car seen from above, bumpers rounded. */
    private static float[] bumpers(float g) {
        float[] o = new float[96];
        for (int i = 0; i < 48; i++) {
            boolean back = i < 24;
            float u = back ? 1 - i / 11.5f : (i - 24) / 11.5f - 1, x = Math.signum(u) * (float) Math.pow(Math.abs(u), .8);
            o[i * 2] = x * .88f;
            o[i * 2 + 1] = back ? 2.36f + g - .62f * (float) Math.pow(Math.abs(x), 3.2) : -(2.30f + g - .72f * (float) Math.pow(Math.abs(x), 3));
        }
        return o;
    }

    private static final float[] RING = {-2, -1.3f, -.7f, -.25f, .25f, .7f, 1.3f, 2}, DARK = {1, .90f, .76f, .60f, .40f, .24f, .10f, 0};

    /** A dark shape on the ground with soft edges, as a blur of so many points would leave it: rings of triangles. */
    private void soft(float[] shape, float blur, float a) {
        a *= 1 - .38f * Ui.light;
        int n = shape.length / 2, rows = RING.length;
        float[] s = new float[n * 2], v = new float[(n * rows + 1) * 2];
        int[] col = new int[n * rows + 1];
        short[] idx = new short[n * 3 + n * (rows - 1) * 6];
        float mx = 0, my = 0, area = 0;
        for (int i = 0; i < n; i++) { at(shape[i * 2], shape[i * 2 + 1]); s[i * 2] = sx; s[i * 2 + 1] = sy; mx += sx / n; my += sy / n; if (depth < .3f) return; }
        for (int i = 0; i < n; i++) { int j = (i + 1) % n; area += s[i * 2] * s[j * 2 + 1] - s[j * 2] * s[i * 2 + 1]; }
        float turn = area > 0 ? 1 : -1;
        for (int i = 0; i < n; i++) {
            int b = (i + n - 1) % n, e = (i + 1) % n;
            float ax = s[i * 2] - s[b * 2], ay = s[i * 2 + 1] - s[b * 2 + 1], bx = s[e * 2] - s[i * 2], by = s[e * 2 + 1] - s[i * 2 + 1];
            float la = Math.max(.01f, (float) Math.hypot(ax, ay)), lb = Math.max(.01f, (float) Math.hypot(bx, by)), nx = (ay / la + by / lb) * turn, ny = (-ax / la - bx / lb) * turn, l = Math.max(.01f, (float) Math.hypot(nx, ny)), miter = Math.min(1.5f, 2 / l);
            for (int r = 0; r < rows; r++) {
                int k = r * n + i;
                v[k * 2] = s[i * 2] + nx / l * miter * RING[r] * blur;
                v[k * 2 + 1] = s[i * 2 + 1] + ny / l * miter * RING[r] * blur;
                col[k] = see(0, a * DARK[r]);
            }
        }
        v[n * rows * 2] = mx; v[n * rows * 2 + 1] = my; col[n * rows] = see(0, a);
        int k = 0;
        for (int i = 0; i < n; i++) { idx[k++] = (short) (n * rows); idx[k++] = (short) i; idx[k++] = (short) ((i + 1) % n); }
        for (int r = 0; r < rows - 1; r++) for (int i = 0; i < n; i++) {
            int w = r * n + i, x = r * n + (i + 1) % n;
            for (int o : new int[]{w, x, w + n, w + n, x, x + n}) idx[k++] = (short) o;
        }
        p.setShader(null);
        p.setColor(0xFFFFFFFF);
        c.drawVertices(Canvas.VertexMode.TRIANGLES, v.length, v, 0, null, 0, col, 0, idx, 0, k, p);
    }

    // hinge of each door: side, place along the car, length
    private static final float[][] HINGE = {{1, -.915f, 1.12f}, {-1, -.915f, 1.12f}, {1, .175f, 1}, {-1, .175f, 1}};
    private static final double WIDE = 62 * Math.PI / 180;

    /** Shadow under an open door: a soft stroke. */
    private void leaf(int i, float k) {
        float[] h = HINGE[i];
        double t = WIDE * k;
        at(h[0] * .85f, h[1] + .05f); float x = sx, y = sy;
        at(h[0] * (.88f + h[2] * (float) Math.sin(t)), h[1] + h[2] * (float) Math.cos(t));
        float dx = sx - x, dy = sy - y, l = Math.max(1, (float) Math.hypot(dx, dy)), ux = dx / l, uy = dy / l;
        float[] v = new float[4 * 7 * 2];
        int[] col = new int[4 * 7];
        short[] idx = new short[3 * 6 * 6];
        for (int a = 0; a < 4; a++) for (int b = 0; b < 7; b++) {
            float d = a == 0 ? -6 : a == 1 ? 6 : a == 2 ? l - 6 : l + 10, w = (b - 3) * 6.5f;
            v[(a * 7 + b) * 2] = x + ux * d - uy * w; v[(a * 7 + b) * 2 + 1] = y + uy * d + ux * w;
            col[a * 7 + b] = see(0, a == 0 || a == 3 ? 0 : (.42f - .16f * Ui.light) * (float) Math.exp(-(b - 3) * (b - 3) / 2.6) * (b == 0 || b == 6 ? 0 : 1));
        }
        int n = 0;
        for (int a = 0; a < 3; a++) for (int b = 0; b < 6; b++) { int o = a * 7 + b; for (int z : new int[]{o, o + 1, o + 7, o + 7, o + 1, o + 8}) idx[n++] = (short) z; }
        p.setShader(null);
        p.setColor(0xFFFFFFFF);
        c.drawVertices(Canvas.VertexMode.TRIANGLES, v.length, v, 0, null, 0, col, 0, idx, 0, n, p);
    }

    private static int pale(int col) { int o = 0xFF000000; for (int s = 16; s >= 0; s -= 8) { int a = col >> s & 255; o |= a + (255 - a) * 3 / 10 << s; } return o; }

    private void edge(int accent, float v) {
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setColor(see(Ui.blend(pale(accent), accent), .9f * v));
        c.drawPath(path, p);
        p.setStyle(Paint.Style.FILL);
    }

    /** The part of the ground a door goes over, in the colour chosen. */
    private void swept(int i, float k, int accent) {
        float[] h = HINGE[i];
        at(h[0] * .905f, h[1]); float x = sx, y = sy;
        path.rewind();
        path.moveTo(x, y);
        for (int j = 0; j <= 18; j++) { double t = WIDE * k * j / 18; at(h[0] * (.905f + h[2] * (float) Math.sin(t)), h[1] + h[2] * (float) Math.cos(t)); path.lineTo(sx, sy); }
        path.close();
        at(h[0] * (.905f + h[2] * .8f), h[1] + h[2] * .5f);
        p.setColor(0xFFFFFFFF);
        p.setShader(new RadialGradient(x, y, Math.max(30, (float) Math.hypot(sx - x, sy - y) * 1.2f), see(accent, .8f * k), see(accent, .2f * k), Shader.TileMode.CLAMP));
        c.drawPath(path, p);
        edge(accent, k);
    }

    private void boot(float k, int accent) {
        path.rewind();
        for (int j = 0; j <= 16; j++) { float u = j / 8f - 1; at(.84f * u, 2.4f - .22f * u * u); if (j == 0) path.moveTo(sx, sy); else path.lineTo(sx, sy); }
        for (int j = 16; j >= 0; j--) { float u = j / 8f - 1; at(.95f * u, 2.42f + .34f * k - .24f * u * u); path.lineTo(sx, sy); }
        path.close();
        p.setShader(null);
        p.setColor(see(accent, .5f * k));
        c.drawPath(path, p);
        edge(accent, k);
    }
}
