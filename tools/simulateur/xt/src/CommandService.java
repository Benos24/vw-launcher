package com.tw.service.xt; import android.app.*; import android.content.*; import android.os.*; import android.util.Log;
public class CommandService extends Service { static final java.util.Set<IBinder> all=new java.util.concurrent.CopyOnWriteArraySet<>(); int vol=12;
 interface W{void w(Parcel p);} 
 void back(int code,W w){ for(IBinder cb:all) back(cb,code,w); } void back(IBinder cb,int code,W w){ Parcel d=Parcel.obtain(),r=Parcel.obtain(); try{ d.writeInterfaceToken("com.tw.service.xt.aidl.ITWCommandCallbackAidl"); w.w(d); cb.transact(code,d,r,0); r.readException(); }catch(Exception e){Log.e("FAKE","cb",e);} }
 void src(final int s){ back(8,p->{Bundle b=new Bundle(); b.putString("action","Source_recieve"); b.putInt("SourceValue",s); p.writeInt(1); b.writeToParcel(p,1);}); }
 final Binder b=new Binder(){ protected boolean onTransact(int c,Parcel d,Parcel r,int f)throws RemoteException{ if(c>70)return super.onTransact(c,d,r,f); d.enforceInterface("com.tw.service.xt.aidl.ITWCommandAidl");
  if(c==1)all.add(d.readStrongBinder()); if(c==2)all.remove(d.readStrongBinder()); String x=""; if(c==67&&d.readInt()!=0)x=""+Bundle.CREATOR.createFromParcel(d).getString("action");
  Log.i("FAKE","xt "+c+" "+x); r.writeNoException(); final int k=c;
  new Handler(Looper.getMainLooper()).post(()->{ if(k==40)vol++; if(k==41)vol--; if(k==46)back(1,p->p.writeInt(vol)); if(k==67)src(0); }); return true; } };
 public void onCreate(){ super.onCreate(); registerReceiver(new BroadcastReceiver(){public void onReceive(Context c,Intent i){ if(i.hasExtra("reverse")){final int q=i.getIntExtra("reverse",0); back(6,p->p.writeInt(q));} if(i.hasExtra("src"))src(i.getIntExtra("src",0)); if(i.hasExtra("bt")){final boolean p2=i.getBooleanExtra("bt",false); back(8,p->{Bundle q=new Bundle(); q.putString("action","com.tw.bt.av.play"); q.putBoolean("playState",p2); p.writeInt(1); q.writeToParcel(p,1);});} }}, new IntentFilter("fake"),2); }
 public IBinder onBind(Intent i){return b;} }
