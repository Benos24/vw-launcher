package ma.passat.mib;

/**
 * When the goodbye must go, from the car's messages alone. The unit is of no help (two films of 31 December 2026, against its own code): the panel is dark
 * about 3 s after the key is taken out, « key off » is only said some 9.5 s after that, and when the key is back before, nothing at all is said.
 * Then the goodbye was the first thing seen, until the engine turned. No Android here: tried by tools/KeyBackCheck.java.
 */
final class KeyBack {
    static final int DARK = 6000;                   // after the last word of the air conditioning, said when the key is taken out: the panel has been dark for a while (3.0 and 3.3 s in the films, 3 to 5 by eye)
    private static final int SURELY = 4000;         // from then on, any word is the key coming back
    static final int LONG = 60_000;                 // the car silent for that long: dark too, even if nothing was said

    private static final class Talk { long last, from; int words; boolean back; }
    private final java.util.TreeMap<Integer, Talk> talks = new java.util.TreeMap<>();
    private static final int DOOR = 5000;           // a door that opens wakes the car up: what speaks again around it is not the key (seen on 31 December 2026)
    private long shown, out;                        // goodbye on the screen; key taken out, 0 = not yet
    private long door;                              // last time one moved, 0 = none
    private String why;

    void shown(long now) { talks.clear(); shown = now; out = door = 0; why = null; }

    /** kind: number of the raw frame, or of the unit's own message. */
    void heard(int kind, long now) {
        if (kind == Cabin.U_DOORS) { door = now; for (Talk t : talks.values()) t.back = false; return; }   // one opens a door to leave
        Talk t = talks.get(kind);
        if (t == null) { talks.put(kind, t = new Talk()); t.last = shown; t.from = shown; }
        long quiet = now - t.last;
        if (quiet > (kind == Cabin.CAR ? 2500 : 5000)) t.back = door == 0 || now - door > DOOR;                  // whoever speaks steadily again after a silence: the key is back
        if (quiet > 2000 || t.words == 0) { t.from = now; t.words = 0; }
        t.words++;
        boolean air = kind == Cabin.U_AIR || kind == Cabin.AIR;
        if (out > 0 && now - out > SURELY) why = "mot de la voiture après le noir";
        else if (air && silence(now) > 2000) out = now;
        t.last = now;
        if (t.back && t.words >= 3 && now - t.from >= 1450) why = "la voiture reparle (" + kind + ")";
    }

    /** ms since the engine side of the car said anything. */
    private long silence(long now) { Talk t = talks.get(Cabin.CAR); return now - (t == null ? shown : t.last); }

    /** Why the goodbye must go now, null = it stays. */
    String over(long now) {
        if (why != null) return why;
        if (out > 0 && now - out >= DARK) return "clé retirée, écran noir";
        return silence(now) > LONG ? "une minute de silence" : null;
    }
}
