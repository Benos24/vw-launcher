. /data/local/tmp/lib.sh; logcat -c; home; am start -n $(cmd package resolve-activity --brief -c android.intent.category.LAUNCHER com.zjinnova.zlink | tail -1) >/dev/null; sleep 1.5; Z="am broadcast -a com.zjinnova.zlink --es phoneMode carplay_wireless --es status"
$Z CONNECTED >/dev/null; $Z MAIN_AUDIO_START >/dev/null; home; sleep 3; M="am broadcast -a fausse.morceau"
$M --es titre "Zahri" --es artiste "Inkonnu" --ei duree 200000 --ei position 65000 --ei etat 1 >/dev/null; sleep 1; s cp1; t 1003 676; sleep 1; s cp2
$M --es titre "Un nom de morceau beaucoup trop long pour la place" --es artiste "Autre" --ei duree 100000 --ei position 0 --ei etat 1 >/dev/null; sleep 1; s cp3; t 1092 676; sleep .8; s cp4; t 480 44; sleep 1; s cp5; t 1092 676; sleep .6
input swipe 300 400 900 400 160; sleep 1; s cp6; kill $(pidof com.zjinnova.zlink); $Z DISCONNECT >/dev/null; sleep 1.5; s cp7; fin
