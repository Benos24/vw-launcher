package ma.passat.mib;

/**
 * Which picture of the doors is due: one door moves at a time, from the state shown to the state said by the car, back again when it changes its mind.
 * No Android here: tried by tools/SwingCheck.java. A state has one bit a door, in the order of Cabin.open.
 */
final class Swing {
    interface Has { boolean at(String name); }
    static final float PACE = 30;                            // pictures a second, as in the film approved

    int base;                                                // those that stand open, without the one that moves
    int door = -1;                                           // the one that moves
    float k;                                                 // how many pictures it has opened
    int n = 32;
    private boolean fast;                                    // twice the pace: one picture out of two

    void copy(Swing s) { base = s.base; door = s.door; k = s.k; n = s.n; fast = s.fast; }
    void jump(int state) { base = state; door = -1; k = 0; }
    /** What it looks like once this movement is over. */
    int state() { return door < 0 ? base : base | 1 << door; }

    /** True while something moves. */
    boolean step(float dt, int want, Has has) {
        if (door < 0) {
            int d = base ^ want;
            if (d == 0) return false;
            door = Integer.numberOfTrailingZeros(d);
            boolean opens = (want >> door & 1) == 1;
            if (!opens) base &= ~(1 << door);
            n = has.at("C" + bits(base) + "_" + door + "_33") ? 40 : 32;
            k = opens ? 0 : n;
        }
        boolean opens = (want >> door & 1) == 1;
        float pace = pace(want);
        fast = pace > 1;
        k += (opens ? 1 : -1) * dt * PACE * pace;
        if (k >= n) { base |= 1 << door; door = -1; }
        else if (k <= 0) door = -1;
        return door >= 0 || base != want;
    }

    /** Several at once: twice as quick; anything between would show some pictures longer than others. */
    float pace(int want) { return ((base ^ want) & ~(1 << (door < 0 ? Integer.numberOfTrailingZeros(base ^ want) : door))) == 0 ? 1 : 2; }

    private static String bits(int s) { StringBuilder b = new StringBuilder(5); for (int i = 0; i < 5; i++) b.append((char) ('0' + (s >> i & 1))); return b.toString(); }

    /** Half pictures always go the same way: each one stays two refreshes. */
    private int shown() { int i = (int) Math.floor(k + .51f); return fast ? i & ~1 : i; }

    /** view: C whole middle, F window. */
    String name(char view) {
        if (door < 0) return view + bits(base);
        int i = shown();
        return i <= 0 ? view + bits(base) : i >= n ? view + bits(base | 1 << door) : view + bits(base) + "_" + door + (i < 10 ? "_0" : "_") + i;
    }

    /** 0 shut, 1 open: the pictures follow this curve (v35, passages.py). */
    float open(int i) {
        if (i != door) return base >> i & 1;
        float t = Math.max(0, Math.min(1, shown() / (float) n));
        return t * t * t * (t * (6 * t - 15) + 10);
    }
}
