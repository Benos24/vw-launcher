# remet les reglages gardes par bm1
. /data/local/tmp/lib.sh; input keyevent HOME; sleep .3; kill -STOP $(pidof $P); cat garde_bm.xml > $X; kill -9 $(pidof $P); sleep .4; input keyevent HOME; sleep 4; s d7; grep -E "slot_bot|foot_metal|\"day\"" $X
