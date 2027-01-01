# audit de fluidite : images de chaque animation, lues par au1.py. au1.sh 1|2 [charge] : charge = processeur occupe, pour trouver les plus lourdes
. /data/local/tmp/lib.sh; logcat -c; b --ei rouler 57 --ei etat 32 --ei rythme 600 --ez gros true; b --ei message 1285 --es octets "00"; home
K=""; [ -z "$2" ] || for i in 1 2 3 4; do (while :; do :; done) & K="$K $!"; done
m() { dumpsys gfxinfo $P reset >/dev/null; eval "$2"; sleep ${3:-1}; echo "== $1"; dumpsys gfxinfo $P framestats | grep -E '^Flags|^[0-9]+,'; sleep .7; }
w() { b --ei message $1 --es octets "'$2'"; }
if [ $1 = 1 ]; then sleep 1
m vers_voiture "input swipe 1000 200 300 200 160"; m vers_tuiles "input swipe 300 400 900 400 160"; input swipe 1000 200 300 200 160; sleep 1
m conduite "t 248 44"; sleep 1; m etat "t 110 224" 1.6; sleep 1.5; m infos "t 110 308" 1.6; sleep 1; m infos_vue "t 1080 572" 1.4; m retour_conduite "t 110 140" 1.6; m conduite_ferme "t 248 44"
m perf "t 899 676"; m perf_jauge "input swipe 640 350 640 250 120"; m perf_offroad "input swipe 900 300 400 300 140"; m perf_plein "t 640 360; sleep .1; t 640 360" 1.2; m perf_sort "t 640 360; sleep .1; t 640 360" 1.2; m perf_ferme "t 899 676"
else sleep 1; m menu "t 640 676"; m menu_page "input swipe 900 300 400 300 140"; m menu_ferme "t 640 676"
m volume "b --ei vol 9"; sleep 2.5; m nuit "t 157 44" 1.6; sleep 1; m jour "t 157 44" 1.6
m porte "b --ei message 1285 --es octets 40" 1.6; m porte2 "b --ei message 1285 --es octets C0" 1.6; m portes_fermees "b --ei message 1285 --es octets 00" 1.8; sleep 2
R="FF 20 40 FF 64 FF FF FF FF 64"; m radar "b --ei message 1287 --es octets '$R'; sleep .4; b --ei message 1287 --es octets '$R'" 1; sleep 3.5
m clim "b --ei message 1289 --es octets '40 54 0B 13 00 00'; sleep .2;b --ei message 1289 --es octets '40 34 0B 13 00 00'" 1.5; m clim_ferme "t 640 300"
fi; [ -z "$K" ] || kill $K; fin
