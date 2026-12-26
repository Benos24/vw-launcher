. /data/local/tmp/lib.sh; logcat -c; v() { am broadcast -n com.tw.service/.R1 -a fausse.radio --ei vol $1 >/dev/null & b --ei vol $1; }
home; screenrecord --bit-rate 16000000 --time-limit 19 vo.mp4 & sleep 1
v 9; sleep .6; d 0,0,350,400,44,900,44; sleep .3; t 1218 44; sleep .4; t 560 44; sleep .5; s vo1; t 560 44; sleep 3
v 12; t 1003 676; sleep .5; v 13; t 1003 676; sleep .5; d 0,0,300,900,44,200,44 1,100,300,400,400,900,400; sleep .5; s vo2; sleep 2.6
page 0; v 5; sleep .4; t 640 676; sleep .6; v 6; sleep .4; t 1092 676; sleep .8; s vo3; t 1092 676; sleep .3; t 640 676; sleep .3; v 7; sleep .3; rev 1; sleep .7; s vo4; rev 0; sleep 3; s vo5; wait
b --ei retard 1500; v 20; sleep .5; d 0,0,300,900,44,500,44; sleep .4; s vo6; sleep 1.7; s vo7; b --ei retard 40; sleep 2; s vo8; fin
