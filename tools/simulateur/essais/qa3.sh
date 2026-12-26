# film : ouverture, jauge changee, Off-road, retour accueil au doigt, ouverture / fermeture depuis le moniteur
. /data/local/tmp/lib.sh; logcat -c; page 0; b --ei rouler 1 --ei rythme 600 --ez gros true; sleep 1
screenrecord --bit-rate 14000000 --time-limit 14 qa3.mp4 & sleep 1.5; t 899 676; sleep 1.5; input swipe 640 420 640 200 200; sleep 1.3; t 763 121; sleep 1.3; input swipe 300 400 800 400 200; sleep 1.2; t 1123 44; sleep 1.3; t 899 676; sleep 1.2; t 899 676; wait; s qa3a; fin
