# meme ouverture, mais l'appli est fermee (demarrage a froid) : duree de l'ecran d'attente d'Android sous notre barre
. ./lib.sh; logcat -c; b --ei source 1; am broadcast -a fake --ei src 1 >/dev/null; b --ei freq 9750; input keyevent HOME; sleep 1; input swipe 300 300 900 300 160; sleep 1; am force-stop com.tw.radio; sleep 6; dumpsys window | grep mCurrentFocus
screenrecord --time-limit 7 --bit-rate 8000000 dg7.mp4 & F=$!; sleep 1.5; t 1100 232; wait $F; logcat -d | grep -E "Displayed com.tw.radio|START u0.*tw.radio" | tail -4 | cut -c1-200
input keyevent HOME; sleep 2; am broadcast -a fake --ei src 0 >/dev/null; b --ei source 0; am force-stop com.navimods.radio; fin
