. /data/local/tmp/lib.sh; logcat -c
r1() { am broadcast -n com.tw.service/.R1 -a fausse.radio "$@" >/dev/null; }
v() { r1 --ei vol $1 --ei haut $2 & a=$!; am broadcast -a fausse.radio --ei vol $1 >/dev/null; wait $a; }
am broadcast -a fake --ei src 0 >/dev/null; b --ei source 0; kill -9 $(pidof $P); sleep 1; input keyevent HOME; sleep 4
Z="am broadcast -a com.zjinnova.zlink --es phoneMode carplay_wireless --es status"
am start -n $(cmd package resolve-activity --brief -c android.intent.category.LAUNCHER com.zjinnova.zlink | tail -1) >/dev/null; sleep 1.5; $Z CONNECTED >/dev/null; $Z MAIN_AUDIO_START >/dev/null; sleep .5; input keyevent HOME; sleep 2
am broadcast -a fausse.morceau --es titre Zahri --es artiste Inkonnu --ei duree 200000 --ei position 65000 --ei etat 1 >/dev/null; sleep 1.5
monkey -p com.google.android.deskclock 1 >/dev/null 2>&1; sleep 2; v 12 58; sleep 1; s cg_1; sleep 3
am force-stop com.zjinnova.zlink; $Z DISCONNECT >/dev/null; input keyevent HOME; sleep 2; s cg_2
t 725 117; sleep 2.5; s cg_3; v 13 58; sleep 1; s cg_4; sleep 3; input keyevent HOME; sleep 2.5; s cg_5; fin
