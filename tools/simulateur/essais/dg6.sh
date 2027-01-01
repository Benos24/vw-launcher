# ouvrir NavRadio en touchant sa tuile : combien de temps l'ecran d'attente d'Android et notre barre du haut restent. Une photo par demi-seconde
. ./lib.sh; logcat -c; b --ei source 1; am broadcast -a fake --ei src 1 >/dev/null; b --ei freq 9750; am start -n com.navimods.radio/.A >/dev/null 2>&1; sleep 2; input keyevent HOME; sleep 2; input swipe 300 300 900 300 160; sleep 7
t 1100 232; for i in 1 2 3 4 5 6 7 8; do s dl_$i; sleep .3; done; dumpsys window | grep mCurrentFocus; logcat -d | grep -E "Displayed com.navimods|START u0.*navimods" | tail -4 | cut -c1-200
input keyevent HOME; sleep 7; t 1100 680; sleep .1; fin
