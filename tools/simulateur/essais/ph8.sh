# plein ecran de Performance : toucher la barre du bas et cas melanges
. /data/local/tmp/lib.sh; logcat -c; page 0; dd() { d 0,0,50,$1,$2 0,150,50,$1,$2; }; f() { b --ei boite $1 --es octets "$2"; }
b --ei rouler 2; t 899 676; sleep 1.6; dd 640 300; sleep 2
b --ei vol 14; sleep .8; t 1190 628; sleep .5; s ph_01plus_15; d 0,0,500,300,628,600,628; sleep .4; s ph_02glisse; sleep 5
f 34 "05 04 01 03"; sleep .8; t 1060 628; sleep .9; s ph_03radar_ferme; f 34 "00 00 00 00"; sleep 2
f 65 "01 21"; sleep .8; b --ei vol 10; sleep .8; s ph_04volume_sur_porte; sleep 4.2; s ph_05volume_parti
dd 640 300; sleep 1.6; s ph_06sorti_porte_ouverte; f 65 "01 20"; sleep 3; f 65 "01 21"; sleep 5; dd 640 300; sleep 1.8; s ph_07entre_porte_ouverte
f 65 "01 20"; sleep 3; rev 1; sleep 1.6; s ph_08marche_arriere; rev 0; sleep 2.2; s ph_09apres_marche_arriere
f 33 "45 74 05 0a 02"; sleep .9; d 0,0,300,1000,300,200,300; sleep 1.3; s ph_10balaye_pendant_clim; b --ei rouler 0; sleep .6; fin
