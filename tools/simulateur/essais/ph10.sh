# plein ecran de Performance : marche arriere avec une porte ouverte, sortir pendant une alerte, balayage vers la droite
. /data/local/tmp/lib.sh; logcat -c; page 0; dd() { d 0,0,50,$1,$2 0,150,50,$1,$2; }; f() { b --ei boite $1 --es octets "$2"; }
b --ei rouler 2; t 899 676; sleep 1.6; dd 640 300; sleep 2
f 65 "01 21"; sleep .8; rev 1; sleep 1.8; s ph_01marche_arriere; rev 0; sleep 2.5; s ph_02apres; f 65 "01 20"; sleep 3
f 33 "45 74 05 0a 02"; sleep .8; dd 640 250; sleep .6; s ph_03sort_pendant_clim; sleep 5; dd 640 300; sleep 1.8
d 0,0,300,300,300,1100,300; sleep 1.3; s ph_04balaye_droite; b --ei rouler 0; sleep .5; fin
