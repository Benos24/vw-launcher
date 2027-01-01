# film des fenetres : portes, radar, clim, volume (clair puis sombre). au13.sh
. /data/local/tmp/lib.sh; logcat -c; m() { b --ei message $1 --es octets "$2"; }; b --ei rouler 57 --ei etat 32 --ei rythme 600 --ez gros true; m 1285 00; m 1289 "40 54 0B 13 00 00"; home; [ -n "$1" ] && { t 157 44; sleep 2; }; sleep 1
command screenrecord --time-limit 30 --bit-rate 16000000 /data/local/tmp/au13.mp4 & F=$!; sleep 1.5; R="FF 20 40 FF 64 FF FF FF FF 64"
m 1287 "$R"; sleep .5; m 1287 "FF 10 30 FF 64 FF FF FF FF 64"; sleep .5; m 1287 "FF FF FF FF 64 FF 20 20 FF 64"; sleep 1.4; m 1287 "FF FF FF FF 64 FF FF FF FF 64"; sleep 4.5
m 1289 "40 34 0B 13 00 00"; sleep 2.5; m 1289 "40 95 0B 13 00 00"; sleep 2.5; b --ei vol 12; sleep 1; t 640 400; sleep 3; t 157 44; sleep 2.2; t 157 44; sleep 2; pkill -2 screenrecord; wait $F; [ -n "$1" ] && { t 157 44; sleep 1.5; }; fin
