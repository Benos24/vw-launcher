package ma.passat.mib;

import android.graphics.Bitmap;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The pictures of a pack, ready before they are due: two threads read ahead what the page says it will need, in the memory of those already shown
 * (method measured on the TS10: 8 to 15 ms each, none late). Some stay in memory for good.
 */
final class Film {
    private final int room;                                  // pictures in memory at once, beside those that stay
    final Pack pack;
    private final Runnable news;                             // on the main thread: something asked for in vain is there
    private final Map<String, Bitmap> kept = new HashMap<>();
    private final Map<String, Slot> ready = new HashMap<>();
    private final ArrayDeque<String> fixed = new ArrayDeque<>();
    private final List<Slot> slots = new ArrayList<>();
    private List<String> wanted = new ArrayList<>();
    private int frame;
    private boolean missed;


    private static final class Slot { Bitmap b; String name; int used = -9; boolean busy; }

    Film(Pack p, Runnable news) { this(p, news, 16); }
    Film(Pack p, Runnable news, int room) {
        this.room = room;
        pack = p;
        this.news = news;
        for (int i = 0; i < 2; i++) {
            Thread t = new Thread(this::work, "film" + i);
            t.setDaemon(true);
            t.start();
        }
    }

    /** To be kept in memory, in this order. */
    synchronized void keep(List<String> names) { for (String n : names) if (!kept.containsKey(n) && !fixed.contains(n) && pack.table.containsKey(n)) fixed.add(n); notifyAll(); }

    /** Start of a frame: what was shown two frames ago may be written over. ahead: what comes next, the nearest first. */
    synchronized void frame(List<String> ahead) { frame++; wanted = ahead; notifyAll(); }

    /** Null when it is not there yet. */
    synchronized Bitmap get(String name) {
        Bitmap b = kept.get(name);
        if (b != null) return b;
        Slot s = ready.get(name);
        if (s == null) { missed = true; return null; }
        s.used = frame;
        return s.b;
    }

    synchronized boolean has(String name) { return kept.containsKey(name) || ready.containsKey(name); }

    /** Nothing more to show for now: all but those that stay is given back. */
    synchronized void empty() {
        wanted = new ArrayList<>();
        for (java.util.Iterator<Slot> i = slots.iterator(); i.hasNext(); ) { Slot s = i.next(); if (s.busy) continue; if (s.name != null) ready.remove(s.name); i.remove(); }
    }

    private Slot free() {
        if (slots.size() < room) { Slot s = new Slot(); slots.add(s); return s; }
        Slot best = null;
        for (Slot s : slots) if (!s.busy && s.used < frame - 2 && !wanted.contains(s.name) && (best == null || s.used < best.used)) best = s;
        return best;
    }

    private void work() {
        android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_DISPLAY);
        while (true) {
            String name = null;
            Slot s = null;
            synchronized (this) {
                while (true) {
                    for (String w : wanted) if (!kept.containsKey(w) && !ready.containsKey(w) && !reading(w) && pack.table.containsKey(w)) { name = w; break; }
                    if (name != null && (s = free()) != null) break;
                    name = fixed.poll();                     // those that stay, whenever nothing presses
                    if (name != null) break;
                    try { wait(); } catch (InterruptedException e) { return; }
                }
                if (s != null) { if (s.name != null) ready.remove(s.name); s.name = name; s.busy = true; }
            }
            Bitmap b = null;
            try {
                if (s != null && s.b == null) s.b = Bitmap.createBitmap(pack.most, 1, Bitmap.Config.ARGB_8888);
                b = pack.decode(name, s == null ? null : s.b);
            } catch (Exception | OutOfMemoryError e) { android.util.Log.w("VW", "image " + name, e); }
            if (b == null) android.os.SystemClock.sleep(300);    // asked again, but not in a mad rush
            boolean tell;
            synchronized (this) {
                if (s == null) { if (b != null) { b.prepareToDraw(); kept.put(name, b); } }
                else {
                    s.busy = false;
                    s.used = frame - 1;                      // just made: not to be written over at once
                    if (b == null) s.name = null; else { s.b = b; ready.put(name, s); }
                }
                tell = missed;
                missed = false;
                notifyAll();
            }
            if (tell) Ui.UI.post(news);
        }
    }

    private boolean reading(String n) { for (Slot s : slots) if (s.busy && n.equals(s.name)) return true; return false; }
}
