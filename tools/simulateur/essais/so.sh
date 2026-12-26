. /data/local/tmp/lib.sh; logcat -c; home; F="am broadcast -a fake --ei src"; Z="am broadcast -a com.zjinnova.zlink --es phoneMode carplay_wireless --es status"
duo() { s $1a; t 1003 676; sleep 1; s $1b; input swipe 300 400 900 400 160; sleep .9; }
$F 3 >/dev/null; am broadcast -a com.tw.music.info --es musicTitle "Un titre de chanson vraiment très long pour voir" --es musicaArtist "Artiste" --es musicPath /x >/dev/null; am broadcast -a com.tw.launcher.music_progress_duration --ei msg_music_progress 65000 --ei msg_music_duration 215000 >/dev/null; sleep 1; duo so1
$F 1 >/dev/null; b --ei source 1; b --ei freq 10030 --es rds HITRADIO; sleep 1.2; duo so2; b --ei freq 9120; sleep 1.2; duo so3
$F 0 >/dev/null; b --ei source 0; $Z CONNECTED >/dev/null; $Z MAIN_AUDIO_START >/dev/null; sleep 6; am broadcast -a fausse.morceau --es titre "Zahri" --es artiste "Inkonnu" --ei duree 200000 --ei position 65000 --ei etat 1 >/dev/null; sleep 1; t 1092 676; sleep 1; duo so4; t 1092 676; sleep .6
$Z DISCONNECT >/dev/null; sleep 1; s so5a; fin
