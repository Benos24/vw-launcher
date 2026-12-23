import android.os.SystemClock;
import android.view.InputDevice;
import android.view.MotionEvent;

/**
 * Gestes de vrais doigts pour le simulateur, a plusieurs doigts et a 120 points par seconde. Lance par app_process, voir LISEZMOI.md.
 * Un geste par argument : "doigt,debut_ms,duree_ms,x0,y0,x1,y1[,x2,y2...]" (le doigt suit la ligne brisee) ; tous sont joues sur la meme horloge.
 */
public class Doigts {
    public static void main(String[] a) throws Exception {
        Object im = Class.forName("android.hardware.input.InputManager").getMethod("getInstance").invoke(null);
        java.lang.reflect.Method inject = im.getClass().getMethod("injectInputEvent", android.view.InputEvent.class, int.class);
        int n = a.length; float[][] g = new float[n][]; long end = 0;
        for (int i = 0; i < n; i++) { String[] s = a[i].split(","); g[i] = new float[s.length]; for (int k = 0; k < s.length; k++) g[i][k] = Float.parseFloat(s[k]); end = Math.max(end, (long) (g[i][1] + g[i][2])); }
        java.util.TreeMap<Integer, float[]> down = new java.util.TreeMap<>();
        long t0 = SystemClock.uptimeMillis(), first = 0;
        for (long t = 0; t <= end + 9; t = SystemClock.uptimeMillis() - t0) {
            boolean moved = false;
            for (float[] f : g) {
                int id = (int) f[0]; boolean on = t >= f[1] && t < f[1] + f[2]; float[] was = down.get(id);
                int legs = (f.length - 3) / 2 - 1; float p = Math.max(0, Math.min(1, (t - f[1]) / Math.max(1, f[2]))) * legs; int leg = Math.min(Math.max(0, legs - 1), (int) p); p -= leg;
                float x = legs < 1 ? f[3] : f[3 + leg * 2] * (1 - p) + f[5 + leg * 2] * p, y = legs < 1 ? f[4] : f[4 + leg * 2] * (1 - p) + f[6 + leg * 2] * p;
                if (on && was == null) {
                    down.put(id, new float[]{x, y, f[1]});
                    if (down.size() == 1) first = SystemClock.uptimeMillis();
                    send(inject, im, first, down, down.size() == 1 ? MotionEvent.ACTION_DOWN : MotionEvent.ACTION_POINTER_DOWN | index(down, id) << 8);
                } else if (on) { if (was[0] != x || was[1] != y) { was[0] = x; was[1] = y; moved = true; } }
                else if (was != null && was[2] == f[1]) {
                    was[0] = f[f.length - 2]; was[1] = f[f.length - 1];
                    send(inject, im, first, down, MotionEvent.ACTION_MOVE);
                    send(inject, im, first, down, down.size() == 1 ? MotionEvent.ACTION_UP : MotionEvent.ACTION_POINTER_UP | index(down, id) << 8);
                    down.remove(id);
                }
            }
            if (moved && !down.isEmpty()) send(inject, im, first, down, MotionEvent.ACTION_MOVE);
            Thread.sleep(8);
        }
    }
    static int index(java.util.TreeMap<Integer, float[]> d, int id) { return d.headMap(id).size(); }
    static void send(java.lang.reflect.Method inject, Object im, long first, java.util.TreeMap<Integer, float[]> d, int action) throws Exception {
        int n = d.size(), i = 0; MotionEvent.PointerProperties[] pp = new MotionEvent.PointerProperties[n]; MotionEvent.PointerCoords[] pc = new MotionEvent.PointerCoords[n];
        for (java.util.Map.Entry<Integer, float[]> e : d.entrySet()) {
            pp[i] = new MotionEvent.PointerProperties(); pp[i].id = e.getKey(); pp[i].toolType = MotionEvent.TOOL_TYPE_FINGER;
            pc[i] = new MotionEvent.PointerCoords(); pc[i].x = e.getValue()[0]; pc[i].y = e.getValue()[1]; pc[i].pressure = 1; pc[i].size = 1; i++;
        }
        inject.invoke(im, MotionEvent.obtain(first, SystemClock.uptimeMillis(), action, n, pp, pc, 0, 0, 1, 1, 0, 0, InputDevice.SOURCE_TOUCHSCREEN, 0), 0);
    }
}
