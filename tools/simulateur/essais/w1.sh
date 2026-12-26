. /data/local/tmp/lib.sh; logcat -c; home; sleep 1
screenrecord --bit-rate 16000000 --time-limit 12 w1.mp4 & sleep 1.2
input swipe 890 250 890 250 800; sleep 1; t 60 650; sleep .8
input swipe 890 250 890 250 800; sleep 1; t 300 44; sleep .8
t 640 676; sleep .8; t 640 676; sleep .8; t 640 676; sleep .7; t 1003 676; sleep 1
wait; s w1a; page 0; input swipe 890 250 890 250 800; sleep .8; s w1b; rev 1; sleep .5; s w1c; rev 0; sleep 3.5; s w1d; t 1092 676; sleep 1; input swipe 400 250 400 250 800; sleep .8; s w1e; input keyevent HOME; sleep 1; input swipe 700 620 700 620 800; sleep .8; s w1f; input keyevent HOME; sleep 1; t 1092 676; sleep 1
fin
