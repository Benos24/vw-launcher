# Conduite / Etat avec le style Couleurs, puis retour au style Bleu
. /data/local/tmp/lib.sh; logcat -c; M() { set1; t 913 50; sleep 1.2; t $1 540; sleep 1; input keyevent HOME; sleep 1; }
M 640; b --ei rouler 0; page 1; b --ei rouler 1 --ei etat 32 --ei rythme 600 --ez gros true; sleep 9; t 1123 44; sleep .5; s a_ouverture; sleep 1; s b_conduite; t 763 121; sleep 1.8; s c_etat; b --ei boite 65 --es octets "01 E0"; sleep .3; s d_alerte
b --ei rouler 0; M 390; page 1; t 1123 44; sleep 1.5; s e_bleu; input keyevent HOME; fin
