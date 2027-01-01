. /data/local/tmp/lib.sh; logcat -c; l() { input swipe $1 $2 $1 $2 900; sleep 1; }
t 880 327; sleep 2.5; s h1; t 222 218; sleep 2; s h2; t 640 676; sleep 1.2; l 222 218; t 860 550; sleep 1.2; s h3
grep -A3 'name="hidden"' $X; grep rename_ $X; for i in 1 2 3; do input swipe 900 360 300 360 250; sleep .8; done; s h4; fin
