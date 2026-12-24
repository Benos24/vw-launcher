package com.navimods.radio;

import android.content.Intent;
import android.media.MediaMetadata;
import android.media.session.*;
import android.view.KeyEvent;

/** Fausse NavRadio : une session en lecture ; « suivant » / « precedent » change la frequence (vue par la fausse TWUtil).
 *  --es emission 'MOMO MORNING SHOW / 0530 30 30 30' : donnee dans l'artiste, comme la vraie (photo de la voiture).
 *  am broadcast -a fausse.emission --es emission 'LE DRIVE' --ei pas 1 : change d'emission (ou de station avec pas), en direct.
 *  am start -n com.navimods.radio/.A --ez sourde true : n'ecoute que skipToNext, pas les touches. */
public class A extends android.app.Activity {
    static final int[] F = {8810, 9000, 9750, 10030};
    static MediaSession s; static int n; static boolean deaf; static String show;
    static final String[] N = {"RADIO MARS", "CHAINEIN", "MEDI1", "HITRADIO"};
    @Override protected void onCreate(android.os.Bundle b) {
        super.onCreate(b);
        deaf = getIntent().getBooleanExtra("sourde", false);
        if (s == null) {
            s = new MediaSession(getApplicationContext(), "radio");
            s.setCallback(new MediaSession.Callback() {
                @Override public boolean onMediaButtonEvent(Intent i) {
                    KeyEvent e = i.getParcelableExtra(Intent.EXTRA_KEY_EVENT);
                    android.util.Log.i("FAUXNAV", "touche " + e.getKeyCode() + " " + e.getAction() + (deaf ? " ignoree" : ""));
                    if (!deaf && e.getAction() == 0) step(e.getKeyCode() == KeyEvent.KEYCODE_MEDIA_NEXT ? 1 : 3);
                    return true;
                }
                @Override public void onSkipToNext() { android.util.Log.i("FAUXNAV", "skipToNext"); step(1); }
                @Override public void onSkipToPrevious() { android.util.Log.i("FAUXNAV", "skipToPrevious"); step(3); }
            });
            s.setPlaybackState(new PlaybackState.Builder().setState(PlaybackState.STATE_PLAYING, 0, 1).setActions(PlaybackState.ACTION_SKIP_TO_NEXT | PlaybackState.ACTION_SKIP_TO_PREVIOUS).build());
            s.setActive(true);
            getApplicationContext().registerReceiver(new android.content.BroadcastReceiver() {
                @Override public void onReceive(android.content.Context c, Intent i) { show = i.getStringExtra("emission"); step(i.getIntExtra("pas", 0)); }
            }, new android.content.IntentFilter("fausse.emission"));
        }
        show = getIntent().getStringExtra("emission");
        step(0);
        moveTaskToBack(true);
    }
    void step(int d) {
        n = (n + d) % 4;
        s.setMetadata(new MediaMetadata.Builder().putString(MediaMetadata.METADATA_KEY_TITLE, N[n]).putString(MediaMetadata.METADATA_KEY_ARTIST, show == null ? "FM" : show).build());
        getApplicationContext().sendBroadcast(new Intent("fausse.radio").putExtra("freq", F[n]));
        if (d != 0) android.widget.Toast.makeText(getApplicationContext(), N[n] + " - " + F[n] / 100f + " MHz", 0).show();   // la pastille vue dans la voiture
    }
}
