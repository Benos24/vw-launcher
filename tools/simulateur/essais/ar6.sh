. /data/local/tmp/lib.sh; logcat -c; l() { input swipe $1 $2 $1 $2 900; sleep 1; }
f() { dumpsys activity activities | grep -m1 topResumed | sed 's/.*u0 //' | cut -c1-50; }
t 1070 137; sleep .1; for k in 1 2 3; do input keyevent HOME; sleep 1.5; t 640 676; sleep 1.2; for i in 1 2 3; do input swipe 900 360 300 360 250; sleep .8; done; l 736 218; f; done
input keyevent HOME; sleep 1.5; t 640 676; sleep 1.2; for i in 1 2 3; do input swipe 900 360 300 360 250; sleep .8; done; t 736 218; sleep 2; f; t 138 402; sleep 1; t 788 124; sleep 1; t 868 102; sleep 1.5; grep -A2 'name="hidden"' $X; t 1166 124; sleep 1; s h1; fin
