. /data/local/tmp/lib.sh; logcat -c; kill $(pidof $P); cp avant.xml $X; chown $(stat -c %u:%g /data/data/$P/shared_prefs) $X; input keyevent HOME; sleep 4
home; input keyevent TAB; input keyevent TAB; sleep .5; s op0; t 640 600; sleep .3; home
pr() { set1; t 128 125; sleep .4; t $1 51; sleep .5; shift; while [ $# -gt 1 ]; do t $1 $2; sleep .5; shift 2; done; input keyevent HOME; sleep 2; }
b --ei rouler 1 --ei rythme 600
pr 536 180 376; s op1; t 1003 676; sleep 1; t 1003 676; sleep 1.2; s op2
pr 910 720 250; s op3; t 1092 676; sleep 1; s op4; t 1092 676; sleep .5
pr 910 1080 250 1120 540; s op5; t 640 125; sleep 1; s op6
pr 1190 480 250 1150 250; home; s op7; t 640 676; sleep 1; s op8; t 640 676; sleep .8
pr 536 250 560; t 1003 676; sleep 1; s op9; t 1003 676; sleep 1; s opa; grep -oE '"(accent|mon_[a-z]*|h12|tile_look|bg[a-z_]*|icons?[a-z_]*|theme|mini_style)" value="[^"]*' $X; b --ei rouler 0; fin
