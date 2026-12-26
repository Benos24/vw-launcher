package ma.passat.mib;

/**
 * One position that follows the finger, then goes to its end by itself like a spring that never bounces, with the speed the finger had. Everything on the page is
 * drawn from it: nothing starts on its own. No Android in this class.
 */
final class Slide {
    float p;                         // where it is
    int to;                          // where it goes
    boolean held;                    // under the finger
    private float v, q, aim;
    private boolean flung;
    private final float stiff;

    Slide(float stiff) { this.stiff = stiff; }

    void set(int at) { p = q = aim = to = at; v = 0; held = flung = false; }
    void take() { held = true; flung = false; q = p; v = 0; }
    /** Where the finger leaves it going, a moment later. */
    float thrown() { return p + v * .14f; }
    void drop(int to) { held = false; flung = p != to || v != 0; this.to = to; }
    boolean still() { return !held && p == to && v == 0; }

    /** s: seconds since the last picture. True when it has moved. */
    boolean step(float s) {
        if (still() || s <= 0) return false;
        s = Math.min(s, .05f);
        if (held) { v += (Math.max(-6, Math.min(6, (p - q) / s)) - v) * .6f; q = p; aim = p; return true; }
        if (flung) { aim = to; flung = false; }
        aim += (to - aim) * (1 - (float) Math.exp(-s * 20));   // a tap starts softly
        if (Math.abs(to - aim) < .0002f) aim = to;
        float h = s / 4;
        for (int i = 0; i < 4; i++) { v += (stiff * stiff * (aim - p) - 2 * stiff * v) * h; p += v * h; }
        if (Math.abs(to - p) < .0006f && Math.abs(v) < .006f) { p = q = aim = to; v = 0; }
        return true;
    }
}
