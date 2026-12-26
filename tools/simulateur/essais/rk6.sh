. /data/local/tmp/lib.sh; logcat -c
# film : changements de page, Performance, sortie d'appli vers les tuiles
page 0; b --ei rouler 1 --ei rythme 600 --ez gros true; sleep 1
screenrecord --bit-rate 16000000 --time-limit 9 rk6.mp4 & sleep 1.2; t 1123 44; sleep 1.5; t 1123 44; sleep 1.5; t 899 676; sleep 1.5; t 899 676; wait
b --ei rouler 0; fin
