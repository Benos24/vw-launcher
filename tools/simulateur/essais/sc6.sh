# Applis masquees : masquer deux applis, fenetre, en remettre une, tout remettre ; puis theme par defaut
. /data/local/tmp/lib.sh
logcat -c
set1; sleep 1
t 126 402; sleep 1; t 1070 50; sleep 1
t 370 240; sleep 1.5; t 370 240; sleep 1.5; s a_deux_masquees
t 740 124; sleep 1.5; s b_fenetre
t 180 250; sleep 1.5; s c_une_remise
input keyevent BACK; sleep 1; s d_retour
t 740 124; sleep 1.5; s e_fenetre
t 126 128; sleep 1; s f_affichage
fin
