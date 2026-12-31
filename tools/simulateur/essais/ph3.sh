# plein ecran de Performance : alertes, volume, appli par-dessus, touche retour, jour, appuis repetes ; $1 = 0 ou 1 (style des jauges, lu seulement)
. /data/local/tmp/lib.sh; logcat -c; page 0; dd() { d 0,0,50,$1,$2 0,150,50,$1,$2; }
b --ei rouler 2; t 899 676; sleep 1.6; s ph_01page; input keyevent BACK; sleep 1; s ph_02retour_petit
page 0; t 899 676; sleep 1.6; dd 640 330; sleep 2; b --ei boite 65 --es octets "01 21"; sleep .9; s ph_03porte; b --ei boite 65 --es octets "01 00"; sleep 2.5
b --ei vol 14; sleep .8; s ph_04volume; sleep 3.5; s ph_05apres
am start -a android.intent.action.SHOW_ALARMS >/dev/null; sleep 2; s ph_06appli; input keyevent HOME; sleep 2; s ph_07accueil
t 899 676; sleep 1.6; dd 640 330; sleep .1; dd 640 330; sleep .1; dd 640 330; sleep 1.5; s ph_08trois_fois
b --ei rouler 0; fin
