# démarrage à froid : une photo toutes les 1,5 s pendant 30 s dès que le launcher existe, puis Performance tout de suite
. /data/local/tmp/lib.sh; i=0; while [ -z "$(pidof $P)" ] && [ $i -lt 120 ]; do sleep .25; i=$((i+1)); done; echo "launcher vu apres $((i/4)) s"
k=10; while [ $k -lt 26 ]; do s dem_$k; k=$((k+1)); sleep .8; done; t 899 676; sleep 1.2; s dem_30; b --ei rouler 1 --ei rythme 600 --ez gros true; sleep 3; s dem_31; t 1123 44; sleep 1; s dem_32; b --ei rouler 0; fin
