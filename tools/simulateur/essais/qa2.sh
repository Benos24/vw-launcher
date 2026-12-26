# Performance : 0 a 100 (appui court non, appui long oui), titres, balayage qui part d'une tuile, balayage trop loin, jour / nuit et recul en plein geste
. /data/local/tmp/lib.sh; logcat -c; rm -f qa2*.png; page 1; b --ei rouler 1 --ei rythme 600 --ez gros true; t 899 676; sleep 14; b --ei rouler 50 --ei rythme 600 --ez gros true; sleep 2; s qa2a; t 480 580; sleep .5; s qa2b; input swipe 480 580 480 580 900; sleep .6; s qa2c
t 763 121; t 517 121; t 763 121; sleep 1; s qa2d; input swipe 900 580 300 580 200; sleep .8; s qa2e; input swipe 300 580 900 580 200; sleep .8; s qa2f
input swipe 900 400 300 400 500 & sleep .25; t 1092 676; wait; sleep 1; s qa2g; input swipe 300 400 900 400 500 & sleep .2; rev 1; wait; sleep .5; rev 0; sleep 1.2; s qa2h; t 1092 676; sleep .8
page 1; t 899 676; sleep 1; d 0,0,300,640,420,640,200 1,50,300,240,420,240,200; sleep 1; s qa2i; d 0,0,250,900,400,400,400 1,60,250,300,300,900,300; sleep 1; s qa2j; fin
