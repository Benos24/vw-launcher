package ma.passat.mib;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.AdaptiveIconDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.InsetDrawable;

/** Shape of an app's own picture in a single colour: the plate behind the drawing goes, its inner details become holes. */
final class AppShape {
    private static final int N = 384, G = 9;   // G: half of a gap

    static void draw(Drawable icon, Canvas to, float at, float size) {
        int[] px = shape(pixels(front(icon)));
        int l = N, t = N, r = -1, b = -1;
        for (int i = 0; i < px.length; i++) if (px[i] >>> 24 > 40) { int x = i % N, y = i / N; l = Math.min(l, x); r = Math.max(r, x); t = Math.min(t, y); b = Math.max(b, y); }
        if (r < l) return;
        float k = size / Math.max(r - l + 1, b - t + 1), w = (r - l + 1) * k, h = (b - t + 1) * k, x = at + (size - w) / 2, y = at + (size - h) / 2;
        Bitmap one = Bitmap.createBitmap(px, N, N, Bitmap.Config.ARGB_8888);
        to.drawBitmap(one, new android.graphics.Rect(l, t, r + 1, b + 1), new RectF(x, y, x + w, y + h), new Paint(Paint.FILTER_BITMAP_FLAG));
    }

    /** The drawing without its background when Android keeps them apart. */
    private static Drawable front(Drawable icon) {
        if (!(icon instanceof AdaptiveIconDrawable)) return icon;
        AdaptiveIconDrawable a = (AdaptiveIconDrawable) icon;
        Drawable f = a.getForeground();
        if (f == null) return icon;
        // a layer is 108 wide, only the 72 in the middle show
        Drawable seen = new InsetDrawable(f, 0) { @Override public void setBounds(int l, int t, int r, int b) { int m = (r - l) / 4; super.setBounds(l - m, t - m, r + m, b + m); } };
        int[] p = pixels(seen);
        int full = 0;
        for (int c : p) if (c >>> 24 > 128) full++;
        return full > p.length * .12f && full < p.length * .8f ? seen : icon;
    }

    private static int[] pixels(Drawable d) {
        Bitmap b = Bitmap.createBitmap(N, N, Bitmap.Config.ARGB_8888);
        d.setBounds(0, 0, N, N);
        d.draw(new Canvas(b));
        int[] p = new int[N * N];
        b.getPixels(p, 0, N, 0, 0, N, N);
        return p;
    }

    /** White, with the opacity of the shape. No Android in the sums below. */
    static int[] shape(int[] p) {
        int l = N, t = N, r = -1, b = -1, full = 0;
        for (int i = 0; i < p.length; i++) if (p[i] >>> 24 > 128) { full++; int x = i % N, y = i / N; l = Math.min(l, x); r = Math.max(r, x); t = Math.min(t, y); b = Math.max(b, y); }
        float[] a = new float[p.length];
        for (int i = 0; i < p.length; i++) a[i] = (p[i] >>> 24) / 255f;
        boolean many = false;
        if (r >= l && full > .74f * (r - l + 1) * (b - t + 1)) {   // a plate: what differs from its edge is the drawing
            int plate = edge(p, l, t, r, b);   // -1: a drawing of several colours, whole
            many = plate < 0;
            float[] on = new float[p.length];
            float sum = 0;
            for (int i = 0; i < p.length; i++) sum += on[i] = a[i] * (plate < 0 ? 1 : step(far(p[i], plate), 45, 110));
            if (sum > full * .14f) a = on;
            else if (sum > full * .02f) for (int i = 0; i < p.length; i++) a[i] -= on[i];   // a few thin lines: cut out of the plate instead
        }
        // the main shade of the drawing stays; eyes and lines of another shade become holes
        float[] shades = new float[256];
        float all = 0;
        for (int i = 0; i < p.length; i++) { shades[light(p[i])] += a[i]; all += a[i]; }
        int main = 0;
        for (float s = 0; main < 255 && (s += shades[main]) < all / 2; ) main++;
        float[] cut = new float[p.length];
        float left = 0;
        for (int i = 0; i < p.length; i++) left += cut[i] = a[i] * (1 - step(Math.abs(light(p[i]) - main), 70, 130));
        if (left > all * .8f) a = cut;
        if (many) for (int y = G; y < N - G; y++) for (int x = G; x < N - G; x++) {   // a full picture: its colours are parted, else nothing but a blank plate would be left
            int i = y * N + x;
            if (p[i - G] >>> 24 > 200 && p[i + G] >>> 24 > 200 && p[i - G * N] >>> 24 > 200 && p[i + G * N] >>> 24 > 200)
                a[i] *= 1 - step(Math.max(far(p[i - G], p[i + G]), far(p[i - G * N], p[i + G * N])), 60, 130);
        }
        crumbs(a);
        int[] out = new int[p.length];
        for (int i = 0; i < p.length; i++) out[i] = Math.round(a[i] * 255) << 24 | 0xFFFFFF;
        return out;
    }

    /** Loose bits too small to be read go away. */
    private static void crumbs(float[] a) {
        int[] group = new int[a.length], todo = new int[a.length], size = new int[a.length / 2 + 2];
        int groups = 0, large = 0;
        for (int i = 0; i < a.length; i++) if (a[i] > .1f && group[i] == 0) {
            int n = 0, k = 0;
            group[i] = ++groups; todo[n++] = i;
            while (k < n) {
                int j = todo[k++], x = j % N;
                for (int m : new int[]{x > 0 ? j - 1 : j, x < N - 1 ? j + 1 : j, j - N, j + N}) if (m >= 0 && m < a.length && a[m] > .1f && group[m] == 0) { group[m] = groups; todo[n++] = m; }
            }
            large = Math.max(large, size[groups] = n);
        }
        for (int i = 0; i < a.length; i++) if (size[group[i]] < large * .02f) a[i] = 0;
    }

    /** Colour just inside the outline, -1 when it is not the same nearly all around. */
    private static int edge(int[] p, int l, int t, int r, int b) {
        java.util.Map<Integer, int[]> seen = new java.util.HashMap<>();
        int[] best = {0, 0, 0, 0};
        float cx = (l + r) / 2f, cy = (t + b) / 2f;
        for (int i = 0; i < 180; i++) {
            double w = i * Math.PI / 90;
            float x = cx, y = cy, dx = (float) Math.cos(w), dy = (float) Math.sin(w);
            while (x + dx >= l && x + dx <= r && y + dy >= t && y + dy <= b && p[(int) (y + dy) * N + (int) (x + dx)] >>> 24 > 200) { x += dx; y += dy; }
            int c = p[(int) (y - dy * 14) * N + (int) (x - dx * 14)];
            int[] n = seen.computeIfAbsent(c >> 5 & 0x070707, z -> new int[4]);
            n[0]++; n[1] += c >> 16 & 255; n[2] += c >> 8 & 255; n[3] += c & 255;
            if (n[0] > best[0]) best = n;
        }
        if (best[0] < 100) return -1;
        int n = best[0];
        return best[1] / n << 16 | best[2] / n << 8 | best[3] / n;
    }

    private static float far(int c, int d) {
        int r = (c >> 16 & 255) - (d >> 16 & 255), g = (c >> 8 & 255) - (d >> 8 & 255), b = (c & 255) - (d & 255);
        return (float) Math.sqrt(r * r + g * g + b * b);
    }

    private static int light(int c) { return ((c >> 16 & 255) * 54 + (c >> 8 & 255) * 183 + (c & 255) * 19) >> 8; }

    private static float step(float v, float from, float to) { float q = Math.max(0, Math.min(1, (v - from) / (to - from))); return q * q * (3 - 2 * q); }
}
