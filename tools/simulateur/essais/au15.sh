# couleur choisie $1 (numero) : les pages et fenetres 3D, jour puis nuit. Photos ek_N. Remet la couleur d'avant.
. /data/local/tmp/lib.sh; . ./reglage.sh; logcat -c; n=0; f() { n=$((n+1)); s ek_$n; }; m() { b --ei message $1 --es octets "$2"; }; O=$(grep 'name="accent"' $X); echo "avant : $O"
regle "$(echo "$O" | sed "s/value=\"[^\"]*\"/value=\"$1\"/; s/>[^<]*</>$1</")" accent; kill $(pidof $P); sleep 1; input keyevent HOME; sleep 7
b --ei rouler 57 --ei etat 32 --ei rythme 600 --ez gros true; m 1285 00; for x in 1 2; do t 248 44; sleep 2; f; t 110 224; sleep 2; f; t 248 44; sleep 1.2; f; m 1287 "FF 20 40 FF 64 FF FF FF FF 64"; sleep .4; m 1287 "FF 20 40 FF 64 FF FF FF FF 64"; sleep 1.2; f; t 640 300; sleep 1; t 157 44; sleep 2; done
regle "$O" accent; kill $(pidof $P); sleep 1; input keyevent HOME; sleep 3; grep 'name="accent"' $X; fin
