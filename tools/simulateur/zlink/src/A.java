package com.zjinnova.zlink;

import java.io.*;

/** Faux CarPlay : une session sans etat ni titre, comme le vrai. Relie : am broadcast -a com.zjinnova.zlink --es status CONNECTED --es phoneMode carplay_wireless (ou DISCONNECT).
 *  Serveur des morceaux (127.0.0.1:1555, comme le vrai avec son option HUD) :
 *  am broadcast -a fausse.morceau --es titre 'Zahri' --es artiste 'Inkonnu' --ei duree 200000 --ei position 5000 --ei etat 1 ; --es album ; pochette : --es image /sdcard/x.jpg ; rien n'est envoye pour ce qui manque. */
public class A extends android.app.Activity {
    static android.media.session.MediaSession s;
    static volatile java.net.Socket client;
    @Override protected void onCreate(android.os.Bundle b) {
        super.onCreate(b);
        if (s == null) {
            s = new android.media.session.MediaSession(getApplicationContext(), "zlink"); s.setActive(true);
            new Thread(() -> {
                try (java.net.ServerSocket srv = new java.net.ServerSocket(1555, 1)) {
                    while (true) { client = srv.accept(); try { while (client.getInputStream().read() >= 0) { } } catch (IOException e) { } }
                } catch (IOException e) { android.util.Log.e("FAUXZLINK", "serveur", e); }
            }).start();
            getApplicationContext().registerReceiver(new android.content.BroadcastReceiver() {
                @Override public void onReceive(android.content.Context c, android.content.Intent i) {
                    try {
                        if (i.hasExtra("image")) {   // type 14 : la pochette, telle quelle
                            byte[] j = java.nio.file.Files.readAllBytes(new File(i.getStringExtra("image")).toPath()), t = {14, 0, 0, 0, (byte) j.length, (byte) (j.length >> 8), (byte) (j.length >> 16), 0};
                            new Thread(() -> { try { OutputStream o = client.getOutputStream(); o.write(t); o.write(j); o.flush(); } catch (Exception e) { android.util.Log.e("FAUXZLINK", "envoi", e); } }).start();
                            return;
                        }
                        ByteArrayOutputStream m = new ByteArrayOutputStream(), p = new ByteArrayOutputStream(), all = new ByteArrayOutputStream();
                        if (i.hasExtra("titre")) put(m, 1, (i.getStringExtra("titre") + "\0").getBytes("UTF-8"));
                        if (i.hasExtra("duree")) put(m, 4, four(i.getIntExtra("duree", 0)));
                        if (i.hasExtra("album")) put(m, 6, (i.getStringExtra("album") + "\0").getBytes("UTF-8"));
                        if (i.hasExtra("artiste")) put(m, 12, (i.getStringExtra("artiste") + "\0").getBytes("UTF-8"));
                        if (i.hasExtra("etat")) put(p, 0, new byte[]{(byte) i.getIntExtra("etat", 0)});
                        if (i.hasExtra("position")) put(p, 1, four(i.getIntExtra("position", 0)));
                        if (m.size() > 0) put(all, 0, m.toByteArray());
                        if (p.size() > 0) put(all, 1, p.toByteArray());
                        byte[] a = all.toByteArray(), h = new byte[8];
                        h[0] = 10; h[4] = (byte) a.length; h[5] = (byte) (a.length >> 8);
                        new Thread(() -> { try { OutputStream o = client.getOutputStream(); o.write(h); o.write(a); o.flush(); } catch (Exception e) { android.util.Log.e("FAUXZLINK", "envoi", e); } }).start();
                    } catch (IOException e) { }
                }
            }, new android.content.IntentFilter("fausse.morceau"));
        }
        moveTaskToBack(true);
    }
    static byte[] four(int v) { return new byte[]{(byte) (v >> 24), (byte) (v >> 16), (byte) (v >> 8), (byte) v}; }
    static void put(ByteArrayOutputStream o, int id, byte[] v) throws IOException { int n = v.length + 4; o.write(n >> 8); o.write(n); o.write(id >> 8); o.write(id); o.write(v); }
}