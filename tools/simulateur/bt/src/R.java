package com.tw.bt;

import android.content.*;
import android.media.MediaMetadata;
import android.media.session.*;

/** Faux Bluetooth de l'ecran, comme dans le diagnostic du 23 decembre 2026 : des sessions vides, une sans titre, une en pause avec le titre du telephone.
 *  am broadcast -n com.tw.bt/.R --es titre "Casanegra" --es artiste "Essai" ; sans titre : tout est ferme.
 *  --es id3 "Titre" : nouveau titre dit par le telephone, transmis seulement si on l'a demande une fois (GET_ID3_INFO), comme le vrai. */
public class R extends BroadcastReceiver {
    static MediaSession[] all;
    static boolean asked; static String id3, by;
    static void tell(Context c) { c.sendBroadcast(new Intent("com.unisound.intent.action.SEND_ID3_INFO").putExtra("musicTitle", id3).putExtra("musicArtist", by).putExtra("musicProgress", 0).putExtra("musicDuration", 200000)); }
    static boolean ready;
    @Override public void onReceive(Context c, Intent i) {
        if (!ready) { ready = true; c.getApplicationContext().registerReceiver(new R(), new IntentFilter("com.unisound.intent.action.GET_ID3_INFO")); }   // inscrit en route, comme le vrai : Android 13 bloque celui du manifeste
        if ("com.unisound.intent.action.GET_ID3_INFO".equals(i.getAction())) { asked = true; android.util.Log.i("FAUXTW", "titre demande"); tell(c); return; }
        if (i.hasExtra("id3")) { id3 = i.getStringExtra("id3"); by = i.getStringExtra("artiste"); if (asked) tell(c); return; }
        String t = i.getStringExtra("titre");
        if (t == null) { if (all != null) for (MediaSession s : all) s.release(); all = null; return; }
        if (all == null) {
            all = new MediaSession[4];
            for (int n = 0; n < 4; n++) {
                all[n] = new MediaSession(c.getApplicationContext(), "bt" + n);
                if (n == 0 || n == 3) all[n].setPlaybackState(new PlaybackState.Builder().setState(PlaybackState.STATE_PAUSED, 0, 1).build());
                all[n].setActive(true);
            }
        }
        all[0].setMetadata(new MediaMetadata.Builder().putString(MediaMetadata.METADATA_KEY_TITLE, t).putString(MediaMetadata.METADATA_KEY_ARTIST, i.getStringExtra("artiste")).putLong(MediaMetadata.METADATA_KEY_DURATION, 200000).build());
    }
}
