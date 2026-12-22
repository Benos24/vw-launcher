package com.dofun.carsetting.ui; import android.app.Activity; import android.os.Bundle; import android.widget.*;
/** Settings app of the unit: slow to load, a long page, and the line that opens the list of apps kept during sleep. */
public class MainActivity extends Activity {
 LinearLayout page(){ LinearLayout l=new LinearLayout(this); l.setOrientation(1); ScrollView v=new ScrollView(this); v.addView(l); setContentView(v); return l; }
 void row(LinearLayout l,String t,Runnable r){ LinearLayout x=new LinearLayout(this); x.setPadding(20,30,20,30); TextView v=new TextView(this); v.setText(t); v.setTextSize(22); x.addView(v); if(r!=null)x.setOnClickListener(y->r.run()); l.addView(x); }
 @Override public void onCreate(Bundle b){ super.onCreate(b); String f=getIntent().getStringExtra("carsetting.fragment"); page();
  getWindow().getDecorView().postDelayed(()->{ LinearLayout l=page(); row(l,"Page : "+f,null); if(!"originalFragment".equals(f))return;
   for(int i=1;i<20;i++) row(l,"Ligne "+i,()->toast("MAUVAISE LIGNE")); row(l,"Logiciel de veille",()->{ LinearLayout m=page(); row(m,"LISTE DES APPLIS",null); row(m,"Logiciel de veille",()->toast("DEUXIEME APPUI")); }); for(int i=20;i<30;i++) row(l,"Ligne "+i,()->toast("MAUVAISE LIGNE")); },1200); }
 void toast(String t){ android.util.Log.e("FAKE",t); Toast.makeText(this,t,1).show(); }
}
