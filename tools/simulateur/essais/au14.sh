# sans le fichier d'images puis avec : pages d'avant, puis les nouvelles, sans redemarrer. Photos $1_N
. /data/local/tmp/lib.sh; logcat -c; n=0; f() { n=$((n+1)); s $1_$n; }; m() { b --ei message $1 --es octets "$2"; }; N=$1
b --ei rouler 57 --ei etat 32 --ei rythme 600 --ez gros true; m 1285 00; m 1289 "40 54 0B 13 00 00"; home; t 248 44; sleep 2; f $N; t 110 224; sleep 1; input swipe 900 300 400 300 140; sleep 2; f $N; t 248 44; sleep 1
m 1285 40; sleep 2; f $N; m 1285 00; sleep 4; R="FF 20 40 FF 64 FF FF FF FF 64"; m 1287 "$R"; sleep .5; m 1287 "$R"; sleep 1; f $N; sleep 4; m 1289 "40 34 0B 13 00 00"; sleep 2.5; f $N; t 640 300; sleep .6; fin
