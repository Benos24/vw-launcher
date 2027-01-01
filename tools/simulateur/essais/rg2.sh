# Applis : deplacer au doigt. Radio (1) vers la 9e place, puis defilement vers la page 2, masquer, valider, puis le menu lui-meme
. ./lib.sh; cp $X avant_rg.xml; home; set1; t 120 328; sleep 1.2; s k0
m() { input motionevent $1 $2 $3; }
m DOWN 353 830; m UP 353 830
m DOWN 353 400 ; sleep .1; m UP 353 400; sleep .8; s k1; t 1100 30; sleep .8     # simple appui : la fenetre
m DOWN 353 280; sleep .5; for p in "420 300" "520 340" "600 380" "680 410" "700 420"; do m MOVE $p; done; sleep .3; s k2; m UP 700 420; sleep .6; s k3
m DOWN 520 280; sleep .5; m MOVE 540 400; m MOVE 545 590; sleep 1.2; m MOVE 548 560; sleep .1; m MOVE 548 520; sleep .4; s k4; m UP 548 520; sleep .6; s k5
grep -o 'name="order">[^<]*' $X | cut -c1-120; echo "--- valider"; t 1130 660; sleep 1.5; s k6; grep -o 'name="order">[^<]*' $X | cut -c1-400; fin
