# plein ecran de Performance, porte ouverte, marche arriere : au retour on doit retrouver le plein ecran et la bande
. /data/local/tmp/lib.sh; logcat -c; page 0; dd() { d 0,0,50,$1,$2 0,150,50,$1,$2; }; f() { b --ei boite $1 --es octets "$2"; }
b --ei rouler 2; t 899 676; sleep 1.6; dd 640 300; sleep 2; s a_plein
f 65 "01 21"; sleep .8; s b_porte; rev 1; sleep 1.8; s c_recul; rev 0; sleep .4; s d_retour04; sleep .8; s e_retour12; sleep 1.5; s f_retour27; f 65 "01 20"; sleep 3; s g_fermee; b --ei rouler 0; fin
