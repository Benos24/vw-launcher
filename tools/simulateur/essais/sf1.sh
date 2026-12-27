# corrections de l'essai en voiture de la 5.2 : lecteur du haut (cote $1 = true a droite / false a gauche, style $2, jour $3) avec musique a pochette large, radio a logo carre puis large ; volume de l'accueil. photos sf_$4_*
. /data/local/tmp/lib.sh; logcat -c
mets() { grep -v "name=\"$2\"" $X | sed "s#</map>#    <$1 name=\"$2\" value=\"$3\" />\n</map>#" > x.xml; cat x.xml > $X; }
kill -STOP $(pidof $P); mets boolean apps_left $1; mets int mini_style $2; mets boolean day $3; mets boolean mini_on true; kill -9 $(pidof $P); sleep 1; input keyevent HOME; sleep 5
F="am broadcast -a fake --ei src"; home; [ $1 = true ] && t 157 44 || t 1123 44; sleep 1.2
$F 3 >/dev/null; b --ei source 3; am broadcast -a com.tw.music.info --es musicTitle "'Un titre de chanson vraiment très long pour voir comment il tourne'" --es musicaArtist Artiste --es musicPath /data/local/tmp/large.mp3 >/dev/null
am broadcast -a com.tw.launcher.music_progress_duration --ei msg_music_progress 65000 --ei msg_music_duration 215000 >/dev/null; sleep 2; s sf_$4_musique; t 991 676; sleep .7; s sf_$4_vmus; t 991 676; sleep 1
$F 1 >/dev/null; b --ei source 1; b --ei freq 10030 --es rds HITRADIO; sleep 1.5; s sf_$4_radio1; b --ei freq 9120; sleep 1.5; s sf_$4_radio2; t 991 676; sleep .7; s sf_$4_vrad; t 991 676; fin
