package ma.passat.mib;

/** The two films of 31 December 2026 and the rare cases, second by second. javac Cabin.java KeyBack.java KeyBackCheck.java && java ma.passat.mib.KeyBackCheck */
public class KeyBackCheck {
    static KeyBack k; static int bad;
    static double[][] m;                                     // {seconds, kind}
    /** Seconds after the goodbye at which it goes, 999 = never within 100 s. */
    static double run(double[]... words) {
        k = new KeyBack(); k.shown(10_000);
        for (int ms = 0; ms < 100_000; ms += 50) {
            for (double[] w : words) if (Math.round(w[0] * 1000 / 50) * 50 == ms) k.heard((int) w[1], 10_000 + ms);
            if (ms % 300 == 0 && k.over(10_000 + ms) != null) return ms / 1000.;
        }
        return 999;
    }
    static double[][] every(int kind, double from, double to, double step) { java.util.List<double[]> l = new java.util.ArrayList<>(); for (double t = from; t < to; t += step) l.add(new double[]{t, kind}); return l.toArray(new double[0][]); }
    static double[][] all(double[][]... a) { java.util.List<double[]> l = new java.util.ArrayList<>(); for (double[][] x : a) l.addAll(java.util.Arrays.asList(x)); return l.toArray(new double[0][]); }
    static double[][] w(double... v) { double[][] r = new double[v.length / 2][]; for (int i = 0; i < r.length; i++) r[i] = new double[]{v[2 * i], v[2 * i + 1]}; return r; }
    static void in(String what, double got, double from, double to) { boolean ok = got >= from && got <= to; if (!ok) bad++; System.out.printf("%s %s : %.1f s (attendu %.1f a %.1f)%n", ok ? "ok " : "NON", what, got, from, to); }

    public static void main(String[] a) {
        // film 2, seconds after the goodbye: key out 19.4, dark 22.7, key back 27, lit 29.2, engine 35
        in("film 2, la clim dit la cle retiree", run(w(19.4, 1289)), 22.8, 29.1);
        in("film 2, deux mots de clim a la suite", run(w(19.4, 1289, 19.7, 1289, 20.2, 1289)), 22.8, 29.1);
        in("film 2, clim muette, le boitier reparle au contact", run(all(every(65, 0, 1, .5), every(1287, 27, 40, .3))), 27, 29.1);
        in("film 2, clim muette, trame 65 au contact", run(all(every(65, 0, 1, .5), every(65, 27, 40, .5))), 27, 29.1);
        in("film 2, clim muette, trame 24 lente", run(all(every(65, 0, 1, .5), every(24, 27, 40, .75))), 27, 29.1);
        in("cle retiree puis remise en 5 s", run(w(4, 1289, 9, 1289)), 8.5, 10);
        in("contact a un cran, rien ne bouge", run(every(65, 0, 1, .5)), 59, 62);
        in("portes ouvertes a un cran : il reste", run(all(every(65, 0, 1, .5), every(1285, 8, 14, .4))), 59, 62);
        in("ceinture detachee : il reste", run(all(every(65, 0, 1, .5), w(9, 65, 11, 65))), 59, 75);
        in("porte ouverte en partant", run(w(19.4, 1289, 20.5, 1285, 24, 1285)), 22.8, 26);
        in("ceinture entre cle et noir", run(w(19.4, 1289, 21, 65, 21.5, 65)), 22.8, 26);
        in("0 tr/min dit sans fin a un cran", run(every(65, 0, 100, .5)), 999, 999);
        in("porte qui reveille la voiture (24), dite 0,6 s apres", run(all(every(65, 0, 1, .5), every(24, 12, 30, .3), every(1285, 12.6, 13, .4))), 59, 95);
        in("porte qui reveille la trame 65", run(all(every(65, 0, 1, .5), every(65, 12, 30, .5), w(11.9, 1285))), 59, 95);
        in("porte dite 1,3 s apres le reveil", run(all(every(65, 0, 1, .5), every(24, 12, 30, .3), w(13.3, 1285))), 59, 95);
        in("porte, puis cle remise 20 s apres", run(all(every(65, 0, 1, .5), w(8, 1285), every(65, 28, 40, .5))), 28, 30.5);
        in("radar bavard sans silence", run(all(every(65, 0, 1, .5), every(1287, 0, 50, .3))), 59, 62);
        System.out.println(bad == 0 ? "TOUT EST BON" : bad + " ERREUR(S)");
    }
}
