# diagnostic court en SOMBRE : pages, Etat, porte droite, radar, menu, Reglages, au revoir. Photos dj_1.. ; remet le mode clair
. ./lib.sh; logcat -c; n=0; f() { sleep ${1:-1.1}; n=$((n+1)); s dj_$n; }; m() { b --ei message $1 --es octets "$2"; }
input keyevent HOME; sleep 1; grep -q 'name="day" value="true"' $X && t 157 44; sleep 2; f; t 1083 676; f; t 248 44; sleep 1; t 110 224; f 7; t 110 308; f 5; t 248 44; sleep 1
m 1285 00; m 1285 80; f 2.5; f 3; m 1285 00; sleep 2.5; m 1287 "FF 20 40 FF 64 FF FF FF FF 64"; f 1.8; m 1287 "FF FF FF FF 64 FF FF FF FF 64"; sleep 4
t 640 676; f; input keyevent BACK; sleep 5; set1; f .5; t 120 328; f; input keyevent BACK; sleep 1.5; b --ei rouler 2; sleep 2; b --ei rouler 0; f 4; t 640 400; sleep 1; t 157 44; sleep 2; grep -o 'name="day" value="[a-z]*"' $X; fin
