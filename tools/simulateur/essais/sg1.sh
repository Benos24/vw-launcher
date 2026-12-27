# Glissement de la barre du haut vers le bas, puis fermeture : etat du panneau et de la barre a chaque instant
. /data/local/tmp/lib.sh
P1() { dumpsys statusbar 2>/dev/null | grep -m1 -oE 'mExpandedVisible=[a-z]*'; dumpsys window | grep -m1 mCurrentFocus | cut -c1-110; }
home; page 1; sleep 1
input swipe 700 20 700 600 400; sleep 1; s a_1s; P1
sleep 2; s b_3s; P1
input keyevent BACK; sleep 1; s c_ferme; P1
sleep 4; s d_5s; P1
home; sleep 2; s e_accueil
fin
