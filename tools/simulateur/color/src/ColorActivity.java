package com.tw.color;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;

/** Fausse Color : comme la vraie, elle ne rend leur couleur aux boutons que dans onResume (journal FAUXCOLOR). Rouge vif : si elle depasse, cela se voit. */
public class ColorActivity extends Activity {
    @Override protected void onCreate(Bundle b) { super.onCreate(b); View v = new View(this); v.setBackgroundColor(0xFFFF0000); setContentView(v); }
    @Override protected void onResume() { super.onResume(); android.util.Log.i("FAUXCOLOR", "couleur rendue"); }
    @Override protected void onStop() { super.onStop(); android.util.Log.i("FAUXCOLOR", "cachee"); }
}