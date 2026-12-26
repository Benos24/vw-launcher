# Performance, gestes difficiles : fermeture interrompue par un balayage ou le bouton du haut, appuis repetes, deux doigts, glissements repris (film qa1.mp4)
. /data/local/tmp/lib.sh; logcat -c; rm -f qa1*.png; page 0; b --ei rouler 1 --ei rythme 600 --ez gros true
screenrecord --bit-rate 14000000 --time-limit 26 qa1.mp4 & sleep 1.5
t 899 676; sleep .9; t 899 676; input swipe 1000 400 300 400 90; sleep 1.2; s qa1a
page 0; t 899 676; sleep .9; t 899 676; t 1123 44; sleep 1.2; s qa1b
page 0; t 899 676; t 899 676; t 899 676; sleep 1; s qa1c
input swipe 640 420 640 385 300; sleep .8; s qa1d; input swipe 640 300 640 620 250; sleep .9; s qa1e
input swipe 900 400 830 400 300; sleep .8; s qa1f; wait
d 0,0,300,640,420,640,200 1,50,300,240,420,240,200; sleep 1; s qa1g; d 0,0,250,900,400,400,400 1,60,250,300,300,900,300; sleep 1; s qa1h
fin; grep -o 'perf_gauges">[0-9]*' $X
