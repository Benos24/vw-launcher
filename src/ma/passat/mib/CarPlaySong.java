package ma.passat.mib;

import java.io.DataInputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/**
 * Song on CarPlay, as ZLINK gives it to other programs of the unit: a server of its own on 127.0.0.1:1555 (read in ZLINK 6.2.4, libzlink_metadata.so).
 * Each message: type and length (little endian), then the content. Type 10 = "now playing" of the iPhone, only what has changed.
 * Type 14 = the cover, a picture as it is (JPEG), which does not say of which song.
 * Listens only, never writes. ZLINK serves one program at a time: one link for the whole process, never closed by us.
 * ZLINK only asks the iPhone for songs when its "HUD" option is on: connected without any message = option off.
 */
final class CarPlaySong {
    static final CarPlaySong it = new CarPlaySong();

    private String title, artist, album;
    private android.graphics.Bitmap art;
    private long artAt = -10_000;
    private int arts, artSize;
    private long dur, pos, at;
    private int status = -1;       // 0 stopped, 1 playing, 2 paused
    private int all, songs;
    private String kinds = "";    // the other sorts of messages, each once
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

    synchronized void forget() { title = artist = album = null; art = null; dur = pos = at = 0; status = -1; }

    synchronized boolean known() { return title != null; }
    /** Null when it has not said. */
    synchronized Boolean playing() { return status < 0 ? null : status != 0 && status != 2; }

    synchronized void lend(Tw.Now n) {
        n.title = title;
        n.artist = artist;
        n.art = art;
        n.dur = at == 0 ? 0 : dur;   // no false progress
        n.pos = pos;
        n.at = at;
    }

    synchronized String report() { return state + ", " + all + " messages, " + songs + " de musique" + kinds + (title == null ? "" : " : " + title)
            + "\nPochettes CarPlay : " + arts + (arts == 0 ? "" : ", " + artSize / 1024 + " Ko, il y a " + (android.os.SystemClock.elapsedRealtime() - artAt) / 1000 + " s") + (art == null ? ", aucune affichée" : ", affichée " + art.getWidth() + "x" + art.getHeight()); }

    private void listen() {
        while (true) {
            try (Socket s = new Socket()) {
                s.connect(new InetSocketAddress("127.0.0.1", 1555), 1000);
                say("relié");
                DataInputStream in = new DataInputStream(s.getInputStream());
                while (true) {
                    int type = Integer.reverseBytes(in.readInt()), n = Integer.reverseBytes(in.readInt());
                    if (n < 0 || n > 8 << 20) throw new java.io.IOException();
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

    /** A cover belongs to the song said before it; a little before the title, to the one that comes. */
    private static final long EARLY = 1500;

    /** From the message, or from the file ZLINK leaves beside it. Null when it is no picture. */
    void picture(byte[] b, int from, long now) {
        android.graphics.Bitmap p = b.length - from < 64 ? null : read(b, from);
        if (p == null) return;
        Runnable r;
        synchronized (this) { art = p; artAt = now; arts++; artSize = b.length - from; r = heard; }
        if (r != null) r.run();
    }
    synchronized long artAge(long now) { return now - artAt; }

    /** Reduced while it is read: 400 dots are enough for the largest place it has. */
    private static android.graphics.Bitmap read(byte[] b, int from) {
        try {
            android.graphics.BitmapFactory.Options o = new android.graphics.BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            android.graphics.BitmapFactory.decodeByteArray(b, from, b.length - from, o);
            o.inJustDecodeBounds = false;
            for (o.inSampleSize = 1; Math.max(o.outWidth, o.outHeight) / (o.inSampleSize * 2) >= 300; ) o.inSampleSize *= 2;
            return android.graphics.BitmapFactory.decodeByteArray(b, from, b.length - from, o);
        } catch (RuntimeException | OutOfMemoryError e) { return null; }
    }
    /** Where the picture starts: a few bytes may stand before it. */
    private static int start(byte[] b) {
        for (int i = 0; i < Math.min(b.length - 3, 64); i++) if ((b[i] & 255) == 0xFF && (b[i + 1] & 255) == 0xD8 && (b[i + 2] & 255) == 0xFF || (b[i] & 255) == 0x89 && b[i + 1] == 'P' && b[i + 2] == 'N' && b[i + 3] == 'G') return i;
        return 0;
    }

    void take(int type, byte[] b, long now) {
        if (type == 14) { synchronized (this) { all++; } picture(b, start(b), now); return; }
        Runnable r;
        synchronized (this) {
            all++;
            if (type != 10) { if (kinds.length() < 30 && !(kinds + " ").contains(" " + type + " ")) kinds += " " + type; return; }
            songs++;
            String was = title, by = artist, of = album;
            each(b, 0, b.length, (group, from, to) -> each(b, from, to, (id, f, t) -> {
                if (group == 0) {
                    if (id == 1) title = text(b, f, t);
                    else if (id == 4) dur = number(b, f, t);
                    else if (id == 6) album = text(b, f, t);
                    else if (id == 12) artist = text(b, f, t);
                } else if (group == 1) {
                    if (id == 0) { if (at > 0 && status == 1) pos += now - at; at = at > 0 ? now : 0; status = (int) number(b, f, t); }
                    else if (id == 1) { pos = number(b, f, t); at = now; }
                }
            }));
            // another song: its cover comes after it, or has just come. Same album, same artist: it keeps the one it has, the phone may not send it again. No cover rather than a wrong one
            boolean same = album != null && album.equals(of) && java.util.Objects.equals(artist, by);
            if (now - artAt > EARLY && !same && (!java.util.Objects.equals(title, was) || !java.util.Objects.equals(album, of))) art = null;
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