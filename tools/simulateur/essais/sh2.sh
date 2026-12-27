# balayage Conduite / Etat ; part de l'accueil. bl_N : photo apres chaque geste
. /data/local/tmp/lib.sh; logcat -c
m() { input motionevent $1 $2 400; }
input keyevent HOME; sleep 1.5; b --ei rouler 1 --ei etat 32 --ei rythme 600 --ez gros true
t 248 44; sleep 1.5; s bl_1
input swipe 900 400 500 400 180; sleep 1.2; s bl_2
input swipe 400 400 800 400 180; sleep 1.2; s bl_3
m DOWN 900; m MOVE 840; m MOVE 700; m MOVE 500; sleep .5; s bl_4; m MOVE 760; m MOVE 860; m UP 860; sleep 1; s bl_5
input swipe 900 400 380 400 1500; sleep 1; s bl_6
t 517 121; sleep 1.2; s bl_7; t 763 121; sleep 1.2; s bl_8
input swipe 900 400 500 400 180; sleep 1.2; s bl_9
input swipe 300 400 800 400 180; sleep 1; input swipe 300 400 800 400 180; sleep 1.3; s bl_10
b --ei rouler 0; fin
