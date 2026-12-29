# reglages, « Applis du bas » en couleur, valide, accueil, choix d'une appli, GPS plein ecran. Android retarde de 5 s un « am start » qui suit un appui sur Accueil
. /data/local/tmp/lib.sh; logcat -c
page 0; sleep 5.5; s d0; am start -n $P/.SettingsActivity >/dev/null; sleep 2.5; t 795 51; sleep 1; s d1; t 1190 556; sleep .8; s d2; t 1090 418; sleep 1.5; grep foot_metal $X
input keyevent HOME; sleep 3; s d3; input swipe 154 676 154 676 900; sleep 1.5; s d4; input keyevent BACK; sleep 1
t 725 117; sleep 3; s d5; input keyevent HOME; sleep 2.5; s d6; fin
