# netteté : captures exactes (PNG) de chaque page 3D
. /data/local/tmp/lib.sh; m() { b --ei message $1 --es octets "$2"; }; input keyevent HOME; sleep 1; b --ei rouler 57 --ei etat 32 --ei rythme 600 --ez gros true; m 1285 "00"; sleep 3
t 248 44; sleep 5; s n_conduite; t 110 224; sleep 9; s n_etat; t 110 308; sleep 5; s n_moteur; t 1108 572; sleep 3.5; s n_options; t 248 44; sleep 1
m 1289 "40 54 0B 19 00 00"; sleep 7; s n_milieu; m 1289 "40 34 0B 19 00 00"; sleep 2.4; s n_pieds; sleep 6; m 1289 "40 34 0B 19 00 30"; sleep 2.4; s n_siege; sleep 9; m 1285 "40"; sleep 3; s n_porte; m 1285 "00"; sleep 5; fin
