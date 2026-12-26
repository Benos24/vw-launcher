# temoin : meme geste dans l'Horloge, sans le launcher ; combien de fois le panneau d'Android se referme-t-il seul ?
. /data/local/tmp/lib.sh; f() { dumpsys window 2>/dev/null | grep mCurrentFocus | grep -c NotificationShade; }
am start -n com.google.android.deskclock/com.android.deskclock.DeskClock >/dev/null 2>&1; sleep 4; o=0; n=0
for k in $(seq 1 16); do input swipe 640 3 640 $1 $2; sleep 1.2; [ $(f) = 1 ] && o=$((o+1)); n=$((n+1)); input keyevent BACK; sleep 2; [ $(f) = 1 ] && input keyevent BACK; done; echo "restes ouverts : $o sur $n"; input keyevent HOME; fin
