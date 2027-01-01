package ma.passat.mib;

import android.view.animation.AnimationUtils;

/**
 * Time as the screen shows it: a whole number of its refreshes, never the moment when the program happened to look at its watch.
 * The pictures of the car are 30 a second: read on the clock of the system they stayed 1, 2 or 3 refreshes, and the movement shook.
 */
final class Beat {
    static float rate = 60;                                  // refreshes a second, told by the screen
    private long was = -1;

    static void on(android.view.View v) { android.view.Display d = v.getDisplay(); if (d != null && d.getRefreshRate() > 20) rate = d.getRefreshRate(); }

    void rest() { was = -1; }

    /** Seconds since the last call, 0 the first time and when asked twice for the same refresh. Only while drawing or in postOnAnimation. */
    float next(float most) {
        long now = AnimationUtils.currentAnimationTimeMillis();
        float dt = was < 0 ? 0 : whole(now - was, rate);
        was = now;
        return Math.min(most, dt);
    }

    static float whole(long ms, float rate) { return Math.max(0, Math.round(ms * rate / 1000)) / rate; }
}
