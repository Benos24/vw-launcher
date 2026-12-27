# Jaune de jour, applis a gauche, lecteur Carte, valides ; puis les quatre accueils
. /data/local/tmp/lib.sh
logcat -c
sleep 1; set1; sleep 1
t 126 128; sleep 1
t 590 50; sleep 1
t 1132 492; sleep 1
t 1058 554; sleep 1
s a_jaune_jour
t 777 50; sleep 1
t 757 492; sleep 1
t 1058 554; sleep 1
s b_gauche_carte
t 1080 418; sleep 2
s c_valide
input keyevent HOME; sleep 2
s d_accueil
t 248 44; sleep 2
s e_conduite
t 899 676; sleep 2
s f_perf
t 157 44; sleep 1; page 0; sleep 2
s g_tuiles
fin
