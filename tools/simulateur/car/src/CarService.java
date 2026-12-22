package com.tw.carinfoservice; import android.app.*; import android.content.*; import android.os.*; import android.util.Log;
public class CarService extends Service { static IBinder cb; float t=-1; boolean known;
 interface W{void w(Parcel p);}
 void back(int code,W w){ if(cb==null)return; Parcel d=Parcel.obtain(),r=Parcel.obtain(); try{ d.writeInterfaceToken("com.tw.carinfoservice.CarServiceCallBack"); w.w(d); cb.transact(code,d,r,0); r.readException(); }catch(Exception e){Log.e("FAKE","cb",e);} }
 final Binder b=new Binder(){ protected boolean onTransact(int c,Parcel d,Parcel r,int f)throws RemoteException{ if(c>70)return super.onTransact(c,d,r,f); d.enforceInterface("com.tw.carinfoservice.CarServiceAidl"); Log.i("FAKE","car "+c);
  if(c==1)cb=d.readStrongBinder(); r.writeNoException(); if(c==21)r.writeFloatArray(new float[]{known?1:0,t,0}); return true; } };
 public void onCreate(){ super.onCreate(); registerReceiver(new BroadcastReceiver(){public void onReceive(Context c,Intent i){ if(i.hasExtra("t")){t=i.getFloatExtra("t",0); known=true; back(18,p->{p.writeFloat(t);p.writeString("℃");});} if(i.hasExtra("rev")){boolean v=i.getBooleanExtra("rev",false); back(24,p->p.writeInt(v?1:0));} }}, new IntentFilter("fakecar"),2); }
 public IBinder onBind(Intent i){return b;} }
