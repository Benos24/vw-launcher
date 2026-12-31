# plein ecran de Performance : tout ce qui surgit va dans la barre du bas ; $1 = c pour clair
. /data/local/tmp/lib.sh; logcat -c; page 0; dd() { d 0,0,50,$1,$2 0,150,50,$1,$2; }; f() { b --ei boite $1 --es octets "$2"; }
[ "$1" = c ] && { t 1083 676; sleep 1.2; }
b --ei rouler 2; t 899 676; sleep 1.6; dd 640 300; sleep 2.2; s ph_01tuiles
f 65 "01 21"; sleep 1; s ph_02porte; f 65 "01 2f"; sleep 1; s ph_03portes; f 65 "01 20"; sleep .5; s ph_04fermee; sleep 2
f 34 "05 04 01 03"; sleep 1; s ph_05radar; sleep 3.5
f 33 "45 74 05 0a 02"; sleep 1.1; s ph_06clim; b --ei vol 14; sleep .8; s ph_07volume_sur_clim; sleep 7.5; s ph_08fini
dd 640 300; sleep 1.5; f 65 "01 21"; sleep 1; s ph_09porte_page_normale; f 65 "01 20"; sleep 2.5; b --ei vol 9; sleep .8; s ph_10volume_page_normale; sleep 3
[ "$1" = c ] && t 1083 676; b --ei rouler 0; sleep .6; fin
