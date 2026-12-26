# Off-road avec un vrai trajet du GPS (gps.sh a cote), puis reglages du moniteur et style Sport, nuit et jour
. /data/local/tmp/lib.sh; logcat -c; rm -f pz*.png; page 1; b --ei rouler 50 --ei rythme 600 --ez gros true; t 899 676; sleep 1; t 763 121; sleep 22; s pz1; t 1092 676; sleep 1.2; s pz2; t 517 121; sleep 1.2; s pz3
set1; t 128 125; sleep .5; t 750 51; sleep 1.2; s pz4; t 1100 480; sleep 1; t 1092 676; s pz5; input keyevent HOME; sleep 2.5; t 899 676; sleep 1.5; s pz6; t 763 121; sleep 1.2; s pz7; t 1092 676; sleep 1.2; s pz8; fin
