package ma.passat.mib;

/** Enabling it is what lets the launcher read the media sessions (title, artist, cover). It only looks at what ZLINK posts, for the diagnostic. */
public class MediaListener extends android.service.notification.NotificationListenerService {
    static volatile String zlink = "aucune";

    @Override public void onListenerConnected() {
        try { for (android.service.notification.StatusBarNotification n : getActiveNotifications()) onNotificationPosted(n); } catch (Exception ignored) { }
    }

    @Override public void onNotificationPosted(android.service.notification.StatusBarNotification n) {
        if (n == null || !n.getPackageName().contains("zlink")) return;
        android.os.Bundle b = n.getNotification().extras;
        zlink = b.getCharSequence("android.title") + " | " + b.getCharSequence("android.text") + (b.get("android.mediaSession") != null ? " | session" : "")
                + (n.getNotification().getLargeIcon() != null ? " | image" : "");
    }
}
