# plein ecran de Performance : porte deja ouverte, marche arriere, balayage pendant une alerte, Off-road
. /data/local/tmp/lib.sh; logcat -c; page 0; dd() { d 0,0,50,$1,$2 0,150,50,$1,$2; }; f() { b --ei boite $1 --es octets "$2"; }
b --ei rouler 2; t 899 676; sleep 1.6; f 65 "01 21"; sleep 8; dd 640 300; sleep 2; s ph_01entre_porte_ouverte; f 65 "01 20"; sleep 3.5
f 65 "01 21"; sleep .8; rev 1; sleep 1.8; s ph_02marche_arriere; rev 0; sleep 2.5; s ph_03apres; f 65 "01 20"; sleep 3.5
f 33 "45 74 05 0a 02"; sleep .9; s ph_04clim; dd 640 250; sleep .5; s ph_05sort_pendant_clim; sleep 6; dd 640 300; sleep 2
f 33 "45 70 05 0a 02"; sleep .9; s ph_06clim2; d 0,0,300,1000,300,200,300; sleep 1.3; s ph_07balaye; b --ei rouler 0; sleep .6; fin
