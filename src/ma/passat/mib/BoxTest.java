package ma.passat.mib;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * One trial, parked, asked for by the driver: does the car's box give the engine figures sooner when they are asked for? 10 s of listening, 10 s with a
 * question every half second (what the stock Car info service already sends that box), 5 s of listening again to see that it still speaks.
 * It ends by itself at anything unusual. No Android here: checked by tools/BoxTestCheck.java. Times in ms.
 */
final class BoxTest {
    static final int READY = 3000, LISTEN = 10_000, ASK = 10_000, AFTER = 5000, GAP = 500;
    static final int SILENCE = 2500;                 // its longest silence in the car was 1.7 s
    private static final int LONG = READY + LISTEN + ASK + AFTER;

    interface Box { void ask(); }

    private final Box box;
    private final long start;
    private long heardAt, askedAt = -1;
    private boolean waiting;                          // a question without any frame since: never two at once
    private int asked, rpm = -1;
    private final Part before = new Part(), during = new Part(), after = new Part();
    private final List<Integer> delays = new ArrayList<>();
    private String stopped;
    private boolean over;

    /** One of the three moments. */
    private static final class Part {
        int frames, fresh, keys;
        float each(int ms) { return frames == 0 ? 0 : ms / 1000f / frames; }
    }

    BoxTest(Box box, long now) { this.box = box; start = heardAt = now; }

    /** Why it cannot start or go on, null when all is well. brake, as Drive.brake says it: 1 = RELEASED, 0 = on, -1 = the car has not said. */
    static String refusal(boolean linked, float rpm, float speed, int brake, boolean reversing) {
        return !linked || Float.isNaN(rpm) || Float.isNaN(speed) ? "la voiture n'envoie rien"
                : speed > 0 ? "la voiture roule" : reversing ? "marche arrière engagée" : rpm < 500 ? "moteur arrêté"
                : brake < 0 ? "frein à main inconnu, réessayez dans une minute" : brake != 0 ? "frein à main desserré" : null;
    }

    private Part part(long now) {
        long t = now - start - READY;
        return t < 0 ? null : t < LISTEN ? before : t < LISTEN + ASK ? during : t < LISTEN + ASK + AFTER ? after : null;
    }

    /** An engine frame came. */
    void frame(int r, long now) {
        if (over) return;
        heardAt = Math.max(heardAt, now);
        Part p = part(now);
        if (p != null) { p.frames++; if (r != rpm) p.fresh++; }
        rpm = r;
        if (waiting && now >= askedAt) { waiting = false; delays.add((int) (now - askedAt)); }
    }

    /** The unit told its volume: a key of the wheel got through. */
    void key(long now) { Part p = over ? null : part(now); if (p != null) p.keys++; }

    /** Several times a second. refusal: what refusal() says at this moment. */
    void tick(long now, String refusal) {
        if (over) return;
        if (refusal != null) { stop(refusal); return; }
        if (now - heardAt > SILENCE) { stop("le boîtier ne répond plus"); return; }
        if (now - start >= LONG) { over = true; return; }
        if (part(now) == during && !waiting && now - askedAt >= GAP) { waiting = true; askedAt = now; asked++; box.ask(); }
    }

    void stop(String why) { if (!over) { over = true; stopped = why; } }

    boolean over() { return over; }
    boolean finished() { return over && stopped == null; }
    float done(long now) { return over ? 1 : Math.max(0, Math.min(1, (now - start) / (float) LONG)); }

    String title(long now) {
        if (stopped != null) return "Essai arrêté : " + stopped;
        if (over) return verdict();
        long t = now - start - READY;
        return t < 0 ? "Début dans " + (-t + 999) / 1000 : t < LISTEN ? "1. Accélérez par petits coups" : t < LISTEN + ASK ? "2. Accélérez encore, et volume au volant" : "3. Ne touchez plus à rien";
    }

    int left(long now) { return (int) Math.max(0, (start + LONG - now + 999) / 1000); }

    private String verdict() {
        if (after.frames == 0) return "Le boîtier s'est tu après l'essai";
        if (before.frames == 0 || during.frames < before.frames * 1.3f) return "Aucun gain";
        return during.fresh < before.fresh * 1.3f ? "Plus de messages, mais valeurs répétées" : "Valeurs plus rapides et neuves";
    }

    private int delay() { if (delays.isEmpty()) return -1; List<Integer> l = new ArrayList<>(delays); Collections.sort(l); return l.get(l.size() / 2); }

    private static String line(String name, Part p, int ms) {
        return String.format(Locale.FRANCE, "%s : %d messages, un toutes les %.2f s, %d valeurs neuves, volume %d", name, p.frames, p.each(ms), p.fresh, p.keys);
    }

    String details() {
        return line("Sans demander", before, LISTEN) + "\n" + line("En demandant", during, ASK) + "\n" + line("Juste après", after, AFTER)
                + "\n" + "Questions : " + asked + ", " + delays.size() + " suivies d'un message" + (delay() < 0 ? "" : ", délai habituel " + delay() + " ms");
    }

    /** For the diagnostic: short, everything there holds on one photo. */
    String report() {
        return (stopped != null ? "arrêté, " + stopped : verdict()) + String.format(Locale.FRANCE, ". Messages %d / %d / %d, neufs %d / %d, questions %d, délai %s, volume %d",
                before.frames, during.frames, after.frames, before.fresh, during.fresh, asked, delay() < 0 ? "–" : delay() + " ms", during.keys);
    }
}
