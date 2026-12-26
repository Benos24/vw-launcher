# apres une ouverture du simulateur : attend, prepare, controle
. "$(dirname "$0")/commun.sh"
for i in $(seq 1 40); do [ "$(timeout 5 $A shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = 1 ] && break; sleep 1.5; done
timeout 10 $A root >/dev/null; sleep 2; envoie "$E/lib.sh"; envoie "$E/taches.sh"
$A shell "setenforce 0; (nohup sh $T/taches.sh >/dev/null 2>&1 &)"; $A emu geo fix -7.62 33.573 40 >/dev/null; sleep ${1:-14}; bash "$E/sain.sh"
# l'indexeur de medias d'Android reste parfois coince apres un arret brutal : 19000 lignes de journal par seconde, tout devient lent
$A shell 'if [ $(timeout 2 logcat -T 1 | wc -l) -gt 5000 ]; then pm clear com.google.android.providers.media.module >/dev/null; echo "indexeur de medias repare"; fi'
