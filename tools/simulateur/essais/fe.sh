. /data/local/tmp/lib.sh; logcat -c; f() { b --ei boite $1 --es octets "$2"; }
home; b --ei rouler 1 --ei etat 33 --ei rythme 600 --ez gros true; sleep 1.5; s fe1_porte; acc OFF; sleep 1; b --ei rouler 0; sleep 6
b --ei rouler 0 --ei etat 32; acc ON; sleep 1; s fe2_remis; b --ei rouler 1 --ei etat 32 --ei rythme 600; sleep 1.5; s fe3_fermee; b --ei rouler 0
sleep 6; f 65 "01 21"; sleep 1; t 1200 300; sleep .8; s fe4_doigt; acc OFF; sleep 1; acc ON; b --ei rouler 1 --ei etat 33 --ei rythme 600; sleep 2; s fe5_vraie; f 65 "01 20"; sleep 1.6; s fe6_fin; b --ei rouler 0; fin
