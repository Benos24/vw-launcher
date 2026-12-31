# petits messages d'Android : se voient-ils sur les tuiles, la page voiture et Performance ? (choisir une appli pour une place vide du bas, puis la vider)
. /data/local/tmp/lib.sh; . /data/local/tmp/reglage.sh; logcat -c; cp $X /data/local/tmp/avant3.xml
pose1() { input swipe 60 676 60 676 900; sleep 1.2; s vg_$1a_choix; t 260 260; sleep .7; s vg_$1b_message; sleep 3.5; input swipe 60 676 60 676 900; sleep 1.2; t 780 105; sleep .7; s vg_$1c_vide; sleep 3; }
page 0; pose1 0; page 1; pose1 1; page 0; t 899 676; sleep 1.6; pose1 2
cat /data/local/tmp/avant3.xml > $X; kill -9 $(pidof $P); sleep .4; input keyevent HOME; sleep 5; fin
