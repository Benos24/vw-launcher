# maquette Conduite / Etat : arrivee sur Conduite en roulant (passages de vitesse), onglet Etat, puis ceinture, lave-glace, frein a main
. /data/local/tmp/lib.sh; logcat -c; F=/data/local/tmp; e() { b --ei boite 65 --es octets "01 $1"; }; R() { b --ei rouler 1 --ei etat 32 --ei rythme 600 --ez gros true; }
page 2; R; t 517 121; sleep 2; page 1; R; sleep 7
command screenrecord --time-limit 24 --bit-rate 14000000 $F/rp1.mp4 & sleep 1.2
t 1123 44; sleep 9; t 763 121; sleep 2.5; e A0; sleep 2.6; e 20; sleep 1.6; e 60; sleep 2.6; e 00; wait; b --ei rouler 0; fin
