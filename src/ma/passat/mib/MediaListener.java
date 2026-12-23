package ma.passat.mib;

/** Enabling it is what lets the launcher read the media sessions (title, artist, cover). It only looks at what ZLINK posts, for the diagnostic. */
public class MediaListener extends android.service.notification.NotificationListenerService {
    static volatile String zlink = "aucune";
    /** Texts of the notification of each radio app: some give the programme only there. */
    static final java.util.Map<String, java.util.List<String>> radio = new java.util.concurrent.ConcurrentHashMap<>();

    @Override public void onListenerConnected() {
        try { for (android.service.notification.StatusBarNotification n : getActiveNotifications()) onNotificationPosted(n); } catch (Exception ignored) { }
    }

    @Override public void onNotificationPosted(android.service.notification.StatusBarNotification n) {
        if (n != null && n.getPackageName().contains("radio")) {
            java.util.List<String> l = new java.util.ArrayList<>();
            for (String k : new String[]{"android.text", "android.bigText", "android.subText", "android.title"}) {
                CharSequence t = n.getNotification().extras.getCharSequence(k);
                if (t != null && t.toString().trim().length() > 0) l.add(t.toString());
            }
            radio.put(n.getPackageName(), l);
        }
        if (n == null || !n.getPackageName().contains("zlink")) return;
        android.os.Bundle b = n.getNotification().extras;
        zlink = b.getCharSequence("android.title") + " | " + b.getCharSequence("android.text") + (b.get("android.mediaSession") != null ? " | session" : "")
                + (n.getNotification().getLargeIcon() != null ? " | image" : "");
    }

    @Override public void onNotificationRemoved(android.service.notification.StatusBarNotification n) { if (n != null) radio.remove(n.getPackageName()); }
}
