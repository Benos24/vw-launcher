# plein ecran de Performance : volume des l'entree, puis clim, portes, radar en bande, sortie avec le volume ouvert, onglets touches tres vite. Photos eh_N
. /data/local/tmp/lib.sh; logcat -c; n=0; f() { n=$((n+1)); s eh_$n; }; dd() { t 640 300; sleep .1; t 640 300; }; m() { b --ei message $1 --es octets "$2"; }
b --ei rouler 57 --ei etat 32 --ei rythme 600 --ez gros true; m 1285 00; m 1289 "40 54 0B 13 00 00"; home; t 899 676; sleep 1.6; dd; sleep .25; b --ei vol 11; sleep .8; f; sleep 2.6
m 1289 "40 34 0B 13 00 00"; sleep 1.2; f; b --ei vol 13; sleep .7; f; sleep 7; m 1285 40; sleep 1.2; f; m 1285 00; sleep 3; R="FF 20 40 FF 64 FF FF FF FF 64"; m 1287 "$R"; sleep .4; m 1287 "$R"; sleep .8; f; sleep 4
b --ei vol 9; sleep .5; dd; sleep .9; f; sleep 2.6; t 899 676; sleep 1; t 248 44; sleep 1.2; t 110 224; t 110 308; sleep 2; f; t 110 224; t 110 140; sleep 2; f; t 248 44; sleep .6; fin
