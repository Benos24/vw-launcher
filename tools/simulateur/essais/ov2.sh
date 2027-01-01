# bouton voiture : appuis rapides, échange avec Performance, fermeture en pleine descente, marche arrière pendant la descente
. /data/local/tmp/lib.sh; logcat -c; page 1; b --ei rouler 57 --ei etat 32 --ei rythme 600 --ez gros true; sleep 2
t 248 44; sleep .15; t 248 44; sleep 1; s o0_ferme; t 248 44; sleep .1; t 899 676; sleep 1; s o1_perf; t 248 44; sleep .2; s o2_echange; sleep 1; s o3_conduite; t 110 224; sleep 3; t 248 44; sleep 1; t 248 44; sleep 1; s o4_rouvre
t 248 44; sleep 1; t 248 44; sleep .15; rev 1; sleep 2; rev 0; sleep 2.5; s o5_apres_recul; t 248 44; sleep 1.2; dumpsys gfxinfo $P reset >/dev/null; sleep 2; dumpsys gfxinfo $P | grep "Total frames"; fin
