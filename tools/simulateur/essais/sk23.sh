# page voiture : textes les plus longs (meteo « Averses de grele », -12 degres, heure sur 12 h), puis retour a la normale
. /data/local/tmp/lib.sh; . ./reglage.sh
w=$(grep -o 'name="w_code" value="[0-9]*"' $X | grep -o '[0-9]*"$' | tr -d '"')
settings put system time_12_24 12; regle '    <int name="w_code" value="96" />' w_code; input swipe 900 300 300 300 160; sleep 1.2; s sk23_1
settings put system time_12_24 24; regle "    <int name=\"w_code\" value=\"${w:-2}\" />" w_code; fin
