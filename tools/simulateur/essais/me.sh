. /data/local/tmp/lib.sh; logcat -c; home; t 640 676; sleep .8; input swipe 900 400 300 400 200; sleep .8; s me1; input swipe 300 400 900 400 200; sleep .6; input swipe 370 230 370 230 900; sleep .7; s me2; input keyevent HOME; sleep 1; home
acc ON; sleep 9.5; t 640 676; sleep 1; s me3; sleep 1; t 640 676; sleep 5; s me4
acc ON; sleep 10.6; rev 1; sleep 1; s me5; sleep 2; rev 0; sleep 4; s me6
b --ei rouler 1 --ei rythme 600 --ez gros true; page 2; screenrecord --bit-rate 16000000 --time-limit 6 ta.mp4 & sleep 1; t 763 121; sleep 1.3; t 899 676; sleep 1.3; t 899 676; sleep .2; t 517 121; sleep .2; t 899 676; sleep .2; t 899 676; t 763 121; wait; b --ei rouler 0; fin
