# Lecteur du haut en rouge : morceau, radio, CarPlay ; la barre garde la couleur du theme, la tuile celle de la source ; theme par defaut a la fin
. /data/local/tmp/lib.sh
logcat -c
F="am broadcast -a fake --ei src"; Z="am broadcast -a com.zjinnova.zlink --es phoneMode carplay_wireless --es status"
set1; sleep 1
t 126 128; sleep 1; t 590 50; sleep 1; t 890 492; sleep 1; t 1080 418; sleep 1; home; page 1
$F 3 >/dev/null; am broadcast -a com.tw.music.info --es musicTitle "Un titre de chanson vraiment long pour voir" --es musicaArtist "Artiste" --es musicPath /x >/dev/null; am broadcast -a com.tw.launcher.music_progress_duration --ei msg_music_progress 65000 --ei msg_music_duration 215000 >/dev/null; sleep 1.5; s a_morceau
$F 1 >/dev/null; b --ei source 1; b --ei freq 10030 --es rds HITRADIO; sleep 1.5; s b_radio
b --ei freq 9120; sleep 1.5; s c_radio2
page 0; sleep 1.5; s d_radio_tuiles; page 1
$F 0 >/dev/null; b --ei source 0; $Z CONNECTED >/dev/null; $Z MAIN_AUDIO_START >/dev/null; sleep 6; am broadcast -a fausse.morceau --es titre "Zahri" --es artiste "Inkonnu" --ei duree 200000 --ei position 65000 --ei etat 1 >/dev/null; sleep 1.5; s e_carplay
page 0; sleep 1.5; s f_carplay_tuiles; $Z DISCONNECT >/dev/null
set1; sleep 1; t 126 128; sleep 1; t 590 50; sleep 1; t 1089 294; sleep 1; t 1080 418; sleep 1.5; s g_defaut
fin
