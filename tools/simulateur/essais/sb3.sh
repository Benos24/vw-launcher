# bouton voiture depuis chaque endroit : Performance ouverte, menu ouvert, tuiles ; second appui = retour
. /data/local/tmp/lib.sh; logcat -c; page 1; sleep 1; t 899 676; sleep 2; s a_perf; t 1032 44; sleep 2; s b_perf_vers_etat; t 1032 44; sleep 2; s c_retour
t 1216 44; sleep 1.5; s d_menu; t 1032 44; sleep 2; s e_menu_vers_etat; page 0; sleep 2; t 1032 44; sleep 2; s f_tuiles_vers_etat; t 1032 44; sleep 3; s g_retour_tuiles
t 1032 44; sleep .15; t 1032 44; sleep .15; t 1032 44; sleep 2.5; s h_trois_appuis; fin
