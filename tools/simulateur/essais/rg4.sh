# masquer, question en quittant, « Changer l'ordre » depuis le menu, puis Tuiles : Relief, valider, revenir au style d'avant
. ./lib.sh; home; t 640 676; sleep 1; input swipe 353 200 353 200 700; sleep .8; t 400 324; sleep 1.6; s q1
t 353 280; sleep .7; t 800 390; sleep .9; s q2; t 120 237; sleep .8; s q3; t 420 560; sleep .1; t 640 30; sleep .6
input keyevent BACK; sleep .8; s q4; input keyevent BACK; sleep .5; home; set1; t 480 316; sleep 1; t 1000 270; sleep .8; s q5
t 1130 660; sleep 1.2; s q6; grep -o 'name="tile_look" value="[0-9]*"' $X; t 1000 205; sleep .7; t 1130 660; sleep .9; grep -o 'name="tile_look" value="[0-9]*"' $X; t 298 47; sleep .8; s q7; fin
