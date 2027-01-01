# page des applis : icones Performance et Voiture, depuis chaque page ; captures g1 a g5
. /data/local/tmp/lib.sh; logcat -c; m() { t 640 676; sleep 1; input swipe 900 360 300 360 200; sleep .6; }
input keyevent HOME; sleep 1; b --ei rouler 57 --ei etat 192 --ei litres 6 --ei rythme 600 --ez gros true; sleep 1
m; t 565 218; sleep 1.5; s g1; m; t 736 218; sleep 1.5; s g2; m; t 736 218; sleep 1.2; t 110 224; sleep 13; s g3; m; t 565 218; sleep 1.5; s g4; t 1080 676; sleep 2.5; m; s g5; t 640 676; sleep .6; t 1080 676; sleep 2; input keyevent HOME; fin
