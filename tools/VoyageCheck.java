package ma.passat.mib;

import java.nio.file.*;
import java.util.*;

/** Journeys of the air conditioning page: alone, then with buttons pressed at any moment. javac -d out src/.../{Voyage,Cabin}.java tools/VoyageCheck.java; java ma.passat.mib.VoyageCheck places.txt (one line a journey: letter, then the place of each picture). */
final class VoyageCheck {
    static int faults;
    static void bad(String s) { if (++faults < 25) System.out.println("FAUTE " + s); }
    static float[] base() { float[] f = new float[15]; f[0] = 21; f[1] = 22; f[2] = 3; f[12] = 1; return f; }

    static float[] press(char c, Random r, float[] s) {
        float[] n = s.clone();
        switch (c) {
            case 'X': Arrays.fill(n, 5, 14, 0); n[2] = 0; n[14] = 1; return n;
            case 'O': n[14] = 0; n[2] = 3; n[12] = 1; return n;
            case 'T': n[0] += r.nextBoolean() ? .5f : -.5f; return n;
            case 'D': n[1] += r.nextBoolean() ? .5f : -.5f; return n;
            case 'R': n[0] = n[1] = 18 + r.nextInt(10); return n;
            case 'N': n[2] = 1 + r.nextInt(7); return n;
            case 'S': n[3] = (n[3] + 1) % 4; return n;
            case 'E': n[4] = (n[4] + 1) % 4; return n;
            default: int i = "?????FMACWLVBP".indexOf(c); n[i] = 1 - n[i]; return n;
        }
    }

    public static void main(String[] a) throws Exception {
        Voyage v = new Voyage();
        for (String l : Files.readAllLines(Paths.get(a[0]))) { String[] p = l.trim().split(" "); float[] u = new float[p.length - 1]; for (int i = 0; i < u.length; i++) u[i] = Float.parseFloat(p[i + 1]); v.places.put(p[0].charAt(0), u); }
        Set<Integer> shown = new HashSet<>();
        for (char k : "OTDRBPVWLCFASNX".toCharArray()) {
            float[] s = base(); v.wake(s, s); v.eye.next = k;
            int t = 0, news = 0, two = 0, off = 0; double was = 0, most = 0; Set<Integer> last = new HashSet<>(); Set<Integer> mine = new HashSet<>();
            while (t < 1500) {
                v.tick(id -> true); t++;
                if (v.a >= 0) {
                    Set<Integer> now = new HashSet<>(Arrays.asList(v.a, v.b)); int c = 0; for (int i : now) if (!last.contains(i)) c++; news += c; if (c > 1) two++; last = now; mine.addAll(now);
                    float[] p = v.places.get(Voyage.files(k)); double at = p[v.a % 1000] + (p[v.b % 1000] - p[v.a % 1000]) * v.mixed; off = Math.max(off, (int) (1e4 * Math.abs(at - v.u())));
                }
                double u = v.u(); if (v.eye.k != 0 && Math.abs(u - was) < .5) most = Math.max(most, Math.abs(u - was)); was = u;
                if (v.eye.k == 0 && v.eye.next == 0 && t > 5) break;
                if (k == 'X' && t > 400) break;
            }
            shown.addAll(mine);
            System.out.printf("%c %.2f s, %d images montrées, %d chargées, %d fois deux à la fois, écart de place %.4f, pas %.4f%n", k, t / 60., mine.size(), news, two, off / 1e4, most);
        }
        Random r = new Random(5);
        String all = "XOTTTDRNNNSSEFMACWLVBP";
        long ticks = 0; int longest = 0, wait = 0; double worst = 0; char worstAt = 0;
        for (int run = 0; run < 3000; run++) {
            float[] s = base(); v.rest(); v.said(null, s); v.wake(null, s);
            double was = 0; char kw = 0; int pw = 0; double seen = 0; int slow = r.nextInt(4);
            for (int t = 0; t < 1200; t++, ticks++) {
                if (r.nextInt(slow == 0 ? 12 : 90) == 0) { float[] n = press(all.charAt(r.nextInt(all.length())), r, s); v.said(s, n); s = n; }
                boolean late = r.nextInt(20) == 0;
                v.tick(id -> !late);
                double u = v.u();
                if (v.eye.k == kw && kw != 0 && v.eye.phase == pw || v.eye.k == kw && pw == 1 && v.eye.phase == 2) { double d = Math.abs(u - was); if (d > worst) { worst = d; worstAt = kw; } if (d > .075) bad("saut " + kw + " " + d + " phase " + pw); }
                if (v.eye.k != kw && seen > .35 && kw != 'D' && kw != 'X') bad("coupe " + kw + " vers " + v.eye.k + " " + seen);
                if (v.eye.k == 'D' && Double.isNaN(u) || u < -1e-6 || u > 1.071) bad("place " + u + " " + v.eye.k);
                was = u; kw = v.eye.k; pw = v.eye.phase; seen = v.eye.k == 0 ? 0 : v.eye.seen();
                for (float f : new float[]{v.fog, v.clear, v.ice, v.thaw, v.wires, v.melt, v.ring, v.crystals}) if (!(f >= 0 && f <= 1.0001f)) bad("effet " + f);
                if (!(v.lum.x > -.01 && v.lum.x < 1.01) || Double.isNaN(v.fan.x)) bad("lumière " + v.lum.x);
                wait = v.eye.next != 0 ? wait + 1 : 0; longest = Math.max(longest, wait);
                int[] into = new int[8]; int a1 = v.a, b1 = v.b; int c = v.next(into, 14); if (v.a != a1 || v.b != b1) bad("image en cours changée"); for (int i = 0; i < c; i++) if (into[i] < 0 || into[i] % 1000 >= v.places.get(Voyage.ALL.charAt(into[i] / 1000)).length) bad("image " + into[i]);
            }
        }
        System.out.printf("%d pas, plus grand pas %.4f (%c), attente la plus longue %.2f s, %d fautes%n", ticks, worst, worstAt, longest / 60., faults);
    }
}
