# « Au revoir » comme sur le film du 31 decembre 2026. wb1.sh 1 : cle a un cran 20 s, puis retiree (la clim dit un dernier mot), noir, rallumage | 2 : ferme au doigt, revient a la cle retiree | 3 : noir sans que rien ne soit dit, rallumage
. /data/local/tmp/lib.sh; logcat -c; roule() { b --ei rouler $1 --ei etat 32 --ei rythme 600 --ez gros true; }
clim() { b --ei message 1289 --es octets "$1"; }
input keyevent HOME; sleep 1; acc ON; clim "40 90 11 11 00 00"; roule 2; sleep 3; s wb$1_1_route
roule 0; sleep 5; s wb$1_2_cran5s
if [ $1 = 2 ]; then t 640 380; sleep 1; s wb$1_3_doigt; else sleep 9; s wb$1_3_cran14s; sleep 6; s wb$1_4_cran20s; fi
if [ $1 != 3 ]; then clim "00 10 11 11 00 00"; sleep .3; clim "00 11 11 11 00 00"; sleep .8; s wb$1_5_cle_retiree; sleep 1; s wb$1_6_cle_retiree2; acc OFF; sleep 1.6; s wb$1_7_noir; sleep 2; acc ON; fi
roule 2; sleep .5; s wb$1_8_contact; sleep 2; s wb$1_9_contact2; fin
