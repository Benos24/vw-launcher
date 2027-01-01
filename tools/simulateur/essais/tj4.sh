# logo et titre « Consommation », fenetre a deux chiffres, vitesse moyenne par 1 min 30 (« -- » avant) ; jour. tj4.sh 1 : pages ; tj4.sh 2 : apres 1 min 30 de route
. /data/local/tmp/lib.sh; logcat -c
if [ $1 = 1 ]; then home; acc ON; b --ei rouler 90 --ei rythme 386 --ez gros true; sleep 19; t 247 44; sleep 2; s tj4_1; t 600 575; sleep 1.3; s tj4_2; t 353 370; sleep 1; t 157 44; sleep 2; s tj4_3; t 157 44; sleep 1.5
t 899 676; sleep 1.5; input swipe 450 590 450 590 800; sleep 1; s tj4_4; else s tj4_5; sleep 20; s tj4_6; t 899 676; sleep 1; fi; fin
