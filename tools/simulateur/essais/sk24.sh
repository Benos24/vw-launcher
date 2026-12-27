# la date garde sa taille quand la minute change
. /data/local/tmp/lib.sh; logcat -c; settings delete system time_12_24 >/dev/null
input keyevent HOME; sleep 1; input swipe 900 300 300 300 160; sleep 1.2; s sk24_1; sleep $((62 - $(date +%-S))); s sk24_2; fin
