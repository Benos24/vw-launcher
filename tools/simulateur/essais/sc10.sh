# Rouge de nuit puis de jour : voiture recentree, Meteo et Boussole d'origine, apercus ; finit au theme par defaut
. /data/local/tmp/lib.sh
logcat -c
R() { set1; sleep 1; t 126 128; sleep 1; t 590 50; sleep 1; }
R; t 890 492; sleep 1; s a_apercu_tuiles; t 1174 153; sleep 1; s b_apercu_voiture; t 1080 418; sleep 1
home; page 1; sleep 1; s c_voiture; page 0; sleep 1.5; s d_tuiles
R; t 1058 554; sleep 1; t 1080 418; sleep 1; home; page 1; sleep 1; s e_voiture_jour; page 0; sleep 1.5; s f_tuiles_jour
R; t 555 554; sleep 1; t 1089 294; sleep 1; t 1080 418; sleep 1; home; page 1; sleep 1; s g_defaut
fin
