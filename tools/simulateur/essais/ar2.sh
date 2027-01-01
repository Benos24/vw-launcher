. /data/local/tmp/lib.sh; logcat -c; m() { t 640 676; sleep 1.2; for i in 1 2 3; do input swipe 900 360 300 360 250; sleep .8; done; }; l() { input swipe $1 $2 $1 $2 900; sleep 1; }
input keyevent HOME; sleep 2; grep -c 'name="order"' $X; m; l 736 218; s h1; t 427 435; sleep 1; t 640 676; sleep 1; t 640 676; sleep 1.4; s h2
l 222 218; s h3; t 427 550; sleep 1; input keyevent 123; for i in 1 2 3 4 5 6 7 8; do input keyevent 67; done; input text MaCC; sleep .5; s h4; grep 'name="order"' $X | cut -c1-120; fin
