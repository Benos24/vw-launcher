# titre par defaut : 1 et 2 jour / nuit, 3 apercu
. /data/local/tmp/lib.sh; logcat -c
input keyevent HOME; sleep 1; input swipe 900 300 300 300 160; sleep 1.2; s sk22_1; t 1083 676; sleep 1.2; s sk22_2; t 1083 676; sleep 1
am start -W -n $P/.SettingsActivity >/dev/null; sleep 3; t 1174 153; sleep 1; s sk22_3; input keyevent HOME; fin
