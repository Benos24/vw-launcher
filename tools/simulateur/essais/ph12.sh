# volume juste apres un changement de morceau, un retour de page, un retour d'appli : bonne chanson et bonne carte dans l'image figee. ph12.sh (version tracee pour les ages)
. /data/local/tmp/lib.sh; logcat -c; v() { log -t PHOTO "### $1"; b --ei vol $((RANDOM%9+3)); sleep .5; s ph12_$1; sleep 3.2; }; home
am start -n $(cmd package resolve-activity --brief -c android.intent.category.LAUNCHER com.zjinnova.zlink | tail -1) >/dev/null; sleep 1.5; Z="am broadcast -a com.zjinnova.zlink --es phoneMode carplay_wireless --es status"; M="am broadcast -a fausse.morceau --es album a --ei position 0 --ei etat 1 --ei duree 200000"
$Z CONNECTED >/dev/null; $Z MAIN_AUDIO_START >/dev/null; home; sleep 2
$M --es titre "Un" --es artiste "A" >/dev/null; sleep 3; $M --es titre "Deux" --es artiste "B" >/dev/null; sleep .1; v 1_tout_de_suite
$M --es titre "Trois" --es artiste "C" >/dev/null; sleep 1; v 2_une_seconde
input swipe 1000 200 300 200 200; sleep 1.5; $M --es titre "Quatre" --es artiste "D" >/dev/null; sleep 1; input swipe 300 400 900 400 160; sleep 1; v 3_page_voiture
am start -n com.google.android.deskclock/com.android.deskclock.DeskClock >/dev/null; sleep 2; $M --es titre "Cinq" --es artiste "E" >/dev/null; sleep 1; input keyevent HOME; sleep 2; v 4_appli
logcat -d -s PHOTO | grep -E "###|==" | cut -c32-130; am force-stop com.zjinnova.zlink; $Z DISCONNECT >/dev/null; home; fin
