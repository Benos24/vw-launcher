# page voiture en mode clair avec une couleur ($1, nombre signé) et les alertes (ceinture, lave-glace, 6 litres) : captures u_$2 et v_$2
. /data/local/tmp/lib.sh; . /data/local/tmp/reglage.sh; logcat -c; regle "    <int name=\"accent\" value=\"$1\" />" accent
b --ei rouler 57 --ei etat 192 --ei litres 6 --ei rythme 600 --ez gros true; sleep 6; t 248 44; sleep 2; s u_$2; t 110 224; sleep 14; s v_$2; fin
