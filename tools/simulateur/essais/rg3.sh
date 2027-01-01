# apres « Valider » : le menu (bouton du haut et du bas), les deux boutons echanges, masquer puis quitter sans valider, couleur validee
. ./lib.sh; home; t 640 676; sleep 1.2; s n1; t 640 676; sleep .8; t 57 40; sleep 1.2; s n2
input swipe 353 200 353 200 700; sleep .8; s n3; input keyevent BACK; sleep .5; home
grep -o 'name="day" value="[a-z]*"' $X; t 157 44; sleep 2.2; s n4; grep -o 'name="day" value="[a-z]*"' $X
t 1083 676; sleep 1.2; s n5; t 1083 676; sleep 1.2; s n6
set1; t 120 328; sleep 1; t 353 280; sleep .7; t 1115 385; sleep .9; s n7      # masquer la premiere
t 120 237; sleep .8; s n8                                                        # quitter : question
t 120 40; sleep .5; input keyevent BACK; sleep .6; s n9; fin
