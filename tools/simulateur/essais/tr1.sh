# trace des images de la voiture réellement montrées (version d'essai avec VWF) : pages, portes, radar
. /data/local/tmp/lib.sh; m() { b --ei message $1 --es octets "$2"; }; logcat -G 8M; input keyevent HOME; sleep 1; b --ei rouler 57 --ei etat 32 --ei rythme 600 --ez gros true; m 1285 "00"; sleep 3; logcat -c
t 248 44; sleep 4; t 110 224; sleep 5; t 110 308; sleep 3; t 1108 572; sleep 2.5; t 110 140; sleep 4
log -t VWF "0 PORTES 1"; m 1285 "40"; sleep 2; m 1285 "C0"; sleep 2; m 1285 "00"; sleep 5; log -t VWF "0 RADAR 1"; for i in 1 2 3 4 5; do m 1287 "FF 20 40 FF 64 FF FF FF FF 64"; sleep .4; done; for i in 1 2 3 4 5; do m 1287 "FF 20 40 FF 64 05 FF FF FF 64"; sleep .4; done
logcat -d -s VWF > vwf.txt; fin
