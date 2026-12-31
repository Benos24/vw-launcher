# Volume tourne pendant le changement jour / nuit, contact coupe pendant, puis retour d'une appli, filme
. /data/local/tmp/lib.sh; logcat -c; grep -q "name=\"day\" value=\"true\"" $X && cmd uimode night no >/dev/null || cmd uimode night yes >/dev/null; am broadcast -a fausse.waze --ei retard 900 >/dev/null; home; sleep 1
screenrecord --bit-rate 16000000 --time-limit 24 nj6.mp4 & sleep 1.5
t 1092 676; cmd uimode night no >/dev/null; sleep .3; b --ei vol 14; sleep 1; s nj6_1_volume; sleep 3
t 490 44; sleep 2.5; s nj6_2_appli; input keyevent HOME; sleep 2.5; s nj6_3_retour
t 1092 676; cmd uimode night yes >/dev/null; b --ei rouler 2 --ei etat 32 --ei rythme 600; sleep 2.5; b --ei rouler 0; sleep 4; s nj6_4_aurevoir; b --ei rouler 2 --ei etat 32 --ei rythme 600; sleep 1.5; s nj6_5_moteur; wait; fin
