# pages voiture, portes, clim : captures. cr3.sh froid = appli relancée d'abord ; propos = seulement À propos
. /data/local/tmp/lib.sh; m() { b --ei message $1 --es octets "$2"; }
if [ "$1" = propos ]; then set1; t 100 584; sleep 1.2; t 984 156; sleep 1.2; s 00; input keyevent BACK; input keyevent HOME; fin; exit; fi
input keyevent HOME; sleep 1; if [ "$1" = froid ]; then kill -9 $(pidof $P); sleep 1; input keyevent HOME; sleep 9; acc ON; sleep 11; fi
b --ei rouler 50 --ei etat 32 --ei rythme 600 --ez gros true; m 1285 "00"; m 1289 "00 10 0B 1F 00 00"; sleep 9
t 248 44; sleep 3; s 00; t 248 44; sleep 1; m 1285 "40"; sleep 2; s 01; m 1285 "00"; sleep 4; m 1289 "40 54 0B 19 00 00"; sleep 6; s 02; fin
