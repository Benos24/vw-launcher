. /data/local/tmp/lib.sh; logcat -c; n() { dumpsys gfxinfo $P | grep -m1 'Total frames' | tr -dc 0-9; }
b --ei rouler 1 --ei rythme 1000 --ez gros true; page 2; t 840 125; sleep 9; s pg1; b --ei rouler 1 --ei rythme 50; sleep 5; s pg2; input swipe 480 610 480 610 1200; sleep .8; s pg3
b --ei rouler 1 --ei rythme 600; home; sleep 2; a=$(n); sleep 4; echo "images tuiles, voiture roule : $(( $(n)-a )) en 4 s"; t 1003 676; sleep 1.5; a=$(n); sleep 4; echo "page voiture : $(( $(n)-a )) en 4 s"; b --ei rouler 0; page 2; sleep 9; a=$(n); sleep 4; echo "moniteur sans voiture : $(( $(n)-a )) en 4 s"
screenrecord --bit-rate 14000000 --time-limit 9 pg.mp4 & sleep .8; home; input swipe 900 400 860 400 200; sleep .5; input swipe 900 400 500 400 90; sleep .15; input swipe 500 400 900 400 90; sleep .8; input swipe 1000 400 200 400 700; sleep .8; input swipe 1000 400 200 400 200; wait; s pg4
fin
