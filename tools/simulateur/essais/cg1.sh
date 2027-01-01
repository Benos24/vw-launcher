# clim en 3D par-dessus Conduite qui roule, sur un poste ralenti (version freinee seulement) : frein = ms de calcul par million de points lus, coeurs = masque des processeurs laisses au launcher. cg1.sh nom frein coeurs froid|chaud envoi ; froid = memoire du disque videe ; envoi = ms d attente par image envoyee a la puce (trois par photo)
. /data/local/tmp/lib.sh; air() { b --ei message 1289 --es octets "$1"; }; settings put global vw_brake $2; settings put global vw_put ${5:-0}; settings put system AIR_POPUP_WINDOW 1; logcat -c; input keyevent HOME; sleep 1.5; acc ON; b --ei rouler 1 --ei rythme 600 --ez gros true; sleep 1; t 247 44; sleep 2; air "40 54 15 15 00 00"; sleep 9
Q=$(pidof $P); taskset -ap $3 $Q >/dev/null
[ "$4" = froid ] && { sync; echo 3 > /proc/sys/vm/drop_caches; }
for a in "40 94 15 15 00 00" "40 54 15 15 00 00" "40 94 15 15 80 00"; do air "$a"; sleep 2.2; s cg_$(echo $a | tr -d ' '); sleep 6.6; done
taskset -ap 3f $Q >/dev/null; settings put global vw_brake 0; settings put global vw_put 0; logcat -d | grep -E "bilan|W VW" | cut -c20-200 | tail -6; t 247 44; sleep 1; home; fin
