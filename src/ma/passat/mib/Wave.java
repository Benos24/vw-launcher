package ma.passat.mib;

import android.graphics.Canvas;
import android.graphics.Paint;

/** The five lines and the wave of the parking sensors on the ground, as in the mockup approved on 30 December 2026 (v33, lignes.js): the crest lies on a line, one line a level. */
final class Wave {
    private static final int N = 56;
    // place of the first line along the bumper, for the three views (rear, whole car, front), five points from the right of the car to its left; then what the last line has become
    private static final float[][] AV = {{.70f, .38f, .20f, .11f, 0}, {.64f, .37f, .19f, .08f, -.03f}, {.33f, .445f, .46f, .445f, .33f}},
            AR = {{-.14f, -.17f, -.20f, -.17f, -.14f}, {.74f, .43f, .23f, .08f, -.06f}, {.74f, .44f, .28f, .10f, -.04f}},
            AV5 = {AV[0], {.24f, .20f, .19f, .15f, .08f}, AV[2]}, AR5 = {AR[0], {.24f, .21f, .20f, .15f, .08f}, AR[2]};
    private static final float[] STEP = {.25f, .20f, .20f}, LEVEL = {1, 1, 2, 3, 3, 4, 4, 5, 5, 5}, BACK = {1, 3, 5, 7.5f, 10}, STOPS = {1, 3, 5, 8, 10};
    private static final int[] HUE = {0xFF2438, 0xFF3A2A, 0xFF8A1E, 0xFFC23D, 0xFFCB4D}, BY_DAY = {0xE0102C, 0xE82A10, 0xF07000, 0xE89A00, 0xE0A000};
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float[] first = new float[N + 1], last = new float[N + 1], n = new float[N + 1], on = new float[N + 1], q = new float[2], line = new float[(N + 1) * 2], out = new float[(N + 1) * 2], xy = new float[(N + 1) * 32];
    private final int[] col = new int[(N + 1) * 16], hue = new int[N + 1];
    private final short[] idx = new short[N * 15 * 6];
    private float[] cam;
    private float step;

    static float mix(float a, float b, float k) { return a + (b - a) * k; }
    static float clip(float x) { return Math.max(0, Math.min(1, x)); }
    static float so(float x, float a, float b) { float k = clip((x - a) / (b - a)); return k * k * (3 - 2 * k); }

    /** 1 to 10 of the car → 1 to 5, a line each. */
    static float level(float v) { float u = clip((v - 1) / 9) * 9; int i = Math.min(8, (int) u); return mix(LEVEL[i], LEVEL[i + 1], u - i); }
    /** Colour of a line, 0xRRGGBB. */
    static int colour(float line) {
        float u = Math.max(0, Math.min(4, line - 1));
        int i = Math.min(3, (int) u);
        float v = mix(BACK[i], BACK[i + 1], u - i);
        for (i = 1; i < 4 && v > STOPS[i]; i++) { }
        float k = clip((v - STOPS[i - 1]) / (STOPS[i] - STOPS[i - 1]));
        return blend(blend(HUE[i - 1], HUE[i], k), blend(BY_DAY[i - 1], BY_DAY[i], k), Ui.light);
    }
    private static int blend(int a, int b, float k) { int o = 0; for (int s = 16; s >= 0; s -= 8) o |= Math.round(mix(a >> s & 255, b >> s & 255, k)) << s; return o; }
    private static int see(int c, float a) { return Math.round(255 * clip(a)) << 24 | c & 0xFFFFFF; }

    /** Curve through five points at -1, -.5, 0, .5, 1, never beyond them. */
    private static float through(float[] y, float s) {
        float u = (s + 1) * 2;
        int i = Math.max(0, Math.min(3, (int) u));
        float t = clip(u - i), a = slope(y, i), b = slope(y, i + 1);
        return y[i] * (2 * t * t * t - 3 * t * t + 1) + a * (t * t * t - 2 * t * t + t) + y[i + 1] * (3 * t * t - 2 * t * t * t) + b * (t * t * t - t * t);
    }
    private static float slope(float[] y, int i) {
        if (i == 0) return (y[1] - y[0]) * .6f;
        if (i == 4) return (y[4] - y[3]) * .6f;
        float a = y[i] - y[i - 1], b = y[i + 1] - y[i];
        return a * b <= 0 ? 0 : 2 * a * b / (a + b);
    }

    private float away(int i, float line) { return mix(first[i], last[i], (line - 1) / 4) + (line - 1) * step; }

    private void at(boolean front, int i, float d, float z) {
        float s = i * 2f / N - 1;
        double a = s * 52 * Math.PI / 180;
        float x = (float) (.84 * s + Math.sin(a) * d), y = (float) ((front ? 2.33 - .46 * s * s : 2.40 - .30 * s * s) + Math.cos(a) * d);
        Garage.on(cam, x, front ? -y : y, z, q);
    }

    private void put(int row, int i, float x, float y, int c) { int v = row * (N + 1) + i; xy[v * 2] = x; xy[v * 2 + 1] = y; col[v] = c; }

    private void sheet(Canvas c, int rows) {
        int k = 0;
        for (int r = 0; r < rows - 1; r++) for (int i = 0; i < N; i++) {
            int a = r * (N + 1) + i, b = a + N + 1;
            idx[k++] = (short) a; idx[k++] = (short) (a + 1); idx[k++] = (short) b; idx[k++] = (short) b; idx[k++] = (short) (a + 1); idx[k++] = (short) (b + 1);
        }
        c.drawVertices(Canvas.VertexMode.TRIANGLES, rows * (N + 1) * 2, xy, 0, null, 0, col, 0, idx, 0, k, p);
    }

    /** Places on the screen of a line, and which way is across it. */
    private void trace(boolean front, float level) {
        for (int i = 0; i <= N; i++) { at(front, i, away(i, level > 0 ? level : n[i]), 0); line[i * 2] = q[0]; line[i * 2 + 1] = q[1]; }
        for (int i = 0; i <= N; i++) {
            int a = Math.max(0, i - 1) * 2, b = Math.min(N, i + 1) * 2;
            float dx = line[b] - line[a], dy = line[b + 1] - line[a + 1], l = Math.max(.001f, (float) Math.hypot(dx, dy));
            out[i * 2] = -dy / l; out[i * 2 + 1] = dx / l;
        }
    }

    private static final float[] GLOW = {-16, -8, -3, 3, 8, 16}, GLOW_A = {0, .10f, .26f, .26f, .10f, 0},
            CORE = {-2.7f, -1.9f, -.5f, .5f, 1.9f, 2.7f}, CORE_A = {0, 1, 1, 1, 1, 0}, CORE_W = {.1f, .12f, .42f, .42f, .12f, .1f};

    /**
     * camera: 16 numbers of the picture. view: 0 rear, 1 whole car, 2 front. v: distance said by the four sensors, from the left of the car to its right; there: 0 to 1, lit or not.
     */
    void draw(Canvas c, float[] camera, float view, boolean front, float[] v, float[] there, int from) {
        cam = camera;
        int e = view >= 1 ? 1 : 0;
        float m = view - e;
        float[][] a = front ? AV : AR, b = front ? AV5 : AR5;
        step = mix(STEP[e], STEP[e + 1], m);
        for (int i = 0; i <= N; i++) { float s = i * 2f / N - 1; first[i] = mix(through(a[e], s), through(a[e + 1], s), m); last[i] = mix(through(b[e], s), through(b[e + 1], s), m); }
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFFFFFFFF);
        boolean lit = false;
        float[] pr = new float[4], at = new float[4], near = new float[4];
        for (int i = 0; i < 4; i++) { pr[i] = there[from + 3 - i]; at[i] = level(Math.max(1, v[from + 3 - i])); lit |= pr[i] > .02f; }
        if (lit) {
            for (int i = 0; i < 4; i++) {                    // a silent one takes the line of those beside it
                float x = 1e-3f * at[i], y = 1e-3f;
                for (int j = 0; j < 4; j++) if (j != i) { float w = pr[j] / (float) Math.pow(Math.abs(i - j), 4); x += w * at[j]; y += w; }
                near[i] = mix(x / y, at[i], pr[i]);
            }
            for (int i = 0; i < 4; i++) {                    // very different ones: a line apart at most, always on the careful side
                at[i] = near[i];
                for (int j = 0; j < 4; j++) if (j != i) at[i] = Math.min(at[i], near[j] + Math.abs(i - j) + (1 - pr[j]) * 6);
            }
            for (int i = 0; i <= N; i++) {
                float s = i * 2f / N - 1, u = (s + 1) * 2 - .5f;
                int l = Math.max(0, Math.min(3, (int) Math.floor(u))), r = Math.min(3, l + 1);
                float f = u < 0 ? 0 : clip(u - l);
                n[i] = mix(at[l], at[r], f * f * f * (f * (6 * f - 15) + 10));
                on[i] = mix(pr[l], pr[r], f * f * (3 - 2 * f)) * so(1 - Math.abs(s), 0, .24f);
                hue[i] = colour(n[i]);
            }
            for (int r = 0; r < 15; r++) for (int i = 0; i <= N; i++) {
                float k = r / 14f, line = Math.max(0, Math.min(4, n[i] - 1));
                int l = Math.min(3, (int) line);
                float warm = .62f * clip((mix(BACK[l], BACK[l + 1], line - l) - 4) / 4) * (1 - k * .6f);
                at(front, i, mix(first[i] - .22f, away(i, n[i]), k), 0);
                put(r, i, q[0], q[1], see(blend(hue[i], 0xFF8C1A, warm), on[i] * (.03f + .62f * (float) Math.pow(k, 1.7))));
            }
            sheet(c, 15);
            for (int r = 0; r < 9; r++) for (int i = 0; i <= N; i++) {
                float k = r / 8f;
                at(front, i, away(i, n[i]), .30f * k * on[i] * on[i]);
                put(r, i, q[0], q[1], see(hue[i], .40f * on[i] * (float) Math.pow(1 - k, 1.7)));
            }
            sheet(c, 9);
        }
        int calm = blend(0xFFFFFF, 0x3C5265, Ui.light);
        for (int r = 1; r <= 5; r++) {                       // white at rest; between the car and the wave they take its colour
            trace(front, r);
            for (int i = 0; i <= N; i++) {
                float s = i * 2f / N - 1, k = lit ? on[i] * so(n[i] - r, -.35f, .25f) : 0, w = mix(1.3f, 1.9f, k) / 2;
                int tint = see(lit ? blend(calm, blend(hue[i], 0xFFFFFF, .25f * (1 - Ui.light)), k) : calm, mix(.34f + .16f * Ui.light - .035f * r, .85f, k) * so(1 - Math.abs(s), 0, .3f));
                for (int j = 0; j < 4; j++) { float o = j == 0 ? -w - .5f : j == 1 ? -w + .5f : j == 2 ? w - .5f : w + .5f; put(j, i, line[i * 2] + out[i * 2] * o, line[i * 2 + 1] + out[i * 2 + 1] * o, j == 0 || j == 3 ? tint & 0xFFFFFF : tint); }
            }
            sheet(c, 4);
        }
        if (!lit) return;
        trace(front, 0);
        for (int pass = 0; pass < 2; pass++) {
            float[] o = pass == 0 ? GLOW : CORE, al = pass == 0 ? GLOW_A : CORE_A;
            for (int r = 0; r < 6; r++) for (int i = 0; i <= N; i++) {
                float w = o[r] * (.45f + .55f * on[i]);
                put(r, i, line[i * 2] + out[i * 2] * w, line[i * 2 + 1] + out[i * 2 + 1] * w, see(pass == 0 ? hue[i] : blend(hue[i], 0xFFFFFF, CORE_W[r] * (1 - .8f * Ui.light)), al[r] * on[i]));
            }
            sheet(c, 6);
        }
    }
}
