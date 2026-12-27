# Tuile lecteur : couleur choisie (violet) sans rien, radio, musique, jour ; puis option « Selon la source » ; finit au theme par defaut
. /data/local/tmp/lib.sh
logcat -c; logcat -b events -c
F="am broadcast -a fake --ei src"
R() { set1; sleep 1.5; t 126 128; sleep 1; t 590 50; sleep 1; }
radio() { $F 1 >/dev/null; b --ei source 1; b --ei freq 9120; sleep 1.5; }
R; t 971 492; sleep .7; t 1080 418; sleep 1; home; page 0; sleep 1; s a_violet; radio; s b_radio
$F 3 >/dev/null; b --ei source 0; am broadcast -a com.tw.music.info --es musicTitle "Titre du morceau" --es musicaArtist "Artiste" --es musicPath /x >/dev/null; am broadcast -a com.tw.launcher.music_progress_duration --ei msg_music_progress 65000 --ei msg_music_duration 215000 >/dev/null; sleep 1.5; s c_musique
t 1092 676; sleep 1.5; s d_musique_jour; t 1092 676; sleep 1
R; t 933 50; sleep .7; t 1058 554; sleep .7; s e_option; t 1080 418; sleep 1; home; page 0; sleep 1; s f_source_musique; radio; s g_source_radio
$F 0 >/dev/null; b --ei source 0
R; t 1089 294; sleep .7; t 1080 418; sleep 1; home; page 1; sleep 1; s h_defaut
fin
