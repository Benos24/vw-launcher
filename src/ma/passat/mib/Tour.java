package ma.passat.mib;

/**
 * Where the camera is around the car of the new car page (_maquette/conduite/v43_VALIDEE, d.js): « Conduite », « État » and the four views of « Info ».
 * One clock for everything, read both ways: a change of mind starts from the very place where the camera is. No Android in this class (tools/TourCheck.java).
 */
final class Tour implements Cloneable {
    static final int TURN = 43;                              // pictures from « Conduite » to « État »
    private static final float DT = 2.2f, KV = 2.2f * 30 / 42;
    static final String VIEWS = "MCOI";
    /** Angle, distance, height, point looked at (x, y, z), width of the lens, place in the frame (x, y), then set aside from the texts (shift, size). */
    static final java.util.Map<Character, float[]> CAMS = new java.util.HashMap<>();
    static final java.util.Map<String, Integer> PARTS = new java.util.HashMap<>();
    static {
        CAMS.put('E', new float[]{-30, 11, 5.45f, 0, 0, .45f, 17.28f, 0, -.02f, 0, 1});
        CAMS.put('M', new float[]{-134, 9.5f, 4.4f, -.05f, -1.05f, .8f, 14.2f, .35f, 0, -48, 1});
        CAMS.put('C', new float[]{-152, 8, 1.5f, -.55f, -1, .5f, 12.6f, .7f, .01f, -50, 1});
        CAMS.put('O', new float[]{-137, 8, 1.8f, -.55f, -1.75f, .62f, 8.6f, .725f, 0, -14, 1});
        CAMS.put('I', new float[]{-222, 12, 3.4f, -.1f, .2f, .62f, 16.6f, .312f, 0, -45, .92f});
        CAMS.put('0', new float[]{53.1301f, 11, 4.5f, 0, .05f, .55f, 16.027567807205603f, .076171875f, -.1083984375f, 0, 1});
        CAMS.put('J', new float[]{138, 12, 3.4f, -.1f, .2f, .62f, 16.6f, .312f, 0, -45, .92f});
        Object[] p = {"EM", 43, "EC", 43, "EO", 43, "EI", 52, "MC", 30, "MO", 30, "MI", 34, "CO", 24, "CI", 32, "OI", 34, "0J", 43};
        for (int i = 0; i < p.length; i += 2) PARTS.put((String) p[i], (Integer) p[i + 1]);
    }

    /** A movement under way: from a to b by the pictures of s, backwards when back. through: straight from « Conduite » to « Info » (home: the other way) */
    static final class Move implements Cloneable {
        char a, b;
        String s;
        boolean back, through, home;
        float t, q, d;
        Move copy() { try { return (Move) clone(); } catch (CloneNotSupportedException e) { throw new AssertionError(e); } }
    }

    // what is asked
    int tab;                                                 // 0 « Conduite », 1 « État », 2 « Info »
    char view = 'M';                                         // of « Info »
    // where it is
    char at = 'E';
    Move mv;
    float still, texts, sheet, said;                         // seconds since the camera stopped, « Info » frame, its texts, seconds since they came
    char told = 'M';                                         // view whose texts are shown
    float zoom, pill, menu;                                  // slow approach, button and line of the menu while they glide
    float round, roundAt, scan = .3f, seen = 1, held;        // clock of the rotation, 0 to 1 of it, clock of the scanner; presence of the texts of « État » and the moment they are frozen at
    float roll = 1, near;                                    // wheels and road: 1 = as the car goes, 0 = stopped; how far « Info » is from « État »
    float[] cam;                                             // of « Info », null elsewhere

    static float clip(float x) { return x < 0 ? 0 : x > 1 ? 1 : x; }
    static float so(float t, float a, float b) { t = clip((t - a) / (b - a)); return t * t * (3 - 2 * t); }
    static float e5(float t) { return t * t * t * (t * (6 * t - 15) + 10); }
    static float inv5(float v) {
        if (v <= 0) return 0;
        if (v >= 1) return 1;
        float a = 0, b = 1;
        for (int i = 0; i < 22; i++) { float m = (a + b) / 2; if (e5(m) < v) a = m; else b = m; }
        return (a + b) / 2;
    }
    static float mix(float a, float b, float k) { return a + (b - a) * k; }

    Tour copy() {
        try {
            Tour t = (Tour) clone();
            if (mv != null) t.mv = mv.copy();
            return t;
        } catch (CloneNotSupportedException e) { throw new AssertionError(e); }
    }

    private void part(char a, char b) {
        Move m = mv = new Move();
        m.a = a; m.b = b;
        m.back = !PARTS.containsKey("" + a + b);
        m.s = m.back ? "" + b + a : "" + a + b;
        m.d = (PARTS.get(m.s) - 1) / 30f;
    }

    /** In one go between « Conduite » and « Info »: the camera does not stop on its way. */
    private void through(char b, boolean home) {
        Move m = mv = new Move();
        m.a = 'E'; m.b = b; m.s = "E" + b; m.through = true; m.home = home;
        m.t = home ? 0 : inv5(e5(round / DT) / 2);
        m.d = b == 'I' ? 3.4f : 2.35f;
    }

    private void change() {
        Move m = mv;
        if (m == null) return;
        char to = tab == 2 ? view : tab == 1 ? 'E' : '0', from = m.through ? m.home ? m.b : '0' : m.a;
        if (m.through) {
            float w = 2 * e5(m.t), g = m.home ? 2 - w : w;
            if (to == 'E') {
                if (g <= 1) mv = null;
                else {
                    Move n = mv = new Move();
                    n.a = m.b; n.b = 'E'; n.s = m.s; n.back = true; n.t = 1 - inv5(g - 1); n.d = (PARTS.get(m.s) - 1) / 30f;
                }
            } else if (to == from) { m.t = 1 - m.t; m.home = !m.home; }
            return;
        }
        float q = m.back ? 1 - m.t : m.t;
        char x = m.a == 'E' ? m.b : m.a;
        if (to == '0' && (m.a == 'E' || m.b == 'E')) {
            Move n = mv = new Move();
            n.a = 'E'; n.b = x; n.s = m.s; n.through = n.home = true; n.t = inv5((1 - e5(q)) / 2); n.d = x == 'I' ? 3.4f : 2.35f;
        } else if (to == from) {
            Move n = mv = new Move();
            n.a = m.b; n.b = m.a; n.s = m.s; n.back = !m.back; n.t = 1 - m.t; n.d = m.d;
        }
    }

    /** At once on its page, nothing moving. */
    void settle() {
        mv = null; still = 9; zoom = 0; menu = tab; pill = VIEWS.indexOf(view); told = view;
        at = tab == 2 ? view : 'E';
        round = tab == 0 ? 0 : DT; scan = tab == 0 ? .3f : tab == 1 ? 20 : 2.1f; seen = tab == 1 ? 1 : 0;
        texts = sheet = tab == 2 ? 1 : 0; said = tab == 2 ? 9 : 0;
        step(0);
    }

    void step(float dt) {
        menu += (tab - menu) * (1 - (float) Math.exp(-dt * 13));
        if (Math.abs(tab - menu) < .001f) menu = tab;
        change();
        Move m = mv;
        float k = dt * KV, slow = so(still, .2f, 5.5f) * .024f;
        zoom += ((m != null || at == 'E' ? 0 : slow) - zoom) * (1 - (float) Math.exp(-dt * 9 * (m != null ? so(m.t, 0, .3f) : 1)));
        int p = VIEWS.indexOf(view);
        pill += (p - pill) * (1 - (float) Math.exp(-dt * 13));
        if (Math.abs(p - pill) < .001f) pill = p;
        if (m != null) {
            m.t = Math.min(1, m.t + dt / m.d);
            if (m.through) {
                float w = 2 * e5(film(m)), g = m.home ? 2 - w : w;
                round = DT * inv5(Math.min(1, g)); scan = Math.min(2.1f, round + .3f);
                m.q = inv5(Math.max(0, g - 1));
                if (m.t >= 1) { at = m.home ? 'E' : m.b; mv = null; still = 0; }
            } else {
                m.q = m.back ? 1 - m.t : m.t;
                if (m.t >= 1) { at = m.b; mv = null; still = 0; if (m.b == '0') { at = 'E'; round = 0; scan = .3f; } }
            }
        } else if (at != 'E') {
            still += dt;
            char w = tab == 2 ? view : 'E';
            if (w != at) {
                if (tab == 0) {
                    if (at == 'I') { Move n = mv = new Move(); n.a = 'I'; n.b = '0'; n.s = "0J"; n.back = true; n.d = (PARTS.get("0J") - 1) / 30f; }
                    else through(at, true);
                } else part(at, w);
            }
        } else if (tab == 1) {
            seen = 1;
            scan = Math.min(60, scan + (scan < 5.5f ? k : dt));
            round = Math.min(DT, round + k);
        } else {
            seen = Math.max(0, seen - k / .4f);
            if (tab == 0) {
                scan = Math.max(.3f, Math.min(scan, 3.8f) - k);
                if (scan <= 2.5f) round = Math.max(0, round - k);
            } else if (scan > 2.1f) scan = Math.max(2.1f, Math.min(scan, 3.8f) - k * 1.3f);
            else if (round < DT) through(view, false);
            else part('E', view);
        }
        roundAt = Math.min(1, round / DT);
        if (roundAt > .9999f) roundAt = 1;
        if (tab == 1) held = scan;
        camera();
        // texts of « Info »
        Move n = mv;
        boolean info = tab == 2, ready = info && (n != null ? n.t > (n.through ? .72f : .5f) : at != 'E');
        texts = clip(texts + dt * (info ? texts > 0 || ready ? 2.6f : 0 : -4));
        if (told != view) { sheet = Math.max(0, sheet - dt * 6); if (sheet == 0) { told = view; said = 0; } }
        else if (ready) { sheet = Math.min(1, sheet + dt * 2.4f); said = Math.min(60, said + dt); }
        else if (!info) { sheet = Math.max(0, sheet - dt * 5); if (sheet == 0) { said = 0; if (at == 'E' && n == null && menu < 1.5f) view = told = 'M'; } }
    }

    private void camera() {
        Move n = mv;
        cam = null;
        if (n != null) {
            float w = 2 * e5(film(n));
            n.q = n.through ? inv5(Math.max(0, (n.home ? 2 - w : w) - 1)) : n.back ? 1 - n.t : n.t;
            if (!n.through || n.q > 0) {
                float u = e5(held(n.q, PARTS.get(n.s)));   // the ground turns with the picture of the car, not between two of them
                float[] a = CAMS.get(n.s.charAt(0)), b = CAMS.get(n.s.charAt(1));
                cam = new float[11];
                for (int i = 0; i < 11; i++) cam[i] = mix(a[i], b[i], u);
                near = n.s.charAt(0) == 'E' || n.s.charAt(0) == '0' ? u : 1;
            }
        } else if (n == null && at != 'E') { cam = CAMS.get(at).clone(); near = 1; }
        roll = cam == null ? 1 : n != null ? 1 - so(n.q, 0, .82f) : 0;
    }

    /** How far the scanner has gone over the car. */
    float swept() { return so(scan, 2.1f, 3.8f); }

    /** Presence of the texts of « Conduite ». */
    float driving() { return mv != null && "0J".equals(mv.s) ? 1 - so(mv.q, 0, .25f) : at != 'E' || cam != null ? 0 : 1 - so(roundAt, 0, .2f); }

    /** A passage that does not keep one pace changes picture 30 times a second all the same, as in the film: never one refresh, then two. */
    private static float film(Move m) { return Math.min(1, (float) Math.floor(m.t * m.d * 30 + .51f) / (m.d * 30)); }
    private static int nth(float q, int of) { return (int) Math.floor(q * (of - 1) + .51f); }
    private static float held(float q, int of) { return nth(q, of) / (of - 1f); }
    /** The turn from « Conduite » to « État », as far as the picture shown has gone. */
    float turned() { return held(roundAt, TURN); }

    /** Picture of the car at this moment, null when it is the car of « Conduite », whose wheels are drawn one by one. */
    String picture(java.util.Set<String> all) {
        Move n = mv;
        if (cam != null) {
            if (n == null) return "F" + at;
            int k = nth(n.q, PARTS.get(n.s));
            String r = n.s + "r" + k;                        // backwards the wheels must turn forwards all the same: pictures of their own
            return (n.back || n.through && n.home) && all.contains(r) ? r : n.s + k;
        }
        return roundAt <= 0 ? null : "o" + nth(roundAt, TURN);
    }

    /** Nothing left to move by itself. */
    boolean rests() {
        return mv == null && menu == tab && pill == VIEWS.indexOf(view) && told == view
                && (tab == 0 ? at == 'E' && round == 0 && seen == 0 && texts == 0 : tab == 1 ? at == 'E' && round >= DT && scan > 17.7f && texts == 0
                : at == view && still > 5.6f && said > 1.8f && texts == 1 && sheet == 1);
    }
}
