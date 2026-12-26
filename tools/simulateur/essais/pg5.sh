# fluidite : images en retard pendant l'ouverture, les jauges changees, Moteur / Off-road, l'accueil, Conduite / Etat
. /data/local/tmp/lib.sh; page 1; b --ei rouler 1 --ei rythme 600 --ez gros true
m() { dumpsys gfxinfo $P reset >/dev/null; "$2"; sleep .3; echo "$1 $(dumpsys gfxinfo $P | grep -E 'Total frames|Janky frames:|90th|99th' | head -4 | sed 's/.*: //' | tr '\n' ' ')"; }
o() { for i in 1 2 3 4; do t 899 676; sleep 1; done; }; g() { for i in 1 2 3 4; do input swipe 640 420 640 200 200; sleep .8; done; }
h() { for i in 1 2 3; do input swipe 900 400 300 400 200; sleep .8; input swipe 300 400 900 400 200; sleep .8; done; }; e() { for i in 1 2 3; do t 763 121; sleep .8; t 517 121; sleep .8; done; }; r() { sleep 4; }
m ouverture o; t 899 676; sleep 1; m repos r; m jauges g; m pages h; t 899 676; sleep .6; page 2; m conduite_etat e; m conduite_repos r
