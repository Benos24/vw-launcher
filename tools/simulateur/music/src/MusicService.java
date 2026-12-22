package com.tw.music; import android.app.*; import android.content.*; import android.os.*; import android.util.Log;
public class MusicService extends Service { public IBinder onBind(Intent i){return new Binder();}
 public int onStartCommand(Intent i,int f,int s){ Log.i("FAKE","music "+(i==null?null:i.getAction())); return 1; } }
