package com.tw.bt;

import android.content.*;
import android.media.MediaMetadata;
import android.media.session.*;

/** Faux Bluetooth de l'ecran, comme dans le diagnostic du 23 decembre 2026 : des sessions vides, une sans titre, une en pause avec le titre du telephone.
 *  am broadcast -n com.tw.bt/.R --es titre "Casanegra" --es artiste "Essai" ; sans titre : tout est ferme. */
public class R extends BroadcastReceiver {
    static MediaSession[] all;
    @Override public void onReceive(Context c, Intent i) {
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
