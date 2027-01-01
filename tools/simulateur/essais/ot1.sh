# ombre de la pochette sur la PAGE DES TUILES : 5 retours des Reglages, deux photos chacun (pendant le retour, puis pose)
. ./lib.sh; input keyevent HOME; sleep 1; for i in 1 2; do input swipe 1000 200 300 200 200; sleep .7; done; input swipe 300 300 1000 300 200; sleep 1
for i in 1 2 3 4 5; do set1; input keyevent BACK; sleep .5; s oa$i; sleep 1.6; s ob$i; done; fin
