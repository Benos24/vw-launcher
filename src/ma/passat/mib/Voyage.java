package ma.passat.mib;

import java.util.HashMap;
import java.util.Map;

/**
 * The air conditioning page in 3D: which journey the camera makes, where it is on it, and what the air and the lights are doing, 60 times a second.
 * One journey a button, as in the film approved on 31 December 2026 (v42, scenario42.js: same lengths, same curves). No Android here: tried by tools/VoyageCheck.java.
 * O switched on · T temperature, driver · B air ahead · P feet · V windscreen · W windscreen defrost · L rear window · R both temperatures, or switched off ·
 * C recirculation · F A/C · A AUTO · S heated seat, driver. D, passenger: no pictures of its own, the eye turns in the middle one (v41).
 */
final class Voyage {
    static final String ALL = "OTBPVWLRCFAS";
    interface Has { boolean at(int id); }

    /** Ticks of 1/60 s: way there, moment it turns back, way back. */
    private static int[] plan(char k) {
        switch (k) {
            case 'O': return new int[]{192, 192, 0};
            case 'A': return new int[]{372, 372, 0};
            case 'P': case 'B': return new int[]{78, 180, 96};
            case 'V': return new int[]{75, 252, 96};
            case 'W': return new int[]{84, 240, 96};
            case 'L': return new int[]{126, 288, 132};
            case 'R': return new int[]{84, 156, 96};
            case 'C': return new int[]{96, 204, 96};
            case 'F': return new int[]{84, 192, 96};
            case 'S': return new int[]{75, 204, 96};
            case 'N': return new int[]{72, 170, 60};   // the fan: the beginning of B
            case 'X': return new int[]{180, 9999, 60};   // switched off: R, without coming back
            default: return new int[]{75, 174, 96};   // T, D
        }
    }
    /** Milliseconds from the message to the moment the camera turns back: all there is to see has been seen. */
    static int watch(char k) { return k == 0 || k == 'X' ? 0 : (STILL + FADE + plan(k)[1]) * 1000 / 60; }
    private static int rank(char k) { return "XO".indexOf(k) >= 0 ? 9 : k == 'W' ? 8 : k == 'L' ? 7 : k == 'A' ? 6 : k == 'C' ? 5 : "FS".indexOf(k) >= 0 ? 4 : "TDR".indexOf(k) >= 0 ? 3 : k == 'N' ? 1 : 2; }
    private static final int STILL = 39, FADE = 12, NEW = 72;

    /** Place of each picture on its journey, growing. */
    final Map<Character, float[]> places = new HashMap<>();

    static double cl(double x) { return Math.max(0, Math.min(1, x)); }
    static double soft(double x) { x = cl(x); return x * x * x * (10 - 15 * x + 6 * x * x); }
    static double so(double x, double a, double b) { x = cl((x - a) / (b - a)); return x * x * (3 - 2 * x); }

    // ---------------------------------------------------------------- the camera

    static final int LEAD = 0, GO = 1, BACK = 2, TAIL = 3;
    /** Small enough to be copied: what comes next is found by letting a copy run. */
    static final class Eye {
        char k, next;                                        // 0: in the middle
        int phase, hold, rank, nextRank, nextAge;
        boolean half;                                        // thirty places a second instead of sixty (see Breeze)
        float n, rate = 1, pace = 1;
        double from;                                         // where it was when it turned back
        void copy(Eye e) { k = e.k; next = e.next; phase = e.phase; hold = e.hold; rank = e.rank; nextRank = e.nextRank; nextAge = e.nextAge; n = e.n; rate = e.rate; pace = e.pace; from = e.from; half = e.half; }

        private double far() { return k == 'N' ? .14 : 1; }
        private double there(double n) {
            int[] p = plan(k);
            if (k == 'O') return cl(n / 192);
            if (k == 'A') { double x = cl(n / 372); return x * x * (3 - 2 * x); }
            double drift = k == 'X' ? 0 : .07 * so(n / 60, p[0] / 60. * .6, 4.6) * (k == 'L' ? 1 - so(n, p[1] - 90, p[1]) : 1);
            return far() * (soft(n / p[0]) + drift);
        }
        double at() {
            if (k == 0 || phase == LEAD) return 0;
            int i = Math.round(n);
            if (half && i > 0) i &= rate > 1.5f ? ~3 : ~1;
            int[] p = plan(k);
            if (phase == GO) return there(i);
            if (phase == TAIL) return k == 'O' || k == 'A' ? 1 : 0;
            double x = i / (double) p[2], film = there(p[1]);   // the way back has its own pictures: joined softly when it did not leave from the same place
            return Math.max(0, film * (1 - soft(x)) + (from - film) * (1 - so(x, 0, .35)));
        }
        /** How much of the journey is seen over the middle view. */
        double seen() { return k == 0 || k == 'D' ? 0 : phase == LEAD ? so(n, 0, FADE) : phase == TAIL ? 1 - so(n, 0, FADE) : 1; }

        void start(char c) { k = c; rank = rank(c); phase = LEAD; n = 0; rate = pace = 1; hold = plan(c)[1]; if (c == 'O') { phase = GO; n = -STILL; } else if (c == 'D') phase = GO; next = 0; }

        /** One tick. False once in the middle with nothing to do. */
        boolean step() {
            if (next != 0) nextAge++;
            if (k == 0) return false;
            pace = next != 0 ? k == 'A' ? 3 : 2 : 1;         // something else was asked for: on the same pictures, two at a time
            rate = Math.min(pace, rate + .1f);
            if (rate > pace) rate = pace;
            n += phase == GO && n < 0 ? 1 : rate;
            int[] p = plan(k);
            if (phase == LEAD && n >= FADE) { phase = GO; n = 0; }
            else if (phase == GO) {
                boolean loop = k == 'O' || k == 'A';
                int end = next != 0 && !loop ? p[0] : hold;
                if (n >= end) {
                    if (loop) { phase = TAIL; n = 0; } else { from = there(Math.round(n)); phase = BACK; n = 0; }
                }
            } else if (phase == BACK && n >= p[2]) { phase = TAIL; n = k == 'D' ? FADE : 0; }
            if (phase == TAIL && n >= FADE) { k = 0; phase = LEAD; n = 0; rate = 1; return false; }
            return true;
        }
    }
    final Eye eye = new Eye();

    /** Files of the pictures: the fan and switching off use those of another button. */
    static char files(char k) { return k == 'N' ? 'B' : k == 'X' ? 'R' : k; }
    /** Two pictures and how much of the second. */
    int a, b; float mixed;
    volatile int waits;                                      // ticks the camera stood still for a picture not read yet
    private void find(char k, double u) {
        float[] p = places.get(files(k));
        if (p == null) { a = b = -1; return; }
        int lo = 0, hi = p.length - 1;
        while (hi - lo > 1) { int m = (lo + hi) >>> 1; if (p[m] <= u) lo = m; else hi = m; }
        float gap = p[hi] - p[lo], f = gap <= 0 ? 0 : (float) cl((u - p[lo]) / gap);
        if (f < .02f) f = 0; else if (f > .98f) f = 1;
        if (gap > .008f || k == 'O') f = f < .5f ? 0 : 1;               // quick there: one true picture, never two half ones far apart
        int base = ALL.indexOf(files(k)) * 1000;
        a = base + (f == 1 ? hi : lo); b = base + (f == 0 ? lo : hi); mixed = f == 1 ? 0 : f;
    }

    private final Eye ahead = new Eye();
    /** The pictures due in the next ticks, the nearest first. */
    int next(int[] into, int ticks) {
        int c = 0, a0 = a, b0 = b;
        float m0 = mixed;
        ahead.copy(eye);
        for (int t = 0; t < ticks; t++) {
            if (ahead.k == 0) { if (ahead.next == 0) break; ahead.start(ahead.next); }
            if (ahead.k != 'D') {
                find(ahead.k, ahead.at());
                for (int j = 0; j < 2 && a >= 0; j++) { int id = j == 0 ? a : b; boolean in = false; for (int i = 0; i < c; i++) in |= into[i] == id; if (!in && c < into.length) into[c++] = id; }
            }
            if (c == into.length) break;
            ahead.step();
        }
        a = a0; b = b0; mixed = m0;                          // the picture on screen stays the one of now
        return c;
    }

    // ---------------------------------------------------------------- what is asked of it

    /** left, right, fan, seat left, seat right, then as 0 or 1: ac, max, auto, recycle, front, rear, screen, chest, feet, off. */
    static final int LEFT = 0, RIGHT = 1, FAN = 2, SEAT_L = 3, SEAT_R = 4, AC = 5, MAX = 6, AUTO = 7, RECYCLE = 8, FRONT = 9, REAR = 10, SCREEN = 11, CHEST = 12, FEET = 13, OFF = 14;

    /** The button that was pressed, from what the car said before and says now; 0: nothing for the camera. */
    static char button(float[] was, float[] now) {
        if (was == null) return now[OFF] > 0 ? 0 : 'O';
        boolean[] on = new boolean[15];
        for (int i = 0; i < 15; i++) on[i] = now[i] > 0 && !(was[i] > 0);
        if (on[OFF]) return 'X';
        if (on[FRONT]) return 'W';
        if (was[OFF] > 0 && now[OFF] == 0) return 'O';
        if (on[REAR]) return 'L';
        if (now[OFF] > 0) return now[SEAT_L] != was[SEAT_L] && now[SEAT_L] > 0 ? 'S' : now[SEAT_R] != was[SEAT_R] && now[SEAT_R] > 0 ? 'D' : 0;
        if (on[AUTO]) return 'A';
        if (on[RECYCLE]) return 'C';
        if (on[AC] || on[MAX]) return 'F';
        if (now[SEAT_L] != was[SEAT_L] && now[SEAT_L] > 0) return 'S';
        if (now[SEAT_R] != was[SEAT_R] && now[SEAT_R] > 0) return 'D';
        boolean l = other(now[LEFT], was[LEFT]), r = other(now[RIGHT], was[RIGHT]);
        if (l && r || r && now[RIGHT] == now[LEFT] && Math.abs(now[RIGHT] - was[RIGHT]) > .6f) return 'R';
        if (l) return 'T';
        if (r) return 'D';
        for (int i = SCREEN; i <= FEET; i++) if (on[i]) return i == SCREEN ? 'V' : i == FEET ? 'P' : 'B';
        for (int i = SCREEN; i <= FEET; i++) if (now[i] != was[i]) return now[SCREEN] > 0 ? 'V' : now[FEET] > 0 ? 'P' : now[CHEST] > 0 ? 'B' : 0;
        return now[FAN] != was[FAN] && now[FAN] > 0 ? 'N' : 0;
    }
    private static boolean other(float a, float b) { return a != b && !(Float.isNaN(a) && Float.isNaN(b)); }

    private void ask(char c) {
        if (c == 0) return;
        int r = rank(c);
        if (eye.k == c) {
            if ("TDRNS".indexOf(c) >= 0 && eye.phase <= GO && eye.next == 0) eye.hold = Math.max(eye.hold, Math.round(eye.phase == LEAD ? 0 : eye.n) + 102);
            if (eye.phase <= GO) return;                     // pressed again: the camera stays, the air alone changes
            if (eye.next == 0 && "TDRNS".indexOf(c) >= 0) return;
        }
        if (eye.k != 0 && eye.phase <= GO && tau < NEW && r < eye.rank) return;   // one button changes several things, said one after the other
        if (eye.next != 0 && eye.nextRank > r && eye.nextAge < NEW) return;
        eye.next = c; eye.nextRank = r; eye.nextAge = 0;
    }

    // ---------------------------------------------------------------- values

    /** Follows without ever starting or stopping at once. */
    static final class Spring {
        double x, v, to; final double w;
        Spring(double w) { this.w = w; }
        void set(double y) { x = to = y; v = 0; }
        void step() { double h = 1 / 60., e = Math.exp(-w * h), d = x - to, c = v + w * d; x = to + (d + c * h) * e; v = (v - w * c * h) * e; }
    }
    final Spring left = new Spring(4), right = new Spring(4), fan = new Spring(4.5), chest = new Spring(6), feet = new Spring(6), glass = new Spring(6.5), front = new Spring(9), seatL = new Spring(7), seatR = new Spring(7), lum = new Spring(4);
    private final Spring[] all = {left, right, fan, chest, feet, glass, front, seatL, seatR, lum};
    float fog, clear, ice, thaw, wires, melt, ring, crystals, wave;
    double t, puff, air0;                                    // clock, air, and how far the ribbons have gone
    int tau;                                                 // ticks since the camera left the middle, as the film counts
    private float[] now = new float[15];
    private int waved = 999;
    final float[] pastL = new float[64], pastR = new float[64];
    int past;
    boolean awake;

    /** The colours: 15 for LO, 33 for HI. */
    private static float warmth(float t) { return t == Cabin.LO ? 15 : t == Cabin.HI ? 33 : Float.isNaN(t) ? 21 : t; }

    void said(float[] was, float[] n) {
        char c = button(was, n);
        if (n[SEAT_L] > now[SEAT_L]) waved = 0;
        now = n.clone();
        if (awake) ask(c); else { eye.next = c; eye.nextRank = rank(c); eye.nextAge = 0; asleep = 0; }
    }
    private int asleep;

    /** The window opens: at once with the values it closed on, so that what changes is seen changing. */
    void wake(float[] was, float[] n) {
        awake = true;
        char c = eye.next;
        eye.k = 0; eye.next = c; eye.phase = LEAD; eye.n = 0; eye.rate = 1;
        now = n.clone();
        float[] f = was == null ? n : was;
        left.set(warmth(f[LEFT])); right.set(warmth(f[RIGHT])); fan.set(f[FAN]); chest.set(f[CHEST]); feet.set(f[FEET]); glass.set(f[SCREEN]); front.set(f[FRONT]); seatL.set(f[SEAT_L]); seatR.set(f[SEAT_R]);
        lum.set(c == 'O' ? 0 : 1);
        java.util.Arrays.fill(pastL, (float) left.x); java.util.Arrays.fill(pastR, (float) right.x);
        still();
        tau = 0;
    }
    void rest() { awake = false; eye.k = eye.next = 0; still(); }
    private void still() { fog = clear = ice = thaw = wires = melt = ring = crystals = 0; }

    private static float near(float a, double b, float most) { return (float) (a + Math.max(-most, Math.min(most, b - a))); }
    private double up(double from, double length) { return soft((tau / 60. - from) / length); }
    private double line(double from, double length) { return cl((tau / 60. - from) / length); }

    private int stuck;
    private final Eye trial = new Eye();

    /** One sixtieth of a second. The camera waits for its pictures, never the air. */
    void tick(Has has) {
        t += 1 / 60.;
        if (eye.k == 0 && eye.next != 0) {
            char c = eye.next;
            boolean dark = c != 'O' || lum.x < .02;          // switched on again while lit: it goes dark first
            if (dark && (has(c, 0, has) || ++stuck > 60)) { eye.start(c); tau = c == 'O' ? -STILL : c == 'D' ? 0 : -FADE; still(); stuck = 0; if (c == 'O') { fan.set(0); chest.set(0); feet.set(0); glass.set(0); front.set(0); } }
        } else if (eye.k == 'X' && eye.next == 'O' && lum.x < .02) eye.k = 0;   // already dark: no need to come back first
        else if (eye.k != 0) {
            trial.copy(eye);
            trial.step();
            boolean ok = trial.k == 0 || trial.k == 'D';
            if (!ok) { find(trial.k, trial.at()); ok = a < 0 || has.at(a) && has.at(b); }
            if (ok || ++stuck > 24) {
                int was = eye.phase;
                eye.step();
                tau++;
                if (was != BACK && eye.phase == BACK) tau = Math.max(tau, plan(eye.k)[1]);
                stuck = 0;
            } else waits++;
        }
        char k = eye.k;
        // real values, but for what the film shows of its own
        boolean opening = k == 'O' && tau < 87 || eye.next == 'O' && k == 0;
        double c = now[CHEST], f = now[FEET], g = now[SCREEN];
        if (k == 'A' && eye.phase == GO && tau < 330 && now[OFF] == 0) { c = tau < 78 || tau > 288 ? 1 : 0; g = tau >= 78 && tau < 192 ? 1 : 0; f = tau >= 162 && tau < 312 ? 1 : 0; }   // AUTO goes round every place
        if (k == 'C' && tau >= 12 && tau < 228) { c *= .35; f *= .35; g *= .35; }
        chest.to = opening ? 0 : c; feet.to = opening ? 0 : f; glass.to = opening ? 0 : g; front.to = opening ? 0 : now[FRONT];
        fan.to = opening || now[OFF] > 0 ? 0 : now[FAN];
        left.to = warmth(now[LEFT]); right.to = warmth(now[RIGHT]);
        seatL.to = now[SEAT_L]; seatR.to = now[SEAT_R];
        lum.to = eye.next == 'O' && k == 0 || k == 'X' && tau > 84 ? 0 : 1;
        for (Spring s : all) s.step();
        if (eye.next == 'O' && (k == 0 || k == 'X')) { lum.x = Math.max(0, lum.x - .05); lum.v = 0; }
        fog = near(fog, k == 'V' ? up(.2, .8) * (1 - up(4.1, .3)) : 0, .1f);
        clear = near(clear, k == 'V' ? line(1.05, 2.7) : 0, .04f);
        ice = near(ice, k == 'W' ? up(0, .8) * (1 - up(3.9, .2)) : 0, .1f);
        thaw = near(thaw, k == 'W' ? line(1.1, 2.7) : 0, .04f);
        wires = near(wires, k == 'L' ? line(1.5, 1.5) : 0, .04f);
        melt = near(melt, k == 'L' ? line(2.2, 2.6) : 0, .04f);
        ring = near(ring, k == 'C' ? up(.3, 1.3) * (1 - up(3.5, 1)) : 0, .06f);
        crystals = near(crystals, k == 'F' ? up(.6, 1.1) * (1 - up(3.4, .9)) : 0, .06f);
        wave = ++waved < 78 ? 1 - waved / 78f : 0;
        puff += (.35 + Math.max(0, fan.x) * .07) / 60;
        past = past + 1 & 63;
        pastL[past] = (float) left.x; pastR[past] = (float) right.x;
        if (k != 0 && k != 'D') find(k, eye.at()); else a = b = -1;
    }
    private boolean has(char k, double u, Has h) { if (k == 'D') return true; find(k, u); return a < 0 || h.at(a) && h.at(b); }

    double u() { return eye.at(); }
    double seen() { return a < 0 ? 0 : eye.seen(); }
    /** Turned towards the passenger, 0 to 1. */
    double aside() { return eye.k == 'D' ? eye.at() : 0; }
    float before(boolean l, int step) { return (l ? pastL : pastR)[past - step * 17 & 63]; }
    double strength() { return Math.sqrt(cl(fan.x / 7)) * cl(fan.x / .8); }
}
