# barre du haut, en rouge, choix valides : $1 = gauche (applis a gauche), masque (lecteur masque), « gauche masque » les deux ; nuit, jour, bouton voiture ; theme par defaut a la fin
. /data/local/tmp/lib.sh; logcat -c; th() { set1; sleep 1; t 126 128; sleep .8; t 590 50; sleep .8; }
th; t 890 492; sleep .8; t 777 50; sleep .8; g=1123; v=1032
case "$*" in *masque*) t 1160 492; sleep .8;; esac; case "$*" in *gauche*) t 1058 554; sleep .8; g=157; v=248;; esac
t 1080 418; sleep 1.5; s a_reglage; home; sleep 1.5; s b_tuiles; t $g 44; sleep 1.5; s c_voiture
t $v 44; sleep 1.8; s d_etat; t 1083 676; sleep 1.2; s e_etat_jour; t $v 44; sleep 1.3; s f_voiture_jour; t 1083 676; sleep 1
th; t 1089 294; sleep .8; t 1080 418; sleep 1.5; s g_defaut; input keyevent HOME; fin
