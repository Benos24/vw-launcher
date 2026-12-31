package ma.passat.mib;

import android.view.Choreographer;

/** For the diagnostic: how regularly the pictures follow each other while a page slides, in the car itself, which no simulator tells. Nothing runs outside a slide. */
final class Flow {
    private static final int LATE = 25, MOST = 3000;   // ms: more than one picture missed at 60 a second; a slide never lasts that long
    private static int slides, pictures, late;
    private static long worst, last, since;
    private static boolean on;

    private static final Choreographer.FrameCallback EACH = new Choreographer.FrameCallback() {
        @Override public void doFrame(long ns) {
            if (!on) return;
            long now = ns / 1_000_000, gap = now - last;
            if (last > 0) { pictures++; if (gap >= LATE) late++; worst = Math.max(worst, gap); } else since = now;
            last = now;
            if (now - since > MOST) on = false; else Choreographer.getInstance().postFrameCallback(this);
        }
    };

    static void start() {
        if (on) return;
        on = true;
        slides++;
        last = 0;
        Choreographer.getInstance().removeFrameCallback(EACH);
        Choreographer.getInstance().postFrameCallback(EACH);
    }

    static void stop() { on = false; }

    static String report() { return "Balayages : " + slides + ", " + pictures + " images, " + late + " en retard" + (pictures == 0 ? "" : " (" + Math.round(100f * late / pictures) + " %), la pire " + worst + " ms"); }
}
