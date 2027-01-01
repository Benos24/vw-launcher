# enchainements durs : appuis tres rapides, fenetres pendant un mouvement, recul, contact ; photos ef_N, controle final
. /data/local/tmp/lib.sh; logcat -c; n=0; f() { n=$((n+1)); s ef_$n; }; p() { b --ei message 1285 --es octets "$1"; }; rad() { b --ei message 1287 --es octets "$1"; }; air() { b --ei message 1289 --es octets "$1"; }
b --ei rouler 57 --ei etat 96 --ei rythme 600 --ez gros true; p 00; home
for i in 1 2 3 4 5 6 7; do t 1083 676; sleep .08; done; sleep 1.2; f
t 248 44; sleep .1; t 110 224; sleep .15; t 110 308; sleep .15; t 110 140; sleep .1; t 110 224; sleep 3; f
p 40; sleep .4; t 640 300; sleep .3; p C0; sleep 1.5; f; air "40 54 0B 13 00 00"; sleep .2; air "40 34 0B 13 00 00"; sleep .8; f; p 00; sleep 1; f; sleep 5
rad "FF 20 40 FF 64 FF FF FF FF 64"; sleep .5; rad "FF 20 40 FF 64 FF FF FF FF 64"; sleep .3; rev 1; sleep 2; f; rev 0; sleep 2.5; f; t 899 676; sleep .15; t 248 44; sleep .15; t 899 676; sleep .1; t 640 676; sleep 1.5; f; t 640 676; sleep .8; f
t 157 44; sleep .1; t 157 44; sleep .1; t 157 44; sleep .2; input swipe 300 300 900 300 120; sleep 2.5; f; t 157 44; sleep 2; f; input keyevent HOME; sleep 1; f; fin
