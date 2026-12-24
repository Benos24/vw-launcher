package ma.passat.mib;

import java.io.DataInputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/**
 * Song on CarPlay, as ZLINK gives it to other programs of the unit: a server of its own on 127.0.0.1:1555 (read in ZLINK 6.2.4, libzlink_metadata.so).
 * Each message: type and length (little endian), then the content. Type 10 = "now playing" of the iPhone, only what has changed.
 * Listens only, never writes. ZLINK serves one program at a time: one link for the whole process, never closed by us.
 * ZLINK only asks the iPhone for songs when its "HUD" option is on: connected without any message = option off.
 */
final class CarPlaySong {
    static final CarPlaySong it = new CarPlaySong();

    private String title, artist;
    private long dur, pos, at;
    private int status = -1;       // 0 stopped, 1 playing, 2 paused
    private int all, songs;
    private String state = "pas essayé";
    private Runnable heard;
    private boolean started;

    /** news: called from another thread. */
    synchronized void open(Runnable news) {
        heard = news;
        if (started) return;
        started = true;
        Thread t = new Thread(this::listen, "carplay-song");
        t.setDaemon(true);
        t.start();
    }

    synchronized void close(Runnable news) { if (heard == news) heard = null; }

    synchronized void forget() { title = artist = null; dur = pos = at = 0; status = -1; }

    synchronized boolean known() { return title != null; }
    /** Null when it has not said. */
    synchronized Boolean playing() { return status < 0 ? null : status != 0 && status != 2; }

    synchronized void lend(Tw.Now n) {
        n.title = title;
        n.artist = artist;
        n.dur = at == 0 ? 0 : dur;   // no false progress
        n.pos = pos;
        n.at = at;
    }

    synchronized String report() { return state + ", " + all + " messages, " + songs + " de musique" + (title == null ? "" : " : " + title); }

    private void listen() {
        while (true) {
            try (Socket s = new Socket()) {
                s.connect(new InetSocketAddress("127.0.0.1", 1555), 1000);
                say("relié");
                DataInputStream in = new DataInputStream(s.getInputStream());
                while (true) {
                    int type = Integer.reverseBytes(in.readInt()), n = Integer.reverseBytes(in.readInt());
                    if (n < 0 || n > 1 << 20) throw new java.io.IOException();
                    byte[] b = new byte[n];
                    in.readFully(b);
                    take(type, b, android.os.SystemClock.elapsedRealtime());
                }
            } catch (Exception e) { say(e instanceof java.net.ConnectException ? "absent" : "coupé"); }
            forget();
            try { Thread.sleep(5000); } catch (InterruptedException e) { return; }
        }
    }

    private synchronized void say(String s) { state = s; }

    void take(int type, byte[] b, long now) {
        Runnable r;
        synchronized (this) {
            all++;
            if (type != 10) return;
            songs++;
            each(b, 0, b.length, (group, from, to) -> each(b, from, to, (id, f, t) -> {
                if (group == 0) {
                    if (id == 1) title = text(b, f, t);
                    else if (id == 4) dur = number(b, f, t);
                    else if (id == 12) artist = text(b, f, t);
                } else if (group == 1) {
                    if (id == 0) { if (at > 0 && status == 1) pos += now - at; at = at > 0 ? now : 0; status = (int) number(b, f, t); }
                    else if (id == 1) { pos = number(b, f, t); at = now; }
                }
            }));
            r = heard;
        }
        if (r != null) r.run();
    }

    private interface Field { void got(int id, int from, int to); }

    /** Length (itself included) and number on two bytes each, big endian, then the value. */
    private static void each(byte[] b, int from, int to, Field f) {
        while (from + 4 <= to) {
            int n = (b[from] & 255) << 8 | b[from + 1] & 255;
            if (n < 4 || from + n > to) return;
            f.got((b[from + 2] & 255) << 8 | b[from + 3] & 255, from + 4, from + n);
            from += n;
        }
    }

    private static String text(byte[] b, int from, int to) {
        int e = from;
        while (e < to && b[e] != 0) e++;
        String s = new String(b, from, e - from, StandardCharsets.UTF_8).trim();
        return s.isEmpty() ? null : s;
    }

    private static long number(byte[] b, int from, int to) {
        long v = 0;
        for (; from < to; from++) v = v << 8 | b[from] & 255;
        return v;
    }
}