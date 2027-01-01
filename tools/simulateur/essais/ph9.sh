# age de la photo de la carte a l'ouverture du volume, apres chaque chemin vers les tuiles (version tracee « PHOTO »). ph9.sh 1|2
. /data/local/tmp/lib.sh; v() { log -t PHOTO "### $1"; b --ei vol $((RANDOM%9+3)); sleep 3.6; }; logcat -c; acc ON; b --ei rouler 1 --ei rythme 600 --ez gros true; home; sleep 3; v repos
if [ $1 = 1 ]; then
input swipe 1000 200 300 200 200; sleep 2; input swipe 300 400 900 400 160; sleep 3; v "retour de la page voiture au doigt"
t 1092 676; sleep .8; t 247 44; sleep 2; t 247 44; sleep 3; v "retour de Conduite"
am start -n com.google.android.deskclock/com.android.deskclock.DeskClock >/dev/null; sleep 3; input keyevent HOME; sleep 4; v "retour d une appli"
t 400 300; sleep 4; v "appui sur la carte"; t 1060 330; sleep 3; v "bouton de la tuile"
t 1092 676; sleep 3; v "bouton volume ou Performance"; home; sleep 2; v "accueil"
else
t 157 44; sleep 5; v "clair"; t 157 44; sleep 5; v "sombre"
rev 1; sleep 3; rev 0; sleep 4; v "recul"
b --ei message 1285 --es octets "40"; sleep 2; b --ei message 1285 --es octets "00"; sleep 4; v "porte"
b --ei message 1289 --es octets "40 54 15 15 00 00"; sleep 1; b --ei message 1289 --es octets "40 94 15 15 00 00"; sleep 9; v "clim"
t 640 676; sleep 1.5; t 640 676; sleep 3; v "menu"
fi
logcat -d -s PHOTO | cut -c32-230 | uniq -c -s 20 | grep -vE "prise true" | tail -60; home; fin
