# fluidite des nouvelles pages voiture : gfxinfo par mouvement
. /data/local/tmp/lib.sh; logcat -c; roule() { b --ei rouler $1 --ei etat 32 --ei rythme 600 --ez gros true; }
m() { dumpsys gfxinfo $P reset >/dev/null; n=$1; shift; "$@"; sleep ${D:-3}; dumpsys gfxinfo $P | grep -E "Total frames|Janky frames:|50th|95th|99th|Number Missed" | head -6 | tr '\n' ' ' | sed "s/^/$n : /; s/Total frames rendered/images/; s/ percentile//g"; echo; }
input keyevent HOME; sleep 1; acc ON; roule 50; sleep 3
m ouverture t 248 44; m conduite sleep 1; m vers_etat t 110 224; m etat sleep 2; m vers_info t 110 308; m chassis t 1108 572; m retour t 110 140
dumpsys meminfo $P | grep -E "TOTAL PSS|Native Heap|Graphics" | head -4; s z_conduite; fin
