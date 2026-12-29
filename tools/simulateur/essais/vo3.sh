# reserve : 8 litres alerte, 9 litres rien, sur le moniteur (un niveau compte apres 20 s) ; depart sur l'accueil
. /data/local/tmp/lib.sh; logcat -c
acc ON; b --ei rouler 2 --ei rythme 600 --ei etat 32 --ei litres 8; sleep 1; t 248 44; sleep 2; input swipe 900 300 300 300 160; sleep 20; s vr_1
b --ei rouler 2 --ei rythme 600 --ei etat 32 --ei litres 9; sleep 22; s vr_2
b --ei rouler 0; fin
