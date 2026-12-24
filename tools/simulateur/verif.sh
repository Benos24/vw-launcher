#!/bin/bash
# Vérification moyenne, 1 à 2 minutes : bash tools/simulateur/verif.sh
# Version d'essai installée (compiler.ps1 -Faux). Résultat : quelques lignes et UNE planche à regarder.
export MSYS_NO_PATHCONV=1
S=E:/VW-Simulateur; A=$S/Sdk/platform-tools/adb.exe; N=verif_$(date +%m%d_%H%M%S); O=$S/tmp/verif/$N; T=/data/local/tmp/$N; D=$(cd "$(dirname "$0")" && pwd -W); mkdir -p $O
# Un dossier neuf à chaque essai, ici et sur le téléphone : rien n'est effacé.
{ echo "T=$T"; cat <<'FIN'
v() { am broadcast -n com.tw.service/.R1 -a fausse.radio --ei vol $1 >/dev/null & am broadcast -a fausse.radio --ei vol $1 >/dev/null; wait $!; }
d() { CLASSPATH=/data/local/tmp/doigts.jar app_process / Doigts "$@"; }
t() { input tap $1 $2; }
p() { screencap -p $T/vf_$1.png; }
film() { screenrecord --bit-rate 16000000 --time-limit 36 $T/vf.mp4 & sleep 1; }
logcat -c; input keyevent HOME; sleep 2; for i in 1 2; do input swipe 300 400 900 400 160; sleep .7; done; p 1_depart   # tout à gauche : page des tuiles
film
# pages : doigt qui hésite, puis bouton du bas appuyé vite, pendant le volume
v 9; sleep .4; d 0,0,900,1000,400,300,410,900,400,250,400; sleep .4; d 0,0,900,300,400,900,410,350,400,1000,400; v 10; t 1003 678; sleep .12; t 1003 678; sleep .5; t 1003 678; sleep .5; t 1003 678; sleep .4; t 1003 678; sleep .4; t 1003 678; sleep 1
# menu, fenêtre d'une tuile, jour / nuit, pendant le volume
v 12; t 640 678; sleep .6; v 13; t 640 678; sleep 1
v 11; t 1092 678; sleep .8; v 12; t 1092 678; sleep 1
# retour d'une appli, puis appui long aussitôt : la page ne doit pas changer
sleep 3; am start -n com.tw.radio/.A >/dev/null 2>&1; sleep 1.5; input keyevent HOME; sleep .3; input swipe 890 250 890 250 700; sleep 1; p 2_appui_long; input keyevent HOME; sleep 1
wait
# marche arrière pendant le volume
v 14; am broadcast -a fake --ei reverse 1 >/dev/null; sleep 1; p 3_marche_arriere; am broadcast -a fake --ei reverse 0 >/dev/null; sleep 4
t 1003 678; sleep 1.2; p 4_voiture; t 1003 678; sleep 1.2; p 4b_moniteur; t 1003 678; sleep 1; t 1092 678; sleep 1.5; p 5_autre_mode; t 1092 678; sleep 3
n() { dumpsys gfxinfo ma.passat.mib | grep -m1 'Total frames' | tr -dc 0-9; }
a=$(n); sleep 4; b=$(n); echo "repos $((b-a))"
echo "erreurs $(logcat -d | grep -cE 'ANR in ma.passat|Process: ma.passat')"
m=$(dumpsys meminfo ma.passat.mib); echo "fenetres $(echo "$m" | grep -oE 'ViewRootImpl: +[0-9]+' | tr -dc 0-9)"; echo "memoire $(echo "$m" | grep -oE 'TOTAL PSS: +[0-9]+' | tr -dc 0-9)"
FIN
} > $O/verif_tel.sh
$A shell mkdir -p $T
[ -f $S/tmp/doigts/doigts.jar ] && $A push $S/tmp/doigts/doigts.jar /data/local/tmp/ >/dev/null 2>&1
$A push $O/verif_tel.sh $T/ >/dev/null 2>&1; $A shell sh $T/verif_tel.sh | tr -d '\r' > $O/r.txt
for f in $($A shell "ls $T | grep ^vf" | tr -d '\r'); do $A pull $T/$f $O/ >/dev/null 2>&1; done
PYTHONPATH=$S/pylib py "$D/verif.py" $O
