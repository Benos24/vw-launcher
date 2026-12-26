# page Performance : ouverte de la page voiture, jauge du milieu changee, Off-road, retour a l'accueil au doigt, tuiles. $1 = 1 : mode jour
. /data/local/tmp/lib.sh; logcat -c; rm -f pf*.png; page 1; [ "$1" = 1 ] && { t 1092 676; sleep 1; }
am broadcast -a fausse.radio --ei rouler 1 --ei rythme 600 --ez gros true >/dev/null; sleep 4
t 899 676; sleep 1.2; s pf1; input swipe 640 420 640 200 200; sleep 1.3; s pf2
input swipe 900 400 300 400 200; sleep 1.3; s pf3; input swipe 300 400 900 400 200; sleep 1.2; input swipe 300 400 900 400 200; sleep 1.2; s pf4
t 1123 44; sleep 1; s pf5; t 763 121; sleep 1; s pf6
page 0; sleep 1; t 899 676; sleep 1.2; s pf7; t 899 676; sleep 1; s pf8; [ "$1" = 1 ] && { t 1092 676; sleep 1; }; fin
