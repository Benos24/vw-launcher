package com.zjinnova.zlink;

/** Faux CarPlay : une session sans etat ni titre, comme le vrai. Relie : am broadcast -a com.zjinnova.zlink --es status CONNECTED --es phoneMode carplay_wireless (ou DISCONNECT). */
public class A extends android.app.Activity {
    static android.media.session.MediaSession s;
    @Override protected void onCreate(android.os.Bundle b) {
        super.onCreate(b);
        if (s == null) { s = new android.media.session.MediaSession(getApplicationContext(), "zlink"); s.setActive(true); }
        moveTaskToBack(true);
    }
}
