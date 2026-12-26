. /data/local/tmp/lib.sh; logcat -c; m() { dumpsys meminfo $P 2>/dev/null | grep -E "TOTAL PSS|Views:|Activities" | tr -s ' '; dumpsys window windows | grep -c "Window #.*passat\|Window #.*VW"; }
home; echo avant; m; p0=$(pidof $P); cp $X avant.xml
b --ei rouler 1 --ei rythme 600 --ez gros true
f() { b --ei boite $1 --es octets "$2"; }
( for i in $(seq 1 14); do b --ei vol $((i+5)); f 33 "45 74 0$((i%9)) 0a 02"; sleep .5; f 65 "01 2$((i%8))"; sleep .4; f 34 "0$((i%5)) 03 00 05"; sleep .4; [ $((i%4)) = 0 ] && { rev 1; sleep .9; rev 0; }; sleep .8; done ) & monkey -p $P -p com.google.android.apps.maps --pct-syskeys 0 --pct-appswitch 3 --pct-majornav 0 --throttle 12 -s ${1:-7} --ignore-security-exceptions 2500 2>&1 | grep -E "Events injected|CRASH|NOT RESP|aborted"; wait
f 65 "01 20"; rev 0; b --ei rouler 0; input keyevent HOME; sleep 2; home; sleep 3; s mk_$1; echo apres; m; echo "meme processus : $p0 $(pidof $P)"; cmp -s avant.xml $X || echo "reglages changes"; fin
