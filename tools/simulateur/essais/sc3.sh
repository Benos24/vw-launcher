# Autres pages des Reglages, applis masquees, choix non valides, Theme par defaut
. /data/local/tmp/lib.sh
logcat -c
sleep 1; set1; sleep 1
t 126 220; sleep 1; s a_accueil
t 126 311; sleep 1; s b_navigation
t 126 402; sleep 1; s c_applis
t 126 493; sleep 1; s d_autorisations
t 126 584; sleep 1; s e_systeme
t 1180 50; sleep 1; s f_avance
t 126 128; sleep 1; t 590 50; sleep 1
t 890 492; sleep 1; t 126 402; sleep 1; s g_quitter
input keyevent BACK; sleep 1; s h_brouillon_garde
t 1089 294; sleep 1; s i_defaut
t 1080 418; sleep 2; s j_defaut_valide
fin
