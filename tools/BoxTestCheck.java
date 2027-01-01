package ma.passat.mib;

/** javac -encoding UTF-8 -d x src/ma/passat/mib/BoxTest.java src/ma/passat/mib/{Drive,Service}.java tools/BoxTestCheck.java ; java -cp x ma.passat.mib.BoxTestCheck */
class BoxTestCheck {
    static int asks, most; static long last;
    static void yes(String what, boolean b) { if (!b) throw new AssertionError(what); }

    /** The box speaks every 600 ms; answer: 0 = ignores questions, 1 = fresh value, 2 = repeats the last one. mute: silent from that moment on. */
    static BoxTest run(int answer, long mute, long rolls) {
        asks = 0; last = -1; most = 0;
        long[] due = {-1};
        long[] now = {1_000_000};
        BoxTest t = new BoxTest(() -> {
            long s = now[0] - 1_000_000;
            yes("question hors de la 2e partie : " + s, s >= BoxTest.READY + BoxTest.LISTEN && s < BoxTest.READY + BoxTest.LISTEN + BoxTest.ASK);
            yes("questions trop rapprochees", last < 0 || now[0] - last >= BoxTest.GAP);
            last = now[0]; asks++; due[0] = now[0] + 120;
        }, now[0]);
        int rpm = 800;
        for (long s = 0; s < 40_000 && !t.over(); s += 10) {
            now[0] = 1_000_000 + s;
            boolean speaks = mute < 0 || s < mute;
            if (speaks && s % 600 == 0) t.frame(rpm = 800 + (int) (s / 7 % 900), now[0]);
            if (speaks && answer > 0 && now[0] == due[0]) t.frame(answer == 1 ? rpm = 800 + (int) (s / 7 % 900) : rpm, now[0]);
            if (s % 50 == 0) t.tick(now[0], BoxTest.refusal(true, 800, rolls >= 0 && s >= rolls ? 3 : 0, 0, false));
        }
        yes("ne finit pas", t.over());
        int n = asks; t.tick(now[0] + 600, null); t.frame(1, now[0] + 700); yes("question apres la fin", asks == n);
        return t;
    }

    public static void main(String[] a) {
        yes("gain", run(1, -1, -1).title(0).equals("Valeurs plus rapides et neuves") && asks >= 18 && asks <= 20);
        yes("repete", run(2, -1, -1).title(0).contains("répétées"));
        yes("aucun", run(0, -1, -1).title(0).equals("Aucun gain"));
        BoxTest t = run(1, 15_000, -1);
        yes("muet", !t.finished() && t.title(0).contains("ne répond plus") && asks <= 5);   // one question unanswered, no more
        t = run(1, -1, 14_000);
        yes("roule", !t.finished() && t.title(0).contains("roule") && asks <= 2);
        run(1, -1, 0); yes("roule au depart", asks == 0);
        yes("refus", BoxTest.refusal(false, 800, 0, 0, false) != null && BoxTest.refusal(true, Float.NaN, 0, 0, false) != null && BoxTest.refusal(true, 0, 0, 0, false) != null
                && BoxTest.refusal(true, 800, 0, 1, false) != null && BoxTest.refusal(true, 800, 0, -1, false) != null && BoxTest.refusal(true, 800, 0, 0, true) != null && BoxTest.refusal(true, 800, 0, 0, false) == null);
        Drive d = new Drive();
        for (int bit = 0; bit < 2; bit++) {
            d.frame(new byte[]{2, 3, 32, 0, 0, 5, 80, 0, 100, 1, 2, 3, 40}, 1000);
            d.frame(new byte[]{1, (byte) (bit << 5)}, 1000);
            String no = BoxTest.refusal(true, 800, 0, d.brake(1100), false);
            yes("frein " + bit + " : " + no, bit == 0 ? no == null : no != null && no.contains("desserré"));
        }
        System.out.println("BoxTestCheck OK  " + run(1, -1, -1).report());
        System.out.println(run(1, -1, -1).details());
    }
}
