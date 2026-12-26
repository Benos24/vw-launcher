# reglages du moniteur, style Sport nuit et jour, jauges en mouvement
. /data/local/tmp/lib.sh; logcat -c; rm -f py*.png; home; b --ei rouler 1 --ei rythme 600 --ez gros true; set1; t 128 125; sleep .5; t 908 51; sleep 1.5; s py1; t 1130 480; sleep 1.5; s py2; input keyevent HOME; sleep 2.5; page 1; t 899 676; sleep 1.5; s py3
input swipe 640 420 640 340 1500 & sleep 1; s py4; wait; sleep 1; input swipe 235 200 235 420 200; sleep 1.2; s py5; input swipe 900 400 300 400 200; sleep 1.2; s py6; t 1092 676; sleep 1.2; s py7; t 517 121; sleep 1.2; s py8; t 1092 676; sleep .6; fin
