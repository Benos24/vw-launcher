# Conduite / Etat : appuis rapides d'un onglet a l'autre, sortie et retour, jour, apercus des reglages
. /data/local/tmp/lib.sh; logcat -c; e() { b --ei boite 65 --es octets "01 $1"; }
b --ei rouler 0; page 1; b --ei rouler 1 --ei etat 32 --ei rythme 600 --ez gros true; t 1123 44; sleep 1.5
t 763 121; t 517 121; t 763 121; t 517 121; sleep 1.6; s a_conduite; t 763 121; sleep .1; t 517 121; sleep .1; t 763 121; sleep 1.8; s b_etat
e E0; sleep .1; e 20; sleep .1; e C0; sleep 1.8; s c_alertes
t 1083 676; sleep 1.5; s d_etat_jour; t 517 121; sleep 1.8; s e_conduite_jour; t 1083 676; sleep 1
input keyevent HOME; sleep 1; set1; input swipe 760 600 760 150 300; sleep 1; s f_reglages1; input swipe 760 600 760 150 300; sleep 1; s g_reglages2; b --ei rouler 0; input keyevent HOME; fin
