# diagnostic court : portes, radar, clim, puis les memes par-dessus une appli (horloge). Photos dh_1..
. ./lib.sh; logcat -c; n=0; f() { sleep ${1:-1.1}; n=$((n+1)); s dh_$n; }; m() { b --ei message $1 --es octets "$2"; }; R="FF 20 40 FF 64 FF FF FF FF 64"; Z="FF FF FF FF 64 FF FF FF FF 64"
input keyevent HOME; sleep 1; b --ei rouler 2 --ei etat 32 --ei rythme 600 --ez gros true; m 1285 00; m 1289 "40 54 11 13 00 00"; sleep 1; m 1285 48; f 2.2; m 1285 00; f .9; sleep 1.5
m 1287 "$R"; f 1.8; m 1287 "$Z"; sleep 4.5; m 1289 "40 54 0B 19 00 00"; f 3; b --ei vol 9; f .8; t 640 400; sleep 1.5
sleep 2; am start -n com.google.android.deskclock/com.android.deskclock.DeskClock >/dev/null; sleep 2; m 1289 "40 54 0D 19 00 00"; f 1.5; sleep 7; m 1285 40; f 1.8; m 1285 00; sleep 2.5; m 1287 "$R"; f 1.5; m 1287 "$Z"; sleep 4; b --ei vol 12; f .8; input keyevent HOME; f 2.5; fin
