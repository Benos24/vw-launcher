package ma.passat.mib;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.Drawable;

/** Every sign of the bars as the launcher draws it: metal by night, metal by day, colour by night, colour by day; then the apps' own pictures in metal, and the time taken. */
public final class Planche {
    static final int W = 320, H = 92;
    public static void main(String[] a) throws Exception {
        Typeface.class.getMethod("loadPreinstalledSystemFontMap").invoke(null);
        android.os.Looper.prepareMainLooper();
        Class<?> t = Class.forName("android.app.ActivityThread");
        Context c = ((Context) t.getMethod("getSystemContext").invoke(t.getMethod("systemMain").invoke(null))).createPackageContext("ma.passat.mib", 3);
        java.lang.reflect.Field f = Apps.class.getDeclaredField("STYLES"); f.setAccessible(true);
        java.util.LinkedHashMap<Integer, Integer> all = new java.util.LinkedHashMap<>();
        for (String s : "mo_perf ms_volume_up_f ms_volume_off_f ms_sunny_f ms_dark_mode_f ms_view_carousel_f mib_car".split(" ")) all.put(c.getResources().getIdentifier(s, "drawable", "ma.passat.mib"), -1);
        for (Object[] s : (Object[][]) f.get(null)) all.putIfAbsent((int) s[1], (int) s[2]);
        java.util.List<Apps.AppInfo> apps = Apps.all(c);
        int n = all.size() + (apps.size() + 1) / 2, rows = (n + 3) / 4;
        Bitmap b = Bitmap.createBitmap(4 * W, rows * H, Bitmap.Config.ARGB_8888);
        Canvas k = new Canvas(b);
        k.drawColor(0xFF0A0405);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        for (int i = 0; i < 4; i++) { p.setColor(0xFFE0C4CA); k.drawRect(i * W + 80, 0, i * W + 160, rows * H, p); k.drawRect(i * W + 240, 0, i * W + 316, rows * H, p); }
        p.setColor(-1);
        int i = 0; long took = 0, first = 0;
        for (java.util.Map.Entry<Integer, Integer> e : all.entrySet()) {
            int x = i % 4 * W, y = i / 4 * H; i++;
            long s = System.nanoTime();
            Bitmap night = Ui.metal(c, e.getKey(), 52, false), day = Ui.metal(c, e.getKey(), 52, true);
            took += System.nanoTime() - s; if (i == 11) first = took;
            k.drawBitmap(night, x + 4, y + 10, p); k.drawBitmap(day, x + 84, y + 10, p);
            for (int d = 0; d < 2; d++) {
                Drawable g = c.getDrawable(e.getKey()).mutate();
                if (e.getValue() == 0) g.setColorFilter(Ui.own(d)); else g.setColorFilter(d == 0 ? e.getValue() : Ui.onBar(e.getValue()), PorterDuff.Mode.SRC_IN);
                g.setBounds(x + 176 + d * 80, y + 22, x + 224 + d * 80, y + 70); g.draw(k);
            }
        }
        System.out.println(i + " signes, " + took / 1_000_000 / i + " ms chacun (jour et nuit), les 11 premiers " + first / 1_000_000 + " ms");
        java.lang.reflect.Method m = Ui.class.getDeclaredMethod("metal", Context.class, int.class, Apps.AppInfo.class, int.class, boolean.class); m.setAccessible(true);
        StringBuilder names = new StringBuilder(); int j = i * 2; long s = System.nanoTime();
        for (Apps.AppInfo x : apps) {
            int l = j / 2 % 4 * W + j % 2 * 160, y = j / 2 / 4 * H; j++;
            k.drawBitmap((Bitmap) m.invoke(null, c, 0, x, 52, false), l + 4, y + 10, p); k.drawBitmap((Bitmap) m.invoke(null, c, 0, x, 52, true), l + 84, y + 10, p);
            names.append(x.name).append(", ");
        }
        System.out.println("formes d'applis, " + (System.nanoTime() - s) / 1_000_000 / Math.max(1, apps.size()) + " ms chacune : " + names);
        try (java.io.FileOutputStream o = new java.io.FileOutputStream(a[0])) { b.compress(Bitmap.CompressFormat.PNG, 100, o); }
        System.exit(0);
    }
}
