# volume dans une autre appli : le chiffre est le bon a chaque ouverture (la carte attend vide), muet, changement pendant qu'il est ouvert, retour a l'accueil
. /data/local/tmp/lib.sh; logcat -c
am start -n com.google.android.deskclock/com.android.deskclock.DeskClock >/dev/null 2>&1; sleep 2
b --ei vol 7; sleep .4; s vh2_1_sept; sleep 3.4; s vh2_2_ferme; b --ei vol 21; sleep .4; s vh2_3_vingtetun; b --ei vol 22; sleep .3; s vh2_4_vingtdeux; b --ei vol -2147483626; sleep .3; s vh2_5_muet; sleep 3.4
b --ei vol 12; sleep .3; input keyevent HOME; sleep 1; s vh2_6_accueil; sleep 3; s vh2_7_accueil_apres; fin
