# reveil de l'ecran : sans au revoir (1 a 3), puis avec au revoir a l'arret du moteur (4 a 6)
. /data/local/tmp/lib.sh; logcat -c
input keyevent HOME; sleep 5.5
input keyevent 223; sleep 2; input keyevent 224; sleep .3; for i in 1 2 3; do s bb_$i; sleep .5; done; sleep 2
b --ei rouler 2 --ei etat 32 --ei rythme 600; sleep 3; b --ei rouler 0; sleep 4
input keyevent 223; sleep 2; input keyevent 224; sleep .3; for i in 4 5 6; do s bb_$i; sleep .5; done; fin
