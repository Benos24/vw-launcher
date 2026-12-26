# dans les 3 min après l'allumage : le service revient avec le menu ouvert, puis Performance, puis depuis une autre appli
. /data/local/tmp/lib.sh; logcat -c; echo "allume depuis $(cut -d' ' -f1 /proc/uptime) s"; V() { settings put secure enabled_accessibility_services ''; sleep 4; }; R() { settings put secure enabled_accessibility_services $P/$P.HomeService; sleep 3; }
page 1; t 899 676; sleep 1; input swipe 900 330 300 330 200; sleep 1.2; V; R; s qg5_perf; home; page 1; V; t 640 676; sleep 1; R; s qg5_menu; t 640 676; sleep .7
V; am start -n com.google.android.deskclock/com.android.deskclock.DeskClock >/dev/null 2>&1; sleep 1.5; R; s qg5_appli; echo "fin a $(cut -d' ' -f1 /proc/uptime) s"; logcat -d | grep "START u0" | cut -c1-150; fin
