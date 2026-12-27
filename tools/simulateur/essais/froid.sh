# glisse juste apres un redemarrage du launcher
. /data/local/tmp/lib.sh; . /data/local/tmp/reglage.sh; logcat -c
regle '' essai_vide; input keyevent HOME; sleep 7; dumpsys activity activities | grep -m1 topResumed | cut -c1-120
sh /data/local/tmp/gl2.sh; logcat -d | grep -E "Skipped|Davey" | grep "$(pidof $P)" | tail -4 | cut -c1-170; fin
