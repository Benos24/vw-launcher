# ombre de la pochette : quatre retours des Reglages, page voiture affichee avant ; puis le message au-dessus de la voiture
. ./lib.sh; grep -E -o 'name="(day|tile_look|mon_tile)" value="[a-z0-9]*"' $X; home; for i in 1 2 3; do input swipe 1000 200 300 200 200; sleep .7; done; s om0
for i in 1 2 3 4; do set1; input keyevent BACK; sleep 1.8; s om$i; done
set1; t 480 251; sleep .9; t 830 548; sleep 1.2; input text X; sleep .5; s g1; input keyevent BACK; sleep .4; s g2; input keyevent BACK; sleep .5; t 660 548; sleep .8; s g3; fin
