# film des pages voiture, enregistré par le PC (adb emu screenrecord), sans enregistreur dans le poste
. /data/local/tmp/lib.sh; m() { b --ei message $1 --es octets "$2"; }; input keyevent HOME; sleep 1; b --ei rouler 57 --ei etat 32 --ei rythme 600 --ez gros true; m 1285 "00"; sleep 3
t 248 44; sleep 5; t 110 224; sleep 6; t 110 308; sleep 4; for i in 1 2 3; do t $((916+96*i)) 572; sleep 2.8; done; t 110 140; sleep 4
m 1285 "40"; sleep 3; m 1285 "00"; sleep 4; for i in 1 2 3 4 5 6; do m 1287 "FF 20 40 FF 64 FF FF FF FF 64"; sleep .4; done; for i in 1 2 3 4 5 6; do m 1287 "FF 05 08 FF 64 FF FF FF FF 64"; sleep .4; done; fin
