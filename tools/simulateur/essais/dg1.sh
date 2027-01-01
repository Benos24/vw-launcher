# diagnostic court : pages, menu, volume, Performance, plein ecran, recul. Photos dg_1 a dg_12
. ./lib.sh; logcat -c; n=0; f() { sleep ${1:-1.1}; n=$((n+1)); s dg_$n; }; input keyevent HOME; sleep 1; for i in 1 2; do input swipe 1000 200 300 200 200; sleep .7; done; b --ei rouler 57 --ei etat 32 --ei rythme 600 --ez gros true
input swipe 300 300 1000 300 200; f; t 1083 676; f; t 640 676; f; input keyevent BACK; sleep .6; b --ei vol 14; f .6; sleep 2.6
t 990 676; f .7; input swipe 300 44 700 44 300; f .3; sleep 3
t 899 676; f 1.6; d 0,0,50,640,330 0,150,50,640,330; f 1.5; d 0,0,50,640,330 0,150,50,640,330; sleep 1.2; t 899 676; sleep .8
t 157 44; f 1.8; t 157 44; sleep 1.5; rev 1; f 1.5; rev 0; f 2; t 248 44; f 3; t 248 44; f; fin
