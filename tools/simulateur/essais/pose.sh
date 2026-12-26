# droits du launcher apres une installation neuve ; $1 = reglages a remettre
P=ma.passat.mib; D=/data/data/$P/shared_prefs; mkdir -p $D; [ -n "$1" ] && cp $1 $D/launcher.xml; U=$(stat -c %u:%g /data/data/$P); chown -R $U $D; chmod 771 $D; chmod 660 $D/*.xml 2>/dev/null; restorecon -R /data/data/$P
for g in ACCESS_FINE_LOCATION ACCESS_COARSE_LOCATION READ_MEDIA_AUDIO; do pm grant $P android.permission.$g; done; appops set $P SYSTEM_ALERT_WINDOW allow
cmd notification allow_listener $P/$P.MediaListener; settings put secure enabled_accessibility_services $P/$P.HomeService; settings put secure accessibility_enabled 1; cmd package set-home-activity $P/.MainActivity
