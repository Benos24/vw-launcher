# titres CarPlay dans la tuile, court puis long : $1 nom
. /data/local/tmp/lib.sh; logcat -c
Z="am broadcast -a com.zjinnova.zlink --es phoneMode carplay_wireless --es status"
m() { am broadcast -a fausse.morceau --es titre "$1" --es artiste "$2" --ei duree 200000 --ei position 65000 --ei etat 1; sleep 1.5; }
am broadcast -a fake --ei src 0 >/dev/null; b --ei source 0
am start -n $(cmd package resolve-activity --brief -c android.intent.category.LAUNCHER com.zjinnova.zlink | tail -1) >/dev/null; sleep 1.5; $Z CONNECTED >/dev/null; $Z MAIN_AUDIO_START >/dev/null; sleep .5; input keyevent HOME; sleep 2; input swipe 300 300 900 300 160; sleep .8; input swipe 300 300 900 300 160; sleep .8
m Zahri Inkonnu; s sk4_$1_1; m "'Un nom de morceau beaucoup trop long'" "'Un autre artiste'"; s sk4_$1_2; am force-stop com.zjinnova.zlink; $Z DISCONNECT >/dev/null; set1; s sk4_$1_3; input keyevent HOME; fin
