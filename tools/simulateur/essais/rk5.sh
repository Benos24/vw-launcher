. /data/local/tmp/lib.sh; logcat -c
# fluidite : images en retard pour chaque geste, moniteur en marche
g() { dumpsys gfxinfo $P reset >/dev/null; }
mes() { echo "$1 : $(dumpsys gfxinfo $P | grep -E "Total frames|Janky frames:|90th|99th" | head -4 | sed 's/.*: //' | tr '\n' ' ')"; }
page 0; b --ei rouler 1 --ei rythme 600 --ez gros true
g; for i in 1 2 3; do t 1123 44; sleep 1.1; done; mes "changer de page"
page 1; g; for i in 1 2; do t 640 676; sleep .8; t 640 676; sleep .8; done; mes "menu"
t 1123 44; sleep 1.3; g; for i in 1 2; do t 763 121; sleep 1; t 517 121; sleep 1; done; mes "Conduite / Etat"
g; for i in 1 2; do t 899 676; sleep 1; t 899 676; sleep 1; done; mes "ouvrir / fermer Performance"
t 899 676; sleep 1.2; g; for i in 1 2; do input swipe 900 300 300 300 250; sleep .8; input swipe 300 300 900 300 250; sleep .8; done; mes "Moteur / Off-road"; t 899 676; sleep 1
g; b --ei message 1289 --es octets "00 11 0F 0F 00 00"; b --ei message 1289 --es octets "44 75 0F 11 00 21"; sleep 2.5; mes "climatisation"; t 640 300; sleep .6
g; b --ei message 1285 --es octets "40"; sleep 1; b --ei message 1285 --es octets "00"; sleep 1.6; mes "portes"
fin; echo "memoire $(dumpsys meminfo $P | grep -m1 "TOTAL PSS" | cut -c1-40)"; b --ei rouler 0
