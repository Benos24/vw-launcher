package ma.passat.mib;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;

/**
 * Background of the whole screen, bars included: a deep neutral grey lit softly from the floor, and two bars of the same grey, in relief,
 * edged with one thin line of light in the colour chosen (31 December 2026; refused before: page coloured, colour spilling over the page, plain bars, plain gradient, waves).
 * Pages and bars each show their own part of ONE picture, so they always match.
 * Painted once per colour and mode: then a single picture to lay, the cheapest thing for the graphics chip, also while day turns into night.
 */
final class Paper extends Drawable {
    static final int STUDIO = 0, SLATE = 1, TINTED = 2, FIRST = TINTED;      // preference "ground"; FIRST: chosen by the user, 31 December 2026
    static int known(int v) { return v < STUDIO || v > TINTED ? FIRST : v; }

    private static final int W = 1280, H = 720;
    private static final java.util.LinkedHashMap<String, Bitmap> KEPT = new java.util.LinkedHashMap<String, Bitmap>(8, .75f, true) {
        @Override protected boolean removeEldestEntry(java.util.Map.Entry<String, Bitmap> e) { return size() > 6; }   // not recycled: a view may still show it
    };

    private final Bitmap b;
    private final Paint p = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final float w, h, y;
    private final RectF all = new RectF();

    /** The part of a screen of w x h whose top is y. accent: in the shade of the mode. */
    Paper(float w, float h, float y, int accent, boolean day, int look) { this.w = w; this.h = h; this.y = y; b = picture(accent, day, look, 88); }

    /** A whole screen without its bars: the same page, as high as the screen. */
    Paper(float w, float h, boolean day, int look) { this.w = w; this.h = h; y = 0; b = picture(0, day, look, 0); }

    private static float soft(float x) { x = Math.max(0, Math.min(1, x)); return x * x * (3 - 2 * x); }

    private static synchronized Bitmap picture(int accent, boolean day, int look, int BAR) {
        String key = accent + "/" + day + "/" + look + "/" + BAR;
        Bitmap out = KEPT.get(key);
        if (out != null) return out;
        float[] ax = new float[W], bx = new float[W], cx = new float[W];
        for (int i = 0; i < W; i++) {
            float u = (i + .5f) / W - .5f;
            ax[i] = (float) Math.exp(-u * u / .085);          // light on the floor
            bx[i] = (float) Math.exp(-u * u / .30);           // wide light
            cx[i] = .10f + .90f * (float) Math.exp(-u * u / .075);   // line of light: the length of the bar, dying away at the ends
        }
        // {page at the top, page at the bottom, floor light, wide light, bar beside the page, bar at the edge of the screen}
        int[][] c = day ? look == SLATE ? new int[][]{{214, 219, 224}, {198, 204, 210}, {14, 14, 13}, {20, 19, 18}, {226, 230, 234}, {198, 203, 209}}
                        : new int[][]{{206, 212, 218}, {204, 210, 216}, {34, 32, 29}, {12, 12, 12}, {232, 236, 240}, {204, 210, 216}}
                : look == SLATE ? new int[][]{{18, 19, 22}, {17, 18, 21}, {32, 34, 39}, {7, 7, 8}, {44, 46, 52}, {20, 21, 24}}
                        : new int[][]{{11, 12, 14}, {11, 12, 14}, {25, 26, 30}, {5, 5, 6}, {33, 35, 40}, {12, 13, 15}};
        float glow = look == TINTED ? day ? .20f : .34f : day ? .10f : .17f, wide = look == TINTED ? 30 : 17;
        int[] px = new int[W * H];
        java.util.stream.IntStream.range(0, H).parallel().forEach(j -> {   // all the cores: it is made while the launcher starts
            int n = j * W, seed = 12345 + j * 7919;
            float in = Math.max(0, Math.min(1, (j + .5f - BAR) / (H - 2 * BAR))), e = (in - .74f) / .42f, ay = (float) Math.exp(-e * e), by = 1 - .55f * in;
            float off = j < BAR ? BAR - j - .5f : j >= H - BAR ? j + .5f - H + BAR : 0;       // rows from the page, inside a bar
            float to = off > 0 ? 0 : Math.min(j + .5f - BAR, H - BAR - j - .5f);              // rows from the nearest bar, on the page
            // relief: the bar is satin of the same grey as the page, lighter where it bends towards it, and throws a soft shadow on it
            float shade = off > 0 || BAR == 0 ? 1 : 1 - (day ? .10f : .42f) * (float) Math.exp(-to / 9), bend = BAR == 0 ? 0 : 1 - soft(off / BAR);
            // the colour chosen: one line of light in the joint, as the ambient lighting of the dashboards, and its glow on the bar alone
            float line = off <= 0 ? 0 : off < 1 ? .92f : off < 2 ? .62f : off < 3 ? .16f : 0, halo = off <= 0 ? 0 : glow * (float) Math.exp(-off / wide);
            for (int i = 0; i < W; i++, n++) {
                float r, g, v;
                if (off > 0) {
                    float side = day ? 0 : .22f * (1 - bx[i]);
                    r = (c[5][0] + (c[4][0] - c[5][0]) * bend) * (1 - side); g = (c[5][1] + (c[4][1] - c[5][1]) * bend) * (1 - side); v = (c[5][2] + (c[4][2] - c[5][2]) * bend) * (1 - side);
                    float k = cx[i] * Math.min(1, line + halo);
                    r += ((accent >> 16 & 255) - r) * k; g += ((accent >> 8 & 255) - g) * k; v += ((accent & 255) - v) * k;
                } else {
                    float s = ax[i] * ay, m = bx[i] * by;
                    r = (c[0][0] + (c[1][0] - c[0][0]) * in + c[2][0] * s + c[3][0] * m) * shade;
                    g = (c[0][1] + (c[1][1] - c[0][1]) * in + c[2][1] * s + c[3][1] * m) * shade;
                    v = (c[0][2] + (c[1][2] - c[0][2]) * in + c[2][2] * s + c[3][2] * m) * shade;
                }
                seed = seed * 1103515245 + 12345;
                float grain = (seed >>> 16 & 1023) / 1023f;    // rounds up or down by chance: no visible steps in the dark greys
                px[n] = 0xFF000000 | Math.min(255, (int) (r + grain)) << 16 | Math.min(255, (int) (g + grain)) << 8 | Math.min(255, (int) (v + grain));
            }
        });
        out = Bitmap.createBitmap(px, W, H, Bitmap.Config.ARGB_8888);
        KEPT.put(key, out);
        return out;
    }

    /** The pictures of that mode go to the graphics chip ahead, away from the main thread: sent at the change itself they held the screen for a tenth of a second (1 January 2027). */
    static synchronized void ahead(boolean day) { for (java.util.Map.Entry<String, Bitmap> e : KEPT.entrySet()) if (e.getKey().contains("/" + day + "/")) e.getValue().prepareToDraw(); }

    @Override public void draw(Canvas c) {
        Rect r = getBounds();
        c.save();
        c.clipRect(r);
        all.set(r.left, r.top - y, r.left + w, r.top - y + h);
        c.drawBitmap(b, null, all, p);
        c.restore();
    }
    @Override public void setAlpha(int a) { p.setAlpha(a); }
    @Override public void setColorFilter(android.graphics.ColorFilter f) { }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
