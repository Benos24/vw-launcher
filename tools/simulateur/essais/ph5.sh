# plein ecran de Performance : alerte de porte et retour, chrono efface par appui long, mode clair, balayage depuis Off-road
. /data/local/tmp/lib.sh; logcat -c; page 0; dd() { d 0,0,50,$1,$2 0,150,50,$1,$2; }
b --ei rouler 2; t 899 676; sleep 1.6; dd 640 330; sleep 2
b --ei boite 65 --es octets "01 21"; sleep 1.2; s ph_01porte; b --ei boite 65 --es octets "01 00"; sleep 3; s ph_02apres_porte
dd 640 330; sleep 1.2; t 1083 676; sleep 1.6; dd 640 330; sleep 1.5; s ph_03clair
d 0,0,200,900,330,500,330; sleep 1.2; s ph_04clair_offroad
d 0,0,200,400,330,900,330; sleep 1; d 0,0,200,400,330,900,330; sleep 1.2; s ph_05quitte
t 1083 676; sleep 1.5; b --ei rouler 0; grep -oE 'name="(day|mon_dial|ground)" value="[^"]*"' $X; fin
