# images dessinees pendant 3 s dans chaque situation (0 = rien ne travaille pour rien) puis fluidite des gestes de Performance
. /data/local/tmp/lib.sh; logcat -c; G() { dumpsys gfxinfo $P reset >/dev/null; }; V() { dumpsys gfxinfo $P | awk -v n="$1" '/Total frames/{t=$4}/Janky frames:/{j=$4}/90th gpu/{next}/90th/{q=$3}END{print n" : "t" images, en retard "j", 90e "q}'; }
b --ei rouler 50 --ei rythme 600 --ez gros true
page 1; G; sleep 3; V "page voiture"; page 0; G; sleep 3; V "tuiles"; page 2; G; sleep 3; V "Conduite"; t 899 676; sleep 1; G; sleep 3; V "Performance"
rev 1; sleep 1; G; sleep 3; V "marche arriere"; rev 0; sleep 1; am start -n com.google.android.deskclock/com.android.deskclock.DeskClock >/dev/null 2>&1; sleep 2; G; sleep 3; V "autre appli"
page 1; b --ei rouler 0; t 899 676; sleep 9; G; sleep 3; V "Performance, voiture muette"; b --ei rouler 1 --ei rythme 600 --ez gros true
G; for i in 1 2 3; do input swipe 640 420 640 200 200; sleep .7; input swipe 900 400 300 400 200; sleep .7; input swipe 300 400 900 400 200; sleep .7; done; V "gestes"
G; for i in 1 2 3 4; do t 899 676; sleep .9; done; V "ouvrir / fermer"; page 1; G; for i in 1 2 3; do input swipe 900 400 300 400 200; sleep .6; input swipe 300 400 900 400 200; sleep .6; done; V "pages d'accueil"; fin
