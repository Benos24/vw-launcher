package ma.passat.mib;
/** Tries Swing alone: from any state to any other, and changing its mind on the way; every picture asked for exists (list of names in args[0]), no jump of more than two pictures. */
final class SwingCheck {
    public static void main(String[] a) throws Exception {
        java.util.Set<String> all = new java.util.HashSet<>(java.nio.file.Files.readAllLines(java.nio.file.Paths.get(a[0])));
        java.util.Random r = new java.util.Random(7);
        long steps = 0; int longest = 0, bad = 0;
        for (int from = 0; from < 32; from++) for (int to = 0; to < 32; to++) for (int mind = 0; mind < 6; mind++) {
            Swing s = new Swing(); s.jump(from);
            int want = to, t = 0, turn = mind == 0 ? -1 : r.nextInt(90);
            float[] was = new float[5]; for (int i = 0; i < 5; i++) was[i] = s.open(i);
            while (true) {
                if (t == turn) want = r.nextInt(32);
                boolean m = s.step(1 / 60f + (r.nextFloat() - .5f) / 200, want, all::contains);
                for (char v : new char[]{'C', 'F'}) if (!all.contains(s.name(v))) { bad++; System.out.println("absente " + s.name(v)); }
                for (int i = 0; i < 5; i++) { if (Math.abs(s.open(i) - was[i]) > .16f) { bad++; System.out.println("saut " + from + ">" + want + " " + s.name('C')); } was[i] = s.open(i); }
                steps++; t++;
                if (!m && t > turn) break;
                if (t > 2000) { bad++; System.out.println("sans fin"); break; }
            }
            if (s.base != want) { bad++; System.out.println("mauvaise fin"); }
            if (mind == 0) longest = Math.max(longest, t);
        }
        System.out.println(steps + " pas, " + bad + " fautes, au plus " + longest / 60f + " s");
    }
}
