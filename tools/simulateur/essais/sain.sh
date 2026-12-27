# etat du simulateur : temps de reponse, image juste. "sain.sh ref" prend l'image de reference (page voiture, nuit, simulateur frais)
. "$(dirname "$0")/commun.sh"; cd "$O"
# vrais numeros des applis (taches.sh, lance par apres.sh) : arretes, la carte ne revient dans sa tuile qu'apres 3 s et l'essai ne vaut rien
[ "$(timeout 8 $A shell 'echo $(( $(date +%s) - $(stat -c %Y /data/local/tmp/taches.txt) < 15 ))' | tr -d '\r')" = 1 ] || { echo "MALADE : taches.sh arrete, lancer apres.sh"; exit 1; }
$A shell "dumpsys accessibility" | grep "Bound services" | grep -q "VW Launcher" || { echo "MALADE : service VW Launcher coupe (am force-stop le coupe), le remettre"; exit 1; }
timeout 20 $A shell '. /data/local/tmp/lib.sh; b --ei rouler 1 --ei etat 32; sleep .3; b --ei rouler 0; b --ei boite 65 --es octets "01 20"; for k in AIR_POPUP_WINDOW SYSTEM_DOOR2 SYSTEM_FRONT_FRADAR; do settings delete system $k >/dev/null; done; page 1; if grep -q "name=\"day\" value=\"true\"" $X; then t 1092 676; sleep 1.2; echo "(remis en mode nuit)"; fi; sleep .6' || { echo "MALADE : ne repond plus"; exit 1; }
a=$(date +%s%N); timeout 8 $A exec-out screencap > sain.raw; m=$(( ($(date +%s%N)-a)/1000000 ))
[ "$1" = ref ] && { cp sain.raw ref.raw; echo "reference prise, $m ms"; exit; }
[ -f ref.raw ] || { echo "pas de reference : sain.sh ref"; exit 1; }
r=$(perl "$E/cmp.pl" ref.raw sain.raw) && [ $m -lt 2500 ] && echo "SAIN : $r, $m ms" || { echo "MALADE : $r, $m ms"; exit 1; }
