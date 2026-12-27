# mesure de l'extinction : ecran eteint et veille, coup de demarreur (a ignorer), contact remis sans extinction
. /data/local/tmp/lib.sh; logcat -c; L=/data/data/$P/shared_prefs/keyoff.xml
input keyevent HOME; sleep 1; echo "avant :"; grep -c "20:\|écran" $L
acc OFF; sleep 3; am broadcast -a com.unisound.intent.action.DO_SLEEP >/dev/null; input keyevent 223; sleep 2; input keyevent 224; sleep 1; acc ON; sleep 1
acc OFF; sleep 1; acc ON; sleep 1
acc OFF; sleep 4; acc ON; sleep 1; acc OFF; sleep 4; acc ON; sleep 1
cat $L 2>&1 | grep -v "xml version"; fin
