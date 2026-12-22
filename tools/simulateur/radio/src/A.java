package com.tw.radio; import android.app.*; import android.os.*; import android.view.*; import android.widget.*;
public class A extends Activity { TextView t; int n; Handler h=new Handler();
 Runnable r=new Runnable(){public void run(){n++; t.setText("FAUSSE RADIO "+n+"s\n"+t.getWidth()+"x"+t.getHeight()+" task "+getTaskId()); h.postDelayed(this,1000);}};
 public void onCreate(Bundle b){super.onCreate(b); t=new TextView(this); t.setTextSize(28); t.setTextColor(0xffffffff); t.setBackgroundColor(0xffaa5500); t.setGravity(17); setContentView(t); r.run();}}
