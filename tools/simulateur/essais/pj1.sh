# bouton des applis par-dessus Performance ; bouton du haut : toujours par la page voiture
. /data/local/tmp/lib.sh; logcat -c; rm -f pj*.png; b --ei rouler 1 --ei rythme 600 --ez gros true; page 0; t 899 676; sleep 1.2; t 640 676; sleep 1; s pja; t 640 676; sleep .8; s pjb
t 1123 44; sleep .13; s pjc; sleep 1; s pjd; for k in e f g h; do t 1123 44; sleep .9; s pj$k; done
page 0; t 1123 44; sleep .9; s pji; t 1123 44; sleep .9; t 899 676; sleep 1; t 1123 44; sleep 1; s pjj
t 899 676; t 1123 44; t 899 676; t 1123 44; t 899 676; sleep 1.2; s pjk; t 640 676; sleep .8; t 640 676; sleep .6; input keyevent HOME; sleep 1; s pjl; fin
