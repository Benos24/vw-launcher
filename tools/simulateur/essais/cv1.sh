# pochette CarPlay : tuile, lecteur du haut, volume, changement de morceau, meme album, fichier a cote, depart du telephone. cv1.sh
. /data/local/tmp/lib.sh; logcat -c; am broadcast -a com.unisound.intent.action.ACC_ON >/dev/null; home
am start -n $(cmd package resolve-activity --brief -c android.intent.category.LAUNCHER com.zjinnova.zlink | tail -1) >/dev/null; sleep 1.5; Z="am broadcast -a com.zjinnova.zlink --es phoneMode carplay_wireless --es status"; M="am broadcast -a fausse.morceau"
$Z CONNECTED >/dev/null; $Z MAIN_AUDIO_START >/dev/null; sleep 4; home; sleep 2
$M --es titre "BLUE LOVE" --es artiste "Artiste un" --es album "Disque un" --ei duree 200000 --ei position 65000 --ei etat 1 >/dev/null; sleep 1; s cv1_1_sans
$M --es image /data/data/com.zjinnova.zlink/files/p1.jpg >/dev/null; sleep 1; s cv1_2_tuile; b --ei vol 14; sleep 1; s cv1_3_volume; sleep 3
$M --es titre "Deuxieme du disque" --es artiste "Artiste un" --es album "Disque un" --ei position 0 >/dev/null; sleep 1; s cv1_4_meme_disque; sleep 1
$M --es titre "Autre chanson" --es artiste "Artiste deux" --es album "Disque deux" --ei position 0 >/dev/null; sleep 1; s cv1_5_autre_sans
cp /sdcard/p2.jpg /sdcard/cp.jpg; touch /sdcard/cp.jpg; $Z REFRESH_JEPG >/dev/null; sleep 2; s cv1_6_fichier
input swipe 1000 200 300 200 200; sleep 1.5; s cv1_7_haut; b --ei vol 9; sleep 1; s cv1_8_haut_volume; sleep 3
am force-stop com.zjinnova.zlink; $Z DISCONNECT >/dev/null; sleep 1.5; s cv1_9_parti; logcat -d | grep "W VW" | tail -3; fin
