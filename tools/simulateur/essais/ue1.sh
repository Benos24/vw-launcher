# pages qui se balaient (voiture, Conduite, Etat) en roulant, puis au revoir ; $1 jour true/false
. /data/local/tmp/lib.sh; logcat -c; page 0; if ! grep -q "name=\"day\" value=\"$1\"" $X; then t 1092 676; sleep 1.5; fi
b --ei rouler 2 --ei etat 32 --ei rythme 600 --ez gros true; input swipe 900 300 300 300 160; sleep 1.2; s ue_1; t 640 676; sleep 1.6; s ue_2; t 640 676; sleep 1.6; s ue_3; t 760 130; sleep 1.5; s ue_4; page 0
b --ei rouler -1; sleep 2.5; s ue_5; b --ei rouler 2; sleep 2; s ue_6; b --ei rouler 0; fin
