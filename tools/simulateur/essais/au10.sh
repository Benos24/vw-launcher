# premieres ouvertures apres un lancement neuf (a lancer 30 s apres une installation) : trace lue par au7.py
. /data/local/tmp/lib.sh; b --ei rouler 57 --ei etat 32 --ei rythme 600 --ez gros true; sleep 2; pidof $P; atrace --async_start -b 40000 gfx view >/dev/null; M=/sys/kernel/tracing/trace_marker
echo "T voiture" > $M; input swipe 1000 200 300 200 160; sleep 1.3; echo "T conduite" > $M; t 248 44; sleep 1.6; echo "T etat" > $M; t 110 224; sleep 2; echo "T fin" > $M
atrace --async_stop -b 40000 gfx view > au10.txt; t 248 44; fin
