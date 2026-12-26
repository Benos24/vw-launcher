. /data/local/tmp/lib.sh; logcat -c; f() { grep -o 'nav_fails" value="[0-9]*' $X || echo "0 echec"; }
sed -i -e '/nav_fails/d' $X; am start -n com.google.android.apps.maps/com.google.android.maps.MapsActivity >/dev/null 2>&1; sleep 2; home; sleep 5
for w in 0.4 0.8 1.2 1.6 1.9; do am start -n com.google.android.deskclock/com.android.deskclock.DeskClock >/dev/null 2>&1; sleep 1.5; am start -n com.google.android.apps.maps/com.google.android.maps.MapsActivity >/dev/null 2>&1; sleep 1.5; input keyevent HOME; sleep $w; am start -n $P/.SettingsActivity >/dev/null; sleep 1.5; done; f; home; sleep 5; s nf1
pr() { set1; t 128 125; sleep .4; t $1 51; sleep .5; shift; while [ $# -gt 1 ]; do t $1 $2; sleep .5; shift 2; done; input keyevent HOME; sleep 2; }
pr 1190 1010 220 ; page 1; s nf2; pr 1190 1010 220 700 220; pr 536 384 499; page 1; s nf3; page 0; s nf4; t 1092 676; sleep 1; s nf5; t 640 676; sleep 1; s nf6; t 640 676; fin
