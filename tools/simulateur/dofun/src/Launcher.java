package com.dofun.overseasvariety; import android.app.*; import android.os.*; import android.view.*; import android.widget.*;
public class Launcher extends Activity { TextView t; int n; Handler h=new Handler();
 Runnable r=new Runnable(){public void run(){n++; t.setText("ANCIEN LAUNCHER "+n+"s\n"+t.getWidth()+"x"+t.getHeight()+" task "+getTaskId()); h.postDelayed(this,1000);}};
 public void onCreate(Bundle b){super.onCreate(b); t=new TextView(this); t.setTextSize(28); t.setTextColor(0xffffffff); t.setBackgroundColor(0xff1155aa); t.setGravity(17); setContentView(t); r.run();}}
