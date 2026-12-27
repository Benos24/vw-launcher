package ma.passat.mib;

/** Kilometres left before the oil change, counted down on the car's own odometer. */
final class Service {
    static final int EVERY = 10_000, MOST = 30_000;
    private static final int SOON = 3000, NOW = 1000;

    private int due;            // odometer at which it is to be done, 0 = not known yet
    private int left = -1;      // what the driver has typed, until the car gives its odometer: the count starts there
    private int seen;           // last odometer, so that the figure stays with the engine off
    boolean changed;            // to be saved

    void set(int km) { left = Math.max(0, Math.min(MOST, km)); due = 0; changed = true; }

    void odometer(int km) {
        if (km <= 0) return;
        if (left >= 0) { due = km + left; left = -1; changed = true; }
        if (km != seen) { seen = km; changed = true; }
    }

    boolean known() { return left >= 0 || due > 0; }
    /** Below 0: late. Means nothing when not known. */
    int left() { return left >= 0 ? left : due - seen; }
    boolean soon() { return known() && left() <= SOON; }
    boolean now() { return known() && left() < NOW; }

    String save() { changed = false; return due + ";" + left + ";" + seen; }

    void load(String s) {
        if (s == null) return;
        try {
            String[] p = s.split(";");
            int d = Integer.parseInt(p[0]), l = Integer.parseInt(p[1]), k = Integer.parseInt(p[2]);
            due = d; left = l; seen = k;
        } catch (RuntimeException ignored) { }   // damaged: to be typed again
    }
}
