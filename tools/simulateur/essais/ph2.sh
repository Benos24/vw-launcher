# plein ecran de Performance : double appui aller et retour, Off-road, balayage qui quitte, marche arriere, volume, touche retour
. /data/local/tmp/lib.sh; logcat -c; page 0; dd() { d 0,0,50,$1,$2 0,150,50,$1,$2; }
b --ei rouler 2 --ei etat 32 --ei rythme 600 --ez gros true
t 899 676; sleep 1.6; s ph_01page
dd 640 330; sleep 1.2; s ph_02plein
d 0,0,200,900,330,500,330; sleep 1.2; s ph_03offroad
dd 640 330; sleep 1.2; s ph_04retour_offroad
dd 640 330; sleep 1.2; d 0,0,200,400,330,800,330; sleep 1.2; s ph_05moteur
d 0,0,200,640,450,640,200; sleep 1.2; s ph_06echange
rev 1; b --ei recul 1; sleep 2.2; s ph_07recul; rev 0; b --ei recul 0; sleep 1.2; s ph_08apres
d 0,0,200,400,330,900,330; sleep 1.2; s ph_09quitte
t 899 676; sleep 1.5; dd 640 330; sleep 1; input keyevent BACK; sleep 1; s ph_10touche_retour
b --ei rouler 0; fin
