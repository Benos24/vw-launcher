package ma.passat.mib;

import static android.opengl.GLES30.*;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.SurfaceTexture;
import android.opengl.EGL14;
import android.opengl.EGLConfig;
import android.opengl.EGLContext;
import android.opengl.EGLDisplay;
import android.opengl.EGLSurface;
import android.opengl.GLUtils;
import android.os.Handler;
import android.os.HandlerThread;
import android.view.Choreographer;
import android.view.TextureView;
import android.view.View;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.ShortBuffer;
import java.util.ArrayList;
import java.util.List;

/**
 * The cabin in 3D of the air conditioning window: real pictures along the journeys of Voyage, their lights tinted and the air drawn on them by the graphics chip,
 * with the formulas of the approved film (scene.js, scene42.js) and the way measured on the TS10 on 31 December 2026 (pictures decoded ahead, 60 a second).
 * One engine for the whole app, on a thread of its own; the window lends it a surface.
 */
final class Breeze implements Choreographer.FrameCallback {
    // ---------------------------------------------------------------- one engine

    private static Breeze one;
    private static boolean tried;
    private static final java.util.Set<Popup> SEEN = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());

    static synchronized boolean here() { return one != null && one.up; }
    /** Starts it, once. Whoever asked is drawn again when it is there. */
    static void want(Context c, Popup v) {
        if (v != null) SEEN.add(v);
        synchronized (Breeze.class) { if (tried) return; tried = true; }
        Context x = c.getApplicationContext();
        new Thread(() -> {
            Pack p = Pack.open(x, "clim");
            if (p != null) p.apart = true;
            if (p == null || p.cams == null) return;
            try { Breeze b = new Breeze(p); synchronized (Breeze.class) { one = b; } b.begin(); } catch (Throwable e) { android.util.Log.w("VW", "clim", e); }
        }, "clim0").start();
    }
    static synchronized void again() { if (one == null) tried = false; }
    private static final Runnable BESIDE = () -> { for (Popup v : SEEN) if (v != null) v.beside(); };
    private static void news() { for (Popup v : SEEN) if (v != null) v.arrived(); }

    /** Every message of the car about the air, seen or not. */
    static void said(float[] was, float[] now) { Breeze b = one; if (b != null) b.h.post(() -> { if (!b.v.awake) b.last = was; b.v.said(was, now); b.said = now; b.saidAt = System.nanoTime(); }); }
    /** stage: the place of the window that asks. There is one engine only: it follows the window on screen, and one that goes away does not stop another. */
    static void wake(View stage, float[] now) {
        Breeze b = one;
        SurfaceTexture s = b == null || stage == null ? null : ((TextureView) stage).getSurfaceTexture();
        if (s == null) return;
        int w = stage.getWidth(), hh = stage.getHeight();
        b.h.post(() -> { if (s != b.on) b.attach(s, w, hh, () -> { }); b.open(now); });
    }
    static void rest(View stage) {
        Breeze b = one;
        SurfaceTexture s = b == null || stage == null ? null : ((TextureView) stage).getSurfaceTexture();
        if (s != null) b.h.post(() -> { if (s == b.on) b.shut(); });
    }
    static String report() { Breeze b = one; return b == null ? "" : "\nClim 3D : " + b.frames + " images, " + b.late + " en retard, " + b.v.waits + " attentes, lecture " + b.reading() + " ms, dessin " + b.drawMs / Math.max(1, b.frames) + " ms" + ", 30 par s" + (b.helped ? "" : ", sans porteur") + (b.error == null ? "" : ", " + b.error); }

    private final Pack pack;
    private final HandlerThread thread = new HandlerThread("clim", android.os.Process.THREAD_PRIORITY_URGENT_DISPLAY);
    private final Handler h;
    private final Voyage v = new Voyage();
    private volatile boolean up;
    volatile String error;
    private float[] said, last;
    private long saidAt;
    volatile int frames, late;
    private volatile long drawMs;
    private float readMs; private int reads;                 // what one picture takes, over the last ones
    private int reading() { synchronized (lock) { return Math.round(readMs); } }
    private final int[] first = new int[Voyage.ALL.length()];

    private Breeze(Pack p) {
        pack = p;
        v.eye.half = true;
        for (int k = 0; k < Voyage.ALL.length(); k++) {
            int n = 0;
            while (pack.table.containsKey(name(k * 1000 + n) + "b")) n++;
            float[] u = new float[n];
            for (int i = 0; i < n; i++) u[i] = pack.cams.get(pack.table.get(name(k * 1000 + i) + "b")[6] * 16 + 13);
            v.places.put(Voyage.ALL.charAt(k), u);
        }
        thread.start();
        h = new Handler(thread.getLooper());
    }
    private static String name(int id) { int n = id % 1000; return Voyage.ALL.charAt(id / 1000) + (n < 10 ? "00" : n < 100 ? "0" : "") + n; }

    private void begin() throws java.io.IOException {
        Bitmap b = pack.decode("_base", null), l = pack.decode("_lights", null), f = pack.decode("_far", null);
        h.post(() -> {
            try {
                context();
                programs();
                middle[0] = texture(GL_LINEAR_MIPMAP_LINEAR, GL_LINEAR, GL_CLAMP_TO_EDGE); GLUtils.texImage2D(GL_TEXTURE_2D, 0, b, 0); glGenerateMipmap(GL_TEXTURE_2D);
                middle[1] = texture(GL_LINEAR, GL_LINEAR, GL_CLAMP_TO_EDGE); GLUtils.texImage2D(GL_TEXTURE_2D, 0, l, 0);
                middle[2] = texture(GL_NEAREST, GL_NEAREST, GL_CLAMP_TO_EDGE); GLUtils.texImage2D(GL_TEXTURE_2D, 0, f, 0);
                keen = l.getHeight() > 2000;
                b.recycle(); l.recycle(); f.recycle();
                check("préparation");
                up = true;
                EGLContext second = EGL14.eglCreateContext(display, config, context, new int[]{EGL14.EGL_CONTEXT_CLIENT_VERSION, 3, EGL14.EGL_NONE}, 0);
                EGLSurface none = EGL14.eglCreatePbufferSurface(display, config, new int[]{EGL14.EGL_WIDTH, 1, EGL14.EGL_HEIGHT, 1, EGL14.EGL_NONE}, 0);
                if (second != null && second != EGL14.EGL_NO_CONTEXT && none != null && none != EGL14.EGL_NO_SURFACE) { Thread t = new Thread(() -> carry(second, none), "climT"); t.setDaemon(true); t.start(); }
                Ui.UI.post(Breeze::news);
            } catch (Throwable e) { fail(e); }
        });
        for (int i = 0; i < READERS; i++) { Thread t = new Thread(this::work, "clim" + (i + 1)); t.setDaemon(true); t.start(); }
    }
    /** Something the graphics chip refuses: the page of before takes over. */
    private void fail(Throwable e) {
        android.util.Log.w("VW", "clim", e);
        error = String.valueOf(e);
        up = running = false;
        Ui.UI.post(Breeze::news);
    }

    // ---------------------------------------------------------------- the window

    /** The place where it draws. Told when a first picture is on it. */
    TextureView view(Context c, Runnable drawn) {
        TextureView t = new TextureView(c);
        t.setOpaque(true);
        t.setSurfaceTextureListener(new TextureView.SurfaceTextureListener() {
            @Override public void onSurfaceTextureAvailable(SurfaceTexture s, int w, int hh) { h.post(() -> attach(s, w, hh, drawn)); }
            @Override public void onSurfaceTextureSizeChanged(SurfaceTexture s, int w, int hh) { h.post(() -> { if (s == on) { W = w; H = hh; draw(); } }); }
            @Override public boolean onSurfaceTextureDestroyed(SurfaceTexture s) { h.post(() -> { detach(s); s.release(); }); return false; }
            @Override public void onSurfaceTextureUpdated(SurfaceTexture s) { }
        });
        return t;
    }
    static Breeze get() { return one; }

    private EGLDisplay display;
    private EGLContext context;
    private EGLConfig config;
    private EGLSurface small, surface;
    private SurfaceTexture on;
    private int W, H;

    private void context() {
        display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY);
        int[] n = new int[2];
        if (!EGL14.eglInitialize(display, n, 0, n, 1)) throw new RuntimeException("écran");
        EGLConfig[] c = new EGLConfig[1];
        int[] want = {EGL14.EGL_RENDERABLE_TYPE, 0x40, EGL14.EGL_SURFACE_TYPE, EGL14.EGL_WINDOW_BIT | EGL14.EGL_PBUFFER_BIT, EGL14.EGL_RED_SIZE, 8, EGL14.EGL_GREEN_SIZE, 8, EGL14.EGL_BLUE_SIZE, 8, EGL14.EGL_ALPHA_SIZE, 8, EGL14.EGL_NONE};
        if (!EGL14.eglChooseConfig(display, want, 0, c, 0, 1, n, 0) || n[0] == 0) throw new RuntimeException("format");
        config = c[0];
        context = EGL14.eglCreateContext(display, config, EGL14.EGL_NO_CONTEXT, new int[]{EGL14.EGL_CONTEXT_CLIENT_VERSION, 3, EGL14.EGL_NONE}, 0);
        small = EGL14.eglCreatePbufferSurface(display, config, new int[]{EGL14.EGL_WIDTH, 1, EGL14.EGL_HEIGHT, 1, EGL14.EGL_NONE}, 0);
        if (!EGL14.eglMakeCurrent(display, small, small, context)) throw new RuntimeException("contexte " + EGL14.eglGetError());
    }
    private void attach(SurfaceTexture s, int w, int hh, Runnable drawn) {
        if (!up) return;
        detach(on);
        try {
            surface = EGL14.eglCreateWindowSurface(display, config, s, new int[]{EGL14.EGL_NONE}, 0);
            if (surface == null || surface == EGL14.EGL_NO_SURFACE || !EGL14.eglMakeCurrent(display, surface, surface, context)) throw new RuntimeException("fenêtre " + EGL14.eglGetError());
            on = s; W = w; H = hh;
            draw();
            Ui.UI.post(drawn);
        } catch (Throwable e) { surface = null; on = null; EGL14.eglMakeCurrent(display, small, small, context); android.util.Log.w("VW", "clim", e); }
    }
    private void detach(SurfaceTexture s) {
        if (s == null || s != on) return;
        EGL14.eglMakeCurrent(display, small, small, context);
        EGL14.eglDestroySurface(display, surface);
        surface = null; on = null;
        stop();
    }

    // ---------------------------------------------------------------- time

    private boolean running;
    private long start;
    private int done;

    private void open(float[] now) {
        if (!up) return;
        boolean fresh = said != null && System.nanoTime() - saidAt < 1500000000L;   // it opens on this message, not on another
        if (!fresh) v.rest();
        if (!v.awake) v.wake(fresh ? last : null, now);
        v.tick(this::ready);
        draw();
        start = 0;
        if (!running) { running = true; Choreographer.getInstance().postFrameCallback(this); }
    }
    private void stop() { running = false; Choreographer.getInstance().removeFrameCallback(this); v.rest(); empty(); }
    private void shut() {
        stop();
        draw();                                              // the middle, calm: never an old picture when it opens again
    }

    @Override public void doFrame(long at) {
        if (!running || !up) return;
        Choreographer.getInstance().postFrameCallback(this);
        if (start == 0) { start = at; done = 0; }
        int due = (int) ((at - start) * 60e-9 + .5), n = due - done;
        if (n < 2) return;                                   // one picture every second refresh, never 1 then 2 then 1: at sixty this unit missed one in six (605 of 3732, 1 January 2027)
        if (n > 2 && done > 0) late++;
        n &= ~1;                                             // what is left over waits for the next one
        done += n;
        for (int i = 0; i < Math.min(n, 6); i++) v.tick(this::ready);
        ahead();
        long t = System.nanoTime();
        draw();
        drawMs += (System.nanoTime() - t) / 1000000;
        frames++;
        Ui.UI.post(BESIDE);                                  // the words over it, in the same picture of the screen
    }

    // ---------------------------------------------------------------- pictures, ready before they are due

    private static final int ROOM = 12, READERS = 4;
    private static final class Slot { Bitmap[] b = new Bitmap[3]; boolean[] in = new boolean[3]; int id = -1, used = -9; boolean busy; }
    private final Slot[] slots = new Slot[ROOM];
    private final int[] wanted = new int[10];
    private int wants, frame;
    private final Object lock = new Object();

    private void ahead() {
        synchronized (lock) { frame++; wants = v.next(wanted, 18); lock.notifyAll(); }
    }
    private Slot slot(int id) { for (Slot s : slots) if (s != null && s.id == id && !s.busy) return s; return null; }
    private boolean ready(int id) { synchronized (lock) { return helped ? carried(id) : slot(id) != null; } }
    private boolean reading(int id) { for (Slot s : slots) if (s != null && s.busy && s.id == id) return true; return false; }
    private boolean wanted(int id) { for (int i = 0; i < wants; i++) if (wanted[i] == id) return true; return false; }
    private Slot free() {
        Slot best = null;
        for (int i = 0; i < ROOM; i++) {
            if (slots[i] == null) return slots[i] = new Slot();
            Slot s = slots[i];
            if (!s.busy && s.used < frame - 1 && (!wanted(s.id) || helped && carried(s.id)) && (best == null || s.used < best.used)) best = s;
        }
        return best;
    }
    private void empty() { synchronized (lock) { wants = 0; for (int i = 0; i < ROOM; i++) if (slots[i] != null && !slots[i].busy) { for (Bitmap b : slots[i].b) if (b != null) b.recycle(); slots[i] = null; } } }   // the memory goes back at once

    private void work() {
        android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_DISPLAY);
        while (true) {
            Slot s = null;
            int id = -1;
            synchronized (lock) {
                while (true) {
                    id = -1;
                    for (int i = 0; i < wants; i++) if (slot(wanted[i]) == null && !reading(wanted[i]) && !(helped && carried(wanted[i]))) { id = wanted[i]; break; }
                    if (id >= 0 && (s = free()) != null) break;
                    try { lock.wait(); } catch (InterruptedException e) { return; }
                }
                s.id = id; s.busy = true;
            }
            boolean ok = true;
            long t = System.nanoTime();
            try {
                String n = name(id);
                for (int i = 0; i < 3; i++) {
                    String f = n + "bld".charAt(i);
                    s.in[i] = pack.table.containsKey(f);
                    if (!s.in[i]) continue;
                    int[] z = pack.table.get(f);
                    if (s.b[i] == null || s.b[i].getAllocationByteCount() < z[2] * z[3] * 4) s.b[i] = Bitmap.createBitmap(z[2], z[3], Bitmap.Config.ARGB_8888);
                    s.b[i] = pack.decode(f, s.b[i]);
                }
            } catch (Exception | OutOfMemoryError e) { ok = false; android.util.Log.w("VW", "clim " + id, e); android.os.SystemClock.sleep(300); }   // asked again, but not in a mad rush
            synchronized (lock) { float ms = (System.nanoTime() - t) / 1e6f; readMs += (ms - readMs) / Math.min(++reads, 24); s.busy = false; s.used = frame; if (!ok) s.id = -1; lock.notifyAll(); }
        }
    }

    // ---------------------------------------------------------------- drawing

    private static final String HEAD = "#version 300 es\nprecision highp float;precision highp int;",
        QUAD = "out vec2 n;void main(){vec2 p=vec2(gl_VertexID&1,gl_VertexID>>1)*2.-1.;n=p;gl_Position=vec4(p,0,1);}",
        NOISE = "uniform sampler2D N;float no(vec2 p){vec2 i=floor(p),f=p-i;f=f*f*(3.-2.*f);return texture(N,(i+f+.5)/vec2(512.,256.)).r;}",
        GRAIN = "(fract(sin(dot(gl_FragCoord.xy,vec2(12.9898,78.233)))*43758.5453)-.5)",
        PANO = "uniform mat3 R;uniform float f,ar;vec2 pano(vec3 w){vec3 d=transpose(R)*w;return vec2(.5+.5*f*d.x/-d.z,.5-.5*f*ar*d.y/-d.z);}",
        FAR = "uniform sampler2D D;",
        // hidden by what is nearer; pan: the distance is that of the large picture the eye turns in
        HID = FAR + PANO + "uniform vec4 vp,ch;uniform float pan,quick;float near(ivec2 i,float dd){return smoothstep(-.004,.035,.12*exp(3.2188758*dot(texelFetch(D,clamp(i,ivec2(0),textureSize(D,0)-1),0),ch))-dd);}"
            // the nine closest distances are compared first and mixed after: no steps along the edges
            + "float vis(vec3 w){float dd=length(w);vec2 p;if(pan>.5)p=pano(w);else{p=(gl_FragCoord.xy-vp.xy)/vp.zw;p.y=1.-p.y;}p*=vec2(textureSize(D,0));vec2 b=floor(p),f=p-b-.5;ivec2 i=ivec2(b);if(quick>.5)return near(i,dd);"
            + "vec3 x=vec3(.5*(.5-f.x)*(.5-f.x),.75-f.x*f.x,.5*(.5+f.x)*(.5+f.x)),y=vec3(.5*(.5-f.y)*(.5-f.y),.75-f.y*f.y,.5*(.5+f.y)*(.5+f.y));if(ch.w>.5)x=y=vec3(.27,.46,.27);float r=0.;"   // distances as fine as the screen: the points fall on each other, the mixture has to be wider
            + "for(int j=0;j<3;j++)r+=y[j]*dot(x,vec3(near(i+ivec2(-1,j-1),dd),near(i+ivec2(0,j-1),dd),near(i+ivec2(1,j-1),dd)));return r;}",
        SCENE = "in vec2 n;out vec4 o;uniform sampler2D A,B,La,Lb;uniform vec3 C[6];uniform float fr,cote,bo,toi,rows,dr,glass,feet,heat,th,onde;uniform vec3 CH;"
            + "vec3 on(sampler2D L,vec2 u,float c,float r){return texture(L,vec2((clamp(u.x,.0016,.9984)+c)*.5,(clamp(u.y,.0037,.9963)+r)/(rows+2.*dr))).rgb;}"
            // the lights are half as fine as the scenery: this says, for each point of the screen, by how much to correct them
            + "float de(sampler2D L,vec2 u,float r){if(dr<r+.5)return 1.;float q=texture(L,vec2(u.x,(rows+2.*(clamp(u.y,.001,.999)+r))/(rows+2.*dr))).r;return 4.*q*q;}"
            + "vec3 li(sampler2D L,vec2 u){vec3 c=on(L,u,0.,0.)*C[0]+on(L,u,1.,0.)*C[1];if(glass>.5)c+=on(L,u,0.,1.)*C[2]+on(L,u,1.,1.)*C[3];if(feet>.5)c+=on(L,u,0.,feet).r*C[4]+on(L,u,1.,feet).r*C[5];return c*de(L,u,0.);}"
            // the warmth of the seat: as fine as the scenery, only how strong it is; its colour follows from that (measured on the pictures: within 1.5 of 255)
            + "vec3 wa(sampler2D L,vec2 u){if(dr<1.5)return on(L,u,0.,1.);float r=texture(L,vec2(u.x,(rows+2.*(clamp(u.y,.001,.999)+1.))/(rows+2.*dr))).r;return vec3(r,clamp(((((.4649*r-3.5474)*r+5.9029)*r-3.4295)*r+.873)*r*r-.08*r+.0026,0.,1.),0.);}"
            + "void main(){vec2 u=vec2(.5+.5*n.x,.5-.5*n.y);vec3 c=texture(A,u).rgb*(1.-fr),l=li(La,u)*(1.-fr),h=vec3(0);if(heat>.5)h=wa(La,u)*(1.-fr);if(fr>0.){c+=texture(B,u).rgb*fr;l+=li(Lb,u)*fr;if(heat>.5)h+=wa(Lb,u)*fr;}"
            + "c=c*1.12+l;c*=1.-toi*(1.-smoothstep(0.,.42,u.y));"
            + "if(heat>.5){float q=clamp(h.r/.62,0.,1.),rv=smoothstep(th-.10,th+.30,q),z=(q-(1.-onde*1.1))/.16;c+=h*CH*rv*(1.+.55*onde*exp(-z*z));}"
            + "c+=" + GRAIN + "/255.;c=mix(c,1.-exp(-c)*.98,smoothstep(.55,1.3,max(c.r,max(c.g,c.b))));"
            + "float v=1.-smoothstep(.45,1.55,length(n*vec2(.95,.75)));c*=1.-cote*.30*smoothstep(.55,1.,-n.x);c*=1.-mix(.5,.86,bo)*smoothstep(mix(.78,.76,bo),mix(.97,.92,bo),abs(n.x));o=vec4(c*mix(.35,1.,v),1.);}",
        MIDDLE = "in vec2 n;out vec4 o;uniform sampler2D A,L;uniform vec3 C[8];uniform mat3 V;uniform float tn,cote,dr;" + PANO
            + "vec3 on(vec2 u,float c,float r){return texture(L,vec2((clamp(u.x,.001,.999)+c)*.5,(clamp(u.y,.0025,.9975)+r)*.25*(1.-.5*dr))).rgb;}"
            + "float de(vec2 u,float r){if(dr<.5)return 1.;float q=texture(L,vec2(u.x,.5+.25*(clamp(u.y,.001,.999)+r))).r;return 4.*q*q;}"
            + "void main(){vec3 w=V*vec3(n.x*tn,n.y*tn*.425,-1.);vec2 u=pano(w);vec4 b=texture(A,u);float y=clamp((1.-n.y)*.5,0.,1.),x=n.x,g=smoothstep(0.,mix(.22,.34,abs(cote)),y);"
            + "vec3 ciel=mix(vec3(.006,.006,.007),vec3(.235,.240,.250),g*g*.5+g*.5)*mix(1.,.42,smoothstep(.15,1.05,abs(x)));ciel+=" + GRAIN + "/255.;vec3 c=b.rgb*1.12+ciel*(1.-b.a);"
            + "float d0=de(u,0.),d1=de(u,1.);for(int i=0;i<8;i++)c+=on(u,float(i&1),float(i>>1))*C[i]*((i>>1)==2?d1:d0);c=mix(c,1.-exp(-c)*.98,smoothstep(.55,1.3,max(c.r,max(c.g,c.b))));"
            + "float v=1.-smoothstep(.45,1.55,length(n*vec2(.95,.75)));c*=1.-abs(cote)*.94*smoothstep(.60,.90,x*sign(cote));c*=1.-.5*smoothstep(.78,.97,abs(n.x));o=vec4(c*mix(.35,1.,v),1.);}",
        AIRV = "layout(location=0)in vec2 a;uniform vec3 A[4],Pc;uniform vec4 S0,S1;uniform float k,t,tn,plat;uniform mat3 V;out vec2 q;out vec3 w;"
            + "void main(){q=a;float u=a.x*2.-1.,v=a.y,m=1.-v;vec3 c=m*m*m*A[0]+3.*m*m*v*A[1]+3.*m*v*v*A[2]+v*v*v*A[3];vec4 s=mix(S0,S1,pow(v,.75));vec3 p=c+vec3(s.x*u,s.y*k,s.z*k+s.w*u*u);"
            + "if(plat>.5){vec3 r=vec3(c.x,c.y+.17,0.);r/=max(length(r),.01);p=c+r*k*.045+vec3(0,0,u*.075);}else{p.x+=sin(t*.9+v*5.+k*3.)*.010*v;p.z+=sin(t*.7+v*4.+u*2.+k*5.)*.008*v;}w=p-Pc;vec3 d=transpose(V)*w;gl_Position=vec4(d.x/tn,d.y/(tn*.425),0.,-d.z);}",
        // tr: a sheet of air seen edge-on fades out, otherwise it ends in a hard line with steps
        AIRF = "in vec2 q;in vec3 w;out vec4 o;uniform vec3 col[4];uniform float K,t,k,seed,fin,nf,pousse,fond,seg;" + NOISE + HID
            + "void main(){float tr=smoothstep(.0,.14,abs(dot(normalize(cross(dFdx(w),dFdy(w))),normalize(w)))),s=seed+k*7.3,u=q.x,v=q.y,y=v+max(seg,0.);float a=no(vec2(u*nf+s,y*1.5-t+s)),b=no(vec2(u*nf*2.3+s*2.,y*2.4-t*1.55)),d=no(vec2(u*nf*5.+s*3.,y*3.2-t*2.1));"
            + "float st=pow(clamp(a*.55+b*.35+d*.22,0.,1.),2.4)*2.6,bord=smoothstep(0.,.22,u)*(1.-smoothstep(.78,1.,u)),lo;"
            + "if(seg>-.5){float g=fract(y*.25-t*.16),z=y*.25,e=(g-.5)/.17;lo=(.38+1.1*exp(-e*e))*smoothstep(0.,.06,z)*(1.-smoothstep(.94,1.,z))*(1.-smoothstep(pousse-.12,pousse,z));}"
            + "else lo=smoothstep(0.,mix(.035,.30,fond),v)*pow(max(1.-v,0.),fin)*(1.-smoothstep(pousse-.35,pousse,v));"
            + "vec3 c=v<.333?mix(col[0],col[1],v*3.):v<.666?mix(col[1],col[2],v*3.-1.):mix(col[2],col[3],v*3.-2.);"
            + "float al=st*bord*lo*K*tr*smoothstep(.06,.30,length(w));if(al<.002)discard;al*=vis(w);o=vec4(mix(c,vec3(1),.03+.30*clamp(st-.9,0.,1.)*(1.-v)*(1.-v))*al,1.);}",
        PANEV = "layout(location=0)in vec3 p;layout(location=1)in vec2 g;uniform mat3 V;uniform vec3 Pc;uniform float tn;out vec3 w;out vec2 q;void main(){w=p-Pc;q=g;vec3 d=transpose(V)*w;gl_Position=vec4(d.x/tn,d.y/(tn*.425),0.,-d.z);}",
        FOG = "in vec3 w;in vec2 q;out vec4 o;uniform float bu,net,t;uniform vec3 cg,cd;" + NOISE + HID
            + "void main(){float x=q.x*2.-1.,h=q.y;float grand=no(q*vec2(4.,2.)+3.)*.6+no(q*vec2(9.,5.)+7.)*.4;float vag=.15*cos(x*7.2)+.10*(no(vec2(x*3.5+4.,t*.25))-.5)+.05*(no(vec2(x*14.,h*5.))-.5),fr=net*1.62-.34,b=smoothstep(fr-.04,fr+.22,h+vag),z=(h+vag-fr-.10)/.085;"
            + "float bord=exp(-z*z)*smoothstep(0.,.08,net)*(1.-smoothstep(.75,1.,net)),vi=vis(w);vec3 ca=mix(cg,cd,smoothstep(-.12,.12,-x));"
            + "vec3 c=mix(vec3(.47,.51,.55),vec3(.66,.70,.74),grand)*mix(1.02,.66,h)*mix(1.,.72,x*x);c+=" + GRAIN + "/200.;c=mix(c,ca*.8,.30*bord);float a=bu*b*(.66+.18*grand)*vi;o=vec4(c*a+ca*bord*.05*bu*vi,a);}",
        // stars of frost: drawn once, kept in a picture
        FROST = "in vec2 n;out vec4 o;float h2(vec2 p){p=fract(p*vec2(123.34,456.21));p+=dot(p,p+45.32);return fract(p.x*p.y);}"
            + "float no(vec2 p){vec2 i=floor(p),f=fract(p);f=f*f*(3.-2.*f);return mix(mix(h2(i),h2(i+vec2(1,0)),f.x),mix(h2(i+vec2(0,1)),h2(i+vec2(1,1)),f.x),f.y);}vec2 h22(vec2 p){return vec2(h2(p+.13),h2(p*1.31+7.7));}"
            + "float et(vec2 p){vec2 i=floor(p),f=fract(p);float r=0.;for(int a=-1;a<=1;a++)for(int b=-1;b<=1;b++){vec2 g=vec2(a,b),c=g+.15+.7*h22(i+g)-f;float d=length(c),an=atan(c.y,c.x)+h2(i+g+3.)*6.28,k=abs(fract(an*6./6.2832)-.5)*2.;"
            + "float ai=smoothstep(.80,1.,k)*(1.-smoothstep(.05,.95,d)),br=smoothstep(.55,1.,abs(fract(d*9.-(1.-k)*2.2)-.5)*2.)*smoothstep(.45,.95,k)*(1.-smoothstep(.15,.9,d))*.7;r=max(r,max(ai,br)*(.55+.45*h2(i+g+5.)));}return r;}"
            + "void main(){vec2 q=n*.5+.5,p=q*vec2(17.,9.5);p+=.22*vec2(no(p*1.7),no(p*1.7+9.));o=vec4(clamp(et(p)*.75+et(p*2.3+4.)*.40,0.,1.),no(q*vec2(230.,120.))*.5+no(q*vec2(95.,50.))*.5,no(q*vec2(5.,3.)+2.),no(q*vec2(24.,9.)));}",
        ICE = "in vec3 w;in vec2 q;out vec4 o;uniform sampler2D G;uniform float gel,net,fil,rear,t;uniform vec3 cg,cd;" + NOISE + HID
            + "void main(){float h=q.y,x=q.x*2.-1.;vec4 g=texture(G,q);float br=g.r,gr=g.g,voile=g.b,li=h*13.-.5,id=floor(li+.5),dl=abs(li-id),bon=step(0.,id)*step(id,12.),on=smoothstep(id/13.*.75,id/13.*.75+.25,fil)*bon,vi=vis(w);"
            + "float fr=net*1.75-.40,z=(h-fr-.10)/.10,m=rear>.5?smoothstep(0.,.30,dl*.62+.12*g.a+.42-smoothstep(id/13.*.35,id/13.*.35+.65,net)*1.08):smoothstep(fr-.03,fr+.26,h+.20*(no(vec2(x*3.+2.,h*2.))-.5)+.13*(br-.4));"
            + "float bord=rear>.5?0.:exp(-z*z)*smoothstep(0.,.1,net)*(1.-smoothstep(.8,1.,net));vec3 ca=mix(cg,cd,smoothstep(-.12,.12,-x));"
            + "float a=gel*m*clamp(.50+.16*voile+.16*gr+.42*br,0.,1.);vec3 c=mix(vec3(.38,.44,.50)*(.82+.36*gr),vec3(.86,.93,.98),br*.85)*mix(.98,.66,h);c=mix(c,ca*.9,.28*bord);if(rear>.5){a*=smoothstep(0.,.04,h)*.86;c*=.72;}a*=vi;"
            + "vec3 l=vec3(0);if(rear>.5){float px=fwidth(li),cor=1.-smoothstep(.030,.030+px,dl),hal=exp(-dl*dl*26.),fx=1.-smoothstep(.96,1.,abs(x)),pl=.93+.07*sin(t*1.7+id*.6);"
            + "l=(vec3(1.,.62,.30)*cor*.95+vec3(1.,.36,.12)*hal*.20*(.6+.4*pl))*on*fx*vi;l+=vec3(.30,.31,.33)*cor*(1.-on)*bon*fx*vi*.35*(1.-m*gel);}o=vec4(c*a+l,a);}",
        STARV = "uniform mat3 V;uniform vec3 Pc,A[4];uniform float tn,t,size;out float al;out vec3 w;float h1(float n){return fract(sin(n*91.345)*47453.55);}"
            + "void main(){float n=float(gl_VertexID),v=fract(h1(n)+t*(.10+.09*h1(n+7.))),m=1.-v;vec3 c=m*m*m*A[0]+3.*m*m*v*A[1]+3.*m*v*v*A[2]+v*v*v*A[3];float e=pow(v,.75);c+=vec3((h1(n+1.)*2.-1.)*mix(.04,.17,e),(h1(n+4.)*2.-1.)*.06*e,(h1(n+2.)*2.-1.)*mix(.012,.10,e));"
            + "c+=.012*vec3(sin(t*1.3+n),0.,cos(t*1.1+n*2.));w=c-Pc;vec3 d=transpose(V)*w;gl_Position=vec4(d.x/tn,d.y/(tn*.425),0.,-d.z);float sc=pow(.5+.5*sin(t*(2.+3.*h1(n+5.))+n*3.),6.);"
            + "al=(.24+.76*sc)*smoothstep(0.,.10,v)*(1.-smoothstep(.55,1.,v))*smoothstep(.08,.22,-d.z);gl_PointSize=clamp((7.+9.*h1(n+3.))*(.7+.6*sc)*1.25/max(.12,-d.z),6.,84.)*size;}",
        STARF = "in float al;in vec3 w;out vec4 o;uniform float K;" + HID + "void main(){vec2 p=gl_PointCoord*2.-1.;float r=length(p),g=exp(-r*r*7.),et=exp(-abs(p.x)*22.)*exp(-abs(p.y)*3.2)+exp(-abs(p.y)*22.)*exp(-abs(p.x)*3.2);o=vec4(vec3(.72,.90,1.)*(g*.75+et*1.15)*(1.-smoothstep(.7,1.,r))*al*K*vis(w),1.);}",
        OVER = "in vec2 n;out vec4 o;uniform sampler2D A;uniform float al;void main(){o=vec4(texture(A,n*.5+.5).rgb,al);}",
        VEIL = "in vec2 n;out vec4 o;uniform float lum;void main(){float x=(1.-abs(n.x))*640.,g=.62*max(0.,1.-x/150.);o=vec4(0,0,0,1.-lum*(1.-g));}";

    /** Air outlets of the driver's side, the other is its mirror: four points, start and end spread, fineness, fading, strength. */
    private static final float[][] FEET = {{.36f, -.70f, .60f, .37f, -.62f, .50f, .37f, -.52f, .36f, .37f, -.38f, .20f}, {.13f, .03f, 0, 0}, {.21f, .09f, .02f, 0}, {8, .9f, .34f}},
        MID = {{.061f, -.685f, .903f, .10f, -.55f, .915f, .17f, -.38f, .90f, .25f, -.18f, .86f}, {.044f, 0, .013f, 0}, {.13f, 0, .07f, 0}, {6, 1.1f, .52f}},
        SIDE = {{.655f, -.685f, .903f, .63f, -.55f, .915f, .57f, -.38f, .90f, .50f, -.18f, .86f}, {.036f, 0, .013f, 0}, {.13f, 0, .07f, 0}, {6, 1.1f, .52f}},
        GLASS = {{.33f, -.99f, .975f, .33f, -.95f, 1.05f, .32f, -.84f, 1.17f, .30f, -.66f, 1.31f}, {.27f, .006f, 0, 0}, {.30f, .03f, 0, 0}, {10, .95f, .32f}},
        WARM = {{.378f, -.12f, .505f, .375f, -.13f, .58f, .385f, -.14f, .68f, .375f, -.16f, .80f}, {.17f, .20f, 0, 0}, {.15f, .17f, .02f, 0}, {7, 1.25f, .095f}},
        ROUND = {{0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0}, {0, .055f, .045f, 0}, {0, .055f, .045f, 0}, {4, 0, .21f}};

    private int scene, centre, air, fog, ice, star, over, veil, noise, frost, black, target, buffer, mist, mistIn, ribbon, panes, count, paneCount;
    private final int[] middle = new int[3];
    private final int[][] tex = new int[8][3], wide = new int[8][3];
    private final int[] held = {-1, -1, -1, -1, -1, -1, -1, -1}, heldAt = new int[8];
    private final boolean[][] has = new boolean[8][3];

    private static int program(String vs, String fs) {
        int p = glCreateProgram(); int[] ok = new int[1];
        for (int i = 0; i < 2; i++) {
            int s = glCreateShader(i == 0 ? GL_VERTEX_SHADER : GL_FRAGMENT_SHADER);
            glShaderSource(s, HEAD + (i == 0 ? vs : fs)); glCompileShader(s); glGetShaderiv(s, GL_COMPILE_STATUS, ok, 0);
            if (ok[0] == 0) throw new RuntimeException("dessin : " + glGetShaderInfoLog(s));
            glAttachShader(p, s); glDeleteShader(s);
        }
        glLinkProgram(p); glGetProgramiv(p, GL_LINK_STATUS, ok, 0);
        if (ok[0] == 0) throw new RuntimeException("dessin : " + glGetProgramInfoLog(p));
        return p;
    }
    private static int texture(int min, int mag, int wrap) {
        int[] t = new int[1]; glGenTextures(1, t, 0); glBindTexture(GL_TEXTURE_2D, t[0]);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, min); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, mag);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, wrap); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, wrap);
        return t[0];
    }
    private static float fract(float x) { return x - (float) Math.floor(x); }
    private static void check(String where) { int e = glGetError(); if (e != 0) throw new RuntimeException("carte graphique " + e + ", " + where); }
    private static FloatBuffer floats(int n) { return ByteBuffer.allocateDirect(n * 4).order(ByteOrder.nativeOrder()).asFloatBuffer(); }

    private void programs() throws java.io.IOException {
        scene = program(QUAD, SCENE); centre = program(QUAD, MIDDLE); air = program(AIRV, AIRF); fog = program(PANEV, FOG); ice = program(PANEV, ICE); star = program(STARV, STARF); over = program(QUAD, OVER); veil = program(QUAD, VEIL);
        for (int i = 0; i < tex.length; i++) for (int j = 0; j < 3; j++) tex[i][j] = texture(j == 2 ? GL_NEAREST : GL_LINEAR, j == 2 ? GL_NEAREST : GL_LINEAR, GL_CLAMP_TO_EDGE);
        black = texture(GL_NEAREST, GL_NEAREST, GL_CLAMP_TO_EDGE); glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, 1, 1, 0, GL_RGBA, GL_UNSIGNED_BYTE, ByteBuffer.wrap(new byte[]{0, 0, 0, -1}));
        noise = texture(GL_LINEAR, GL_LINEAR, GL_REPEAT);    // random values read in a table instead of being computed for each point
        ByteBuffer b = ByteBuffer.allocateDirect(512 * 256);
        for (int y = 0; y < 256; y++) for (int x = 0; x < 512; x++) {
            float p = fract((x < 440 ? x : x - 512) * 123.34f), q = fract((y < 170 ? y : y - 256) * 456.21f), d = p * (p + 45.32f) + q * (q + 45.32f);
            b.put((byte) Math.round(255 * fract((p + d) * (q + d))));
        }
        b.position(0); glPixelStorei(GL_UNPACK_ALIGNMENT, 1); glTexImage2D(GL_TEXTURE_2D, 0, GL_R8, 512, 256, 0, GL_RED, GL_UNSIGNED_BYTE, b); glPixelStorei(GL_UNPACK_ALIGNMENT, 4);
        int[] o = new int[3];
        glGenFramebuffers(1, o, 0); buffer = o[0];
        glBindFramebuffer(GL_FRAMEBUFFER, buffer);
        frost = texture(GL_LINEAR_MIPMAP_LINEAR, GL_LINEAR, GL_CLAMP_TO_EDGE); glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, 1536, 768, 0, GL_RGBA, GL_UNSIGNED_BYTE, null);
        glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, frost, 0);
        int f = program(QUAD, FROST);
        glBindTexture(GL_TEXTURE_2D, 0); glViewport(0, 0, 1536, 768); glDisable(GL_BLEND); glUseProgram(f); glDrawArrays(GL_TRIANGLE_STRIP, 0, 4); glDeleteProgram(f);
        glBindTexture(GL_TEXTURE_2D, frost); glGenerateMipmap(GL_TEXTURE_2D);
        target = texture(GL_LINEAR, GL_LINEAR, GL_CLAMP_TO_EDGE); glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, 1280, 544, 0, GL_RGBA, GL_UNSIGNED_BYTE, null);
        glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, target, 0);
        glGenFramebuffers(1, o, 0); mistIn = o[0];
        glBindFramebuffer(GL_FRAMEBUFFER, mistIn);
        mist = texture(GL_LINEAR, GL_LINEAR, GL_CLAMP_TO_EDGE); glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, 640, 272, 0, GL_RGBA, GL_UNSIGNED_BYTE, null);
        glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, mist, 0);
        glBindFramebuffer(GL_FRAMEBUFFER, 0);

        int nu = 16, nv = 28; count = nu * nv * 6;
        FloatBuffer vb = floats((nu + 1) * (nv + 1) * 2);
        for (int j = 0; j <= nv; j++) for (int i = 0; i <= nu; i++) vb.put(i / (float) nu).put(j / (float) nv);
        glGenVertexArrays(3, o, 0); ribbon = o[0]; panes = o[1];
        int back = o[2];
        glBindVertexArray(ribbon); fill(vb, grid(nu, nv)); glEnableVertexAttribArray(0); glVertexAttribPointer(0, 2, GL_FLOAT, false, 0, 0);
        int gu = 56, gv = 28; paneCount = gu * gv * 6;
        for (int w = 0; w < 2; w++) {
            FloatBuffer p = pack.raw(w == 0 ? "_glass" : "_back").asFloatBuffer(), q = floats((gu + 1) * (gv + 1) * 5);
            for (int j = 0; j <= gv; j++) for (int i = 0; i <= gu; i++) q.put(p.get()).put(p.get()).put(p.get()).put(i / (float) gu).put(j / (float) gv);
            glBindVertexArray(w == 0 ? panes : back); fill(q, grid(gu, gv));
            glEnableVertexAttribArray(0); glVertexAttribPointer(0, 3, GL_FLOAT, false, 20, 0); glEnableVertexAttribArray(1); glVertexAttribPointer(1, 2, GL_FLOAT, false, 20, 12);
        }
        rear = back;
        glBindVertexArray(0);
    }
    private int rear;
    private static ShortBuffer grid(int nu, int nv) {
        ShortBuffer s = ByteBuffer.allocateDirect(nu * nv * 12).order(ByteOrder.nativeOrder()).asShortBuffer();
        for (int j = 0; j < nv; j++) for (int i = 0; i < nu; i++) { int a = j * (nu + 1) + i; for (int k : new int[]{a, a + 1, a + nu + 1, a + 1, a + nu + 2, a + nu + 1}) s.put((short) k); }
        s.position(0);
        return s;
    }
    private static void fill(FloatBuffer v, ShortBuffer s) {
        int[] o = new int[2]; glGenBuffers(2, o, 0); v.position(0);
        glBindBuffer(GL_ARRAY_BUFFER, o[0]); glBufferData(GL_ARRAY_BUFFER, v.capacity() * 4, v, GL_STATIC_DRAW);
        glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, o[1]); glBufferData(GL_ELEMENT_ARRAY_BUFFER, s.capacity() * 2, s, GL_STATIC_DRAW);
    }

    private final android.util.SparseArray<java.util.HashMap<String, Integer>> places = new android.util.SparseArray<>();
    private java.util.HashMap<String, Integer> where;
    private int prog;
    private void use(int p) { prog = p; glUseProgram(p); where = places.get(p); if (where == null) places.put(p, where = new java.util.HashMap<>()); }
    private int at(String n) { Integer i = where.get(n); if (i == null) where.put(n, i = glGetUniformLocation(prog, n)); return i; }
    private void f(String n, double x) { glUniform1f(at(n), (float) x); }
    private void bind(String n, int unit, int t) { glActiveTexture(GL_TEXTURE0 + unit); glBindTexture(GL_TEXTURE_2D, t); glUniform1i(at(n), unit); }

    // colours, those of the approved scene
    private static final float[] HEAT = {17.5f, 20, 22, 23, 25.5f, 30};
    private static final int[] TINT = {0x45b0ff, 0x58bbff, 0x8ed6fa, 0xffbe74, 0xff9f47, 0xff8a36};
    /** Colour of the air at this temperature, times m, into o at i. */
    private static void tint(double t, double m, float[] o, int i) {
        int a = 0; while (a < 4 && t > HEAT[a + 1]) a++;
        double k = Voyage.cl((t - HEAT[a]) / (HEAT[a + 1] - HEAT[a]));
        for (int c = 0; c < 3; c++) { int s = 16 - 8 * c; double x = (TINT[a] >> s & 255) * (1 - k) + (TINT[a + 1] >> s & 255) * k; o[i + c] = (float) (Math.pow(x / 255, 1.25) * m); }
    }
    private static void plain(double r, double g, double b, float[] o, int i) { o[i] = (float) Math.pow(r / 255, 1.25); o[i + 1] = (float) Math.pow(g / 255, 1.25); o[i + 2] = (float) Math.pow(b / 255, 1.25); }
    private double glow(double n) { double[] z = {0, .32, .62, 1}; int i = (int) Math.max(0, Math.min(2, Math.floor(n))); return (z[i] + (z[i + 1] - z[i]) * (n - i)) * (.95 + .05 * Math.sin(v.t * 1.6)); }
    private static double mix(double a, double b, double k) { return a + (b - a) * k; }

    private final float[] P = new float[3], V = new float[9];
    private float tn;
    private int x, y, w, hh;

    private void draw() {
        if (surface == null || !up) return;
        try {
            boolean fine = v.a >= 0 && load(v.a) & load(v.b);
            double seen = fine ? v.seen() : 0, u = v.u();
            quick = seen > 0 && Math.abs(u - was) > .006;
            was = u;
            light = quick || seen > 0 && "VWA".indexOf(v.eye.k) >= 0;
            glDisable(GL_DEPTH_TEST);
            glDisable(GL_CULL_FACE);
            if (light) running();
            glColorMask(true, true, true, true); glBindFramebuffer(GL_FRAMEBUFFER, 0); glClearColor(0, 0, 0, 1); glClear(GL_COLOR_BUFFER_BIT); glColorMask(true, true, true, false);   // nothing of the page under it shows through
            if (seen < 1) { frame(0, 0, 0, W, H); middle(); }
            if (seen > 0 && seen < 1) {
                frame(buffer, 0, 0, 1280, 544); journey();
                frame(0, 0, 0, W, H);
                glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA); use(over); bind("A", 0, target); f("al", seen); flat();
            } else if (seen >= 1) { frame(0, 0, 0, W, H); journey(); }
            glEnable(GL_BLEND); glBlendFunc(GL_ZERO, GL_ONE_MINUS_SRC_ALPHA); use(veil); f("lum", v.lum.x); flat();
            if ((frames & 63) == 1) check("dessin");
            if (!EGL14.eglSwapBuffers(display, surface)) { int e = EGL14.eglGetError(); if (e == EGL14.EGL_CONTEXT_LOST) throw new RuntimeException("contexte perdu"); }
        } catch (Throwable e) { fail(e); }
    }
    private void frame(int b, int x, int y, int w, int h) { glBindFramebuffer(GL_FRAMEBUFFER, b); glViewport(x, y, w, h); this.x = x; this.y = y; this.w = w; hh = h; }
    private void flat() { glBindVertexArray(0); glDrawArrays(GL_TRIANGLE_STRIP, 0, 4); }

    /** On the graphics chip. Without the carrier it is put there now, and the screen waits for it. */
    private boolean load(int id) {
        Slot s;
        int o = 0;
        synchronized (lock) {
            for (int i = 0; i < held.length; i++) if (held[i] == id) { heldAt[i] = frame; return true; }
            if (helped || (s = slot(id)) == null) return false;
            s.used = frame;
            for (int i = 1; i < held.length; i++) if (heldAt[i] < heldAt[o]) o = i;
        }
        put(s, o);
        synchronized (lock) { held[o] = id; heldAt[o] = frame; }
        return true;
    }
    private void put(Slot s, int o) {
        glActiveTexture(GL_TEXTURE0);
        for (int j = 0; j < 3; j++) if (has[o][j] = s.in[j]) {
            Bitmap b = s.b[j];
            glBindTexture(GL_TEXTURE_2D, tex[o][j]);
            int size = b.getWidth() << 16 | b.getHeight();
            if (wide[o][j] == size) GLUtils.texSubImage2D(GL_TEXTURE_2D, 0, 0, 0, b); else { GLUtils.texImage2D(GL_TEXTURE_2D, 0, b, 0); wide[o][j] = size; }
        }
    }

    /**
     * Takes the pictures to the graphics chip on a thread of its own, before they are due: up to 10 MB each. Done while drawing, one picture of the screen
     * in five came late in the car (1 January 2027). false: this chip does not let two threads share; the drawing does it, as before.
     */
    private volatile boolean helped;
    private void carry(EGLContext mine, EGLSurface none) {
        android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_DISPLAY);
        if (!EGL14.eglMakeCurrent(display, none, none, mine)) { android.util.Log.w("VW", "clim : sans porteur " + EGL14.eglGetError()); return; }
        synchronized (lock) { helped = true; lock.notifyAll(); }
        try {
            while (up) {
                Slot s = null;
                int o = -1, id = -1;
                synchronized (lock) {
                    for (int i = 0; i < wants && s == null; i++) if (!carried(wanted[i])) s = slot(id = wanted[i]);
                    if (s != null) for (int i = 0; i < held.length; i++) if (heldAt[i] < frame - 2 && !wanted(held[i]) && (o < 0 || heldAt[i] < heldAt[o])) o = i;   // the last ones may still be read by the chip
                    if (o < 0) { lock.wait(); continue; }
                    s.busy = true;
                    held[o] = -1;
                }
                put(s, o);
                long f = glFenceSync(GL_SYNC_GPU_COMMANDS_COMPLETE, 0);
                glClientWaitSync(f, GL_SYNC_FLUSH_COMMANDS_BIT, 200000000L);
                glDeleteSync(f);
                synchronized (lock) { s.busy = false; s.used = frame; held[o] = id; heldAt[o] = frame - 3; lock.notifyAll(); }
            }
        } catch (Throwable e) { h.post(() -> fail(e)); }
    }
    private boolean carried(int id) { for (int i : held) if (i == id) return true; return false; }
    private int holder(int id) { synchronized (lock) { for (int i = 0; i < held.length; i++) if (held[i] == id) return i; return 0; } }

    /** Where the eye is, and what hides the air. */
    private boolean own, keen;
    private boolean quick;                                   // the camera runs: nine distances read for each point of the screen and each sheet of air would not be seen, and cost the picture its time
    private boolean light;                                   // the air half as fine: while the camera runs, and all along in front of the windscreen, which it fills
    private double was;
    private void eye(int far, boolean pan) {
        glUniform3fv(at("Pc"), 1, P, 0); glUniformMatrix3fv(at("V"), 1, false, V, 0); f("tn", tn); f("t", v.t);
        bind("D", 1, far); glUniform4f(at("vp"), x, y, w, hh); f("pan", pan ? 1 : 0); f("quick", quick ? 1 : 0); boolean in = own && !pan; glUniform4f(at("ch"), in ? 0 : 1, 0, 0, in ? 1 : 0); pano();
    }
    private float[] big;                                     // the large picture: where from, which way (columns), zoom, shape
    private void pano() { glUniformMatrix3fv(at("R"), 1, false, big, 3); f("f", big[12]); f("ar", big[13]); }

    private final float[] C = new float[24], col = new float[24];

    /** The middle view: a large picture in which the eye turns. */
    private void middle() {
        if (big == null) big = pack.camera(pack.table.get("_base")[6]);
        double cote = v.aside(), gl = Math.max(v.glass.x, v.front.x), fo = v.strength(), hotL = v.seatL.x, hotR = v.seatR.x;
        double high = -.05 * (1 - gl) * Voyage.cl(hotR) * cote;   // never lifted for the windscreen: the journeys leave from the level view, and both melted together showed everything twice
        double[] T = {-cote * .47, -.75, mix(.69, .645, cote) + high};
        for (int i = 0; i < 3; i++) P[i] = big[i];
        double fx = T[0] - P[0], fy = T[1] - P[1], fz = T[2] - P[2], n = Math.sqrt(fx * fx + fy * fy + fz * fz); fx /= n; fy /= n; fz /= n;
        double rx = fy, ry = -fx, m = Math.hypot(rx, ry); rx /= m; ry /= m;          // F x up
        double ux = ry * fz, uy = -rx * fz, uz = rx * fy - ry * fx;                   // R x F
        V[0] = (float) rx; V[1] = (float) ry; V[2] = 0; V[3] = (float) ux; V[4] = (float) uy; V[5] = (float) uz; V[6] = (float) -fx; V[7] = (float) -fy; V[8] = (float) -fz;
        tn = (float) Math.tan(mix(80, 61, cote) * Math.PI / 360);
        double foG = mix(1, .42, cote);
        tint(v.left.x, 2.3 * v.chest.x * fo * foG, C, 0); tint(v.right.x, 2.3 * v.chest.x * fo, C, 3);
        tint(v.left.x, 2 * gl * fo * foG, C, 6); tint(v.right.x, 2 * gl * fo, C, 9);
        C[12] = C[13] = C[14] = (float) (1.15 * glow(hotL) * foG); C[15] = C[16] = C[17] = (float) (1.15 * glow(hotR));
        tint(v.left.x, 2 * v.feet.x * fo * foG, C, 18); tint(v.right.x, 2 * v.feet.x * fo, C, 21);
        glDisable(GL_BLEND); use(centre); bind("A", 0, middle[0]); bind("L", 1, middle[1]); glUniform3fv(at("C"), 8, C, 0); glUniformMatrix3fv(at("V"), 1, false, V, 0); f("tn", tn); f("cote", cote); f("dr", keen ? 1 : 0); pano(); flat();
        blow(middle[2], true, fo, foG, 1, gl);
    }

    /** A journey: the picture of this moment, or two nearly alike, and what it shows of its own. */
    private void journey() {
        int a = holder(v.a), b = holder(v.b), ka = pack.table.get(name(v.a) + "b")[6];
        double z = v.mixed;
        FloatBuffer c = pack.cams;
        camera(ka);
        float rows = c.get(ka * 16 + 14);
        char k = Voyage.files(v.eye.k);
        double ue = Voyage.cl(v.u()), fo = v.strength(), gl = Math.max(v.glass.x, v.front.x);
        boolean side = k == 'T' || k == 'S', glassy = k == 'V' || k == 'W' || k == 'A';
        double foD = side ? mix(1, .42, ue) : 1;
        java.util.Arrays.fill(C, 0);
        tint(v.left.x, 2.3 * v.chest.x * fo, C, 0); tint(v.right.x, 2.3 * v.chest.x * fo * foD, C, 3); tint(v.left.x, 2 * gl * fo, C, 6); tint(v.right.x, 2 * gl * fo, C, 9);
        tint(v.left.x, 2 * v.feet.x * fo * (k == 'P' ? mix(1, .62, ue) : 1), C, 12); tint(v.right.x, 2 * v.feet.x * fo, C, 15);
        glDisable(GL_BLEND); use(scene);
        bind("A", 0, tex[a][0]); bind("B", 1, tex[b][0]); bind("La", 2, has[a][1] ? tex[a][1] : black); bind("Lb", 3, has[b][1] ? tex[b][1] : black);
        glUniform3fv(at("C"), 6, C, 0); f("fr", a == b ? 0 : z); f("cote", side ? ue : 0); f("bo", k == 'R' || k == 'C' || k == 'O' || k == 'A' ? 0 : k == 'B' || k == 'L' || k == 'F' ? ue * .25 : ue); f("toi", k == 'L' ? .55 * ue : 0);
        f("rows", Math.max(1, rows)); f("dr", c.get(ka * 16 + 15)); f("glass", glassy ? 1 : 0); f("feet", k == 'P' ? 1 : k == 'A' ? 2 : 0); f("heat", k == 'S' ? 1 : 0);
        double hot = v.seatL.x, cha = Voyage.cl(hot) * .8 + Voyage.cl(hot - 1) * .1 + Voyage.cl(hot - 2) * .1, g = 1.15 * glow(hot);
        glUniform3f(at("CH"), (float) g, (float) g, (float) g); f("th", 1 - 1.35 * cha); f("onde", v.wave);
        flat();
        int o = z > .5 ? b : a;
        own = !has[o][2];                                         // distances beside the picture, or in it (what would be its transparency)
        if (own && !has[o][1]) return;
        int far = tex[o][own ? 0 : 2];
        glEnable(GL_BLEND);
        if (v.fog > .003f) { glBlendFunc(GL_ONE, GL_ONE_MINUS_SRC_ALPHA); use(fog); eye(far, false); bind("N", 0, noise); f("bu", v.fog); f("net", v.clear); pane(panes); }
        if (k == 'W' && v.ice > .003f || k == 'L') { glBlendFunc(GL_ONE, GL_ONE_MINUS_SRC_ALPHA); use(ice); eye(far, false); bind("N", 0, noise); bind("G", 2, frost); f("gel", k == 'L' ? 1 : v.ice); f("net", k == 'L' ? v.melt : v.thaw); f("fil", v.wires); f("rear", k == 'L' ? 1 : 0); pane(k == 'L' ? rear : panes); }
        if (light) {
            glBlendFunc(GL_ONE, GL_ONE_MINUS_SRC_COLOR); use(over); bind("A", 0, mist); f("al", 1); flat();
            use(air); eye(far, false); bind("N", 0, noise); f("fond", 0);
        } else blow(far, false, fo, 1, foD, gl);
        if (hot > .01 && k == 'S') {
            int[] w = {120, 140, 165, 190}, l = {70, 80, 105, 140};
            for (int i = 0; i < 4; i++) { plain(255, w[i], l[i], col, i * 3); }
            f("t", v.t * .42); f("fond", 1);
            outlet(WARM, 9, 1, WARM[3][2] * Math.pow(hot / 3, .7) * ue, Voyage.cl(hot * 1.1), 0);
        }
        if (v.ring > .01f) ring();
        if (v.crystals > .01f) {
            glBlendFunc(GL_ONE, GL_ONE); use(star); eye(far, false); f("K", v.crystals); f("size", hh / 1088.);
            for (float[][] m : new float[][][]{MID, SIDE}) for (int s = 1; s >= -1; s -= 2) { points(m[0], s); glBindVertexArray(0); glDrawArrays(GL_POINTS, 0, 80); }
        }
    }
    private void camera(int ka) {
        int kb = pack.table.get(name(v.b) + "b")[6];
        double z = v.mixed;
        FloatBuffer c = pack.cams;
        for (int i = 0; i < 3; i++) P[i] = (float) mix(c.get(ka * 16 + i), c.get(kb * 16 + i), z);
        for (int i = 0; i < 9; i++) V[i] = (float) mix(c.get(ka * 16 + 3 + i), c.get(kb * 16 + 3 + i), z);
        tn = (float) mix(c.get(ka * 16 + 12), c.get(kb * 16 + 12), z);
    }

    /**
     * The air half as fine: close to the windscreen its ten sheets fill the screen, twice the work of any other journey, and pictures came late (film of 1 January 2027).
     * Painted half as fine, before the rest, then laid over it in one go: one over another they screen the same way, so nothing changes but the fineness (compared side by side: no difference to be seen).
     */
    private void running() {
        int o = holder(v.mixed > .5 ? v.b : v.a);
        own = !has[o][2];
        if (own && !has[o][1]) return;
        char k = Voyage.files(v.eye.k);
        camera(pack.table.get(name(v.a) + "b")[6]);
        frame(mistIn, 0, 0, 640, 272);
        glClearColor(0, 0, 0, 1); glClear(GL_COLOR_BUFFER_BIT);
        blow(tex[o][own ? 0 : 2], false, v.strength(), 1, k == 'T' || k == 'S' ? mix(1, .42, Voyage.cl(v.u())) : 1, Math.max(v.glass.x, v.front.x));
    }

    private void pane(int m) { tint(v.left.x, 1, col, 0); glUniform3fv(at("cg"), 1, col, 0); tint(v.right.x, 1, col, 0); glUniform3fv(at("cd"), 1, col, 0); glBindVertexArray(m); glDrawElements(GL_TRIANGLES, paneCount, GL_UNSIGNED_SHORT, 0); }

    private final float[] pts = new float[12];
    private void points(float[] o, int side) { for (int j = 0; j < 12; j++) pts[j] = j % 3 == 0 ? o[j] * side : o[j]; glUniform3fv(at("A"), 4, pts, 0); }

    /** The air of every outlet that is open. */
    private void blow(int far, boolean pan, double fo, double foG, double foD, double gl) {
        glEnable(GL_BLEND); glBlendFunc(GL_ONE, GL_ONE_MINUS_SRC_COLOR); use(air); eye(far, pan); bind("N", 0, noise);
        f("t", v.puff); f("seg", -1); f("plat", 0); f("fond", 0);
        for (int s = 1; s >= -1; s -= 2) for (int j = 0; j < 4; j++) tint(v.before(s > 0, j), 1, col, (s > 0 ? 0 : 12) + j * 3);
        double[] on = {gl, v.feet.x, v.chest.x};
        for (int i = 0; i < 3; i++) {
            if (on[i] * fo < .01) continue;
            double k = Math.min(1, on[i] * (pan ? 1 : 1.6)) * fo, push = pan ? 9 : i == 2 ? 1 : on[i];
            for (int q = 0; q < (i == 2 ? 2 : 1); q++) {
                float[][] m = i == 0 ? GLASS : i == 1 ? FEET : q == 0 ? MID : SIDE;
                for (int s = 1; s >= -1; s -= 2) outlet(m, q, s, m[3][2] * k * (s > 0 ? foG : foD), push, s > 0 ? 0 : 12);
            }
        }
    }
    private void outlet(float[][] m, int i, int side, double k, double push, int from) {
        points(m[0], side);
        glUniform4fv(at("S0"), 1, m[1], 0); glUniform4fv(at("S1"), 1, m[2], 0); f("nf", m[3][0]); f("fin", m[3][1]); f("seed", i * 31 + (side > 0 ? 3 : 57)); f("pousse", push * 1.35); f("K", k);
        glUniform3fv(at("col"), 4, col, from);
        glBindVertexArray(ribbon);
        for (int j = 0; j < 5; j++) { f("k", j / 4. * 2 - 1); glDrawElements(GL_TRIANGLES, count, GL_UNSIGNED_SHORT, 0); }
    }

    private static void ringAt(int i, double[] p, double[] d) {
        double h = i * Math.PI / 2 + Math.PI / 2, k = Math.PI / 6;
        p[0] = .56 * Math.cos(h); p[1] = -.17 + .36 * Math.sin(h); p[2] = .90 - .10 * Math.sin(h);
        d[0] = -.56 * Math.sin(h) * k; d[1] = .36 * Math.cos(h) * k; d[2] = -.10 * Math.cos(h) * k;
    }
    /** Recirculation: a ring of air that turns in the cabin. */
    private void ring() {
        f("t", v.t * 1.1); f("plat", 1); f("fond", 0);
        double[] p = new double[3], d = new double[3], q = new double[3], e = new double[3];
        float[] l = new float[3], r = new float[3];
        for (int i = 0; i < 4; i++) {
            ringAt(i, p, d); ringAt(i + 1, q, e);
            for (int j = 0; j < 3; j++) { ROUND[0][j] = (float) p[j]; ROUND[0][3 + j] = (float) (p[j] + d[j]); ROUND[0][6 + j] = (float) (q[j] - e[j]); ROUND[0][9 + j] = (float) q[j]; }
            for (int j = 0; j < 4; j++) { double k = Voyage.cl(.5 + ROUND[0][j * 3] * 1.4); tint(v.right.x, 1, r, 0); tint(v.left.x, 1, l, 0); for (int c = 0; c < 3; c++) col[j * 3 + c] = (float) mix(r[c], l[c], k); }
            f("seg", i);
            outlet(ROUND, 0, 1, ROUND[3][2], v.ring * 1.15 / 1.35, 0);
        }
        f("seg", -1); f("plat", 0);
    }
}
