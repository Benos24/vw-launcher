# apercu des reglages (jauges), puis fluidite de l'ouverture depuis la page voiture, et du changement de page pour comparer
. /data/local/tmp/lib.sh; logcat -c; rm -f pv*.png; page 1; b --ei rouler 1 --ei rythme 600 --ez gros true
m() { dumpsys gfxinfo $P reset >/dev/null; "$2"; sleep .3; echo "$1 $(dumpsys gfxinfo $P | grep -E 'Total frames|Janky frames:|90th|99th' | head -4 | sed 's/.*: //' | tr '\n' ' ')"; }
o() { for i in 1 2 3 4; do t 899 676; sleep 1; done; }; c() { for i in 1 2 3; do input swipe 900 400 300 400 200; sleep .8; input swipe 300 400 900 400 200; sleep .8; done; }
m ouverture o; m accueil c; m ouverture o
set1; t 128 125; sleep .5; t 908 51; sleep 1.5; s pv1; t 880 480; sleep 1.5; s pv2; input keyevent HOME; sleep 2; fin
