package ma.passat.mib;

import android.content.Context;
import android.content.pm.PackageManager;
import android.content.res.AssetFileDescriptor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import java.io.FileInputStream;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.channels.FileChannel;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Pictures of the car for the animated pages. They lie in an app of their own (ma.passat.images), signed with the same key, installed once: they are too heavy for the launcher
 * and must not be put on the Internet. Each file: « VWP1 », length of the table, table (name: x, y, width, height, place, length…), pictures cut to what is not empty.
 */
final class Pack {
    static final String APP = "ma.passat.images";
    final Map<String, int[]> table = new HashMap<>();
    FloatBuffer cams;                                        // the camera of each picture, 16 numbers, for those drawn on a ground of ours
    int most;                                                // pixels of the largest one
    private FileInputStream in;                              // kept: closing it would close the channel
    private FileChannel channel;
    private long base;

    static boolean installed(Context c) { return c.getPackageManager().checkSignatures(c.getPackageName(), APP) == PackageManager.SIGNATURE_MATCH; }

    /** Null when the pictures are not installed, or not whole: the page as it was before is shown instead. */
    static Pack open(Context c, String name) {
        try {
            if (!installed(c)) return null;
            Pack p = new Pack();
            AssetFileDescriptor f = c.createPackageContext(APP, 0).getAssets().openFd(name + ".vwp");
            p.in = f.createInputStream();
            p.channel = p.in.getChannel();
            long start = f.getStartOffset(), all = f.getLength();
            ByteBuffer h = p.read(start, 8);
            int n;
            if (h.getInt() != 0x56575031 || (n = h.getInt()) <= 0 || n > 1 << 22) return null;
            org.json.JSONObject j = new org.json.JSONObject(new String(p.read(start + 8, n).array(), "UTF-8"));
            p.base = start + 8 + n;
            for (Iterator<String> i = j.keys(); i.hasNext(); ) {
                String k = i.next();
                org.json.JSONArray a = j.getJSONArray(k);
                int[] v = new int[a.length()];
                for (int q = 0; q < v.length; q++) v[q] = a.getInt(q);
                if (p.base + v[4] + v[5] > start + all) return null;
                p.table.put(k, v);
                p.most = Math.max(p.most, v[2] * v[3]);
            }
            int[] cam = p.table.remove("_cam");
            if (cam != null) p.cams = p.read(p.base + cam[4], cam[5]).asFloatBuffer();
            return p;
        } catch (Exception | OutOfMemoryError e) { return null; }
    }

    private ByteBuffer read(long at, int n) throws java.io.IOException {
        ByteBuffer b = ByteBuffer.allocate(n);
        while (b.hasRemaining()) { int r = channel.read(b, at + b.position()); if (r < 0) throw new java.io.EOFException(); }   // at a place given: several threads may read at once
        b.flip();
        return b;
    }

    /** What is not a picture. */
    ByteBuffer raw(String name) throws java.io.IOException { int[] v = table.get(name); return read(base + v[4], v[5]); }
    float[] camera(int rank) { float[] o = new float[16]; for (int i = 0; i < 16; i++) o[i] = cams.get(rank * 16 + i); return o; }

    boolean apart;                                             // the « transparency » holds something else: colours left as they are

    /** into: memory of a former picture, used again; null = memory of its own. */
    Bitmap decode(String name, Bitmap into) throws java.io.IOException {
        int[] v = table.get(name);
        if (v == null) return null;
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inScaled = false;
        o.inPremultiplied = !apart || name.charAt(0) == '_';
        o.inMutable = into != null;
        o.inBitmap = into;
        return BitmapFactory.decodeByteArray(read(base + v[4], v[5]).array(), 0, v[5], o);
    }
}
