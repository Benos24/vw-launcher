# « Au revoir » des l'arret du moteur, jamais au reveil : voiture muette ; moteur relance ; 0 tr/min ; reveil ; depuis une appli
. /data/local/tmp/lib.sh; logcat -c; L=/data/data/$P/shared_prefs/keyoff.xml
roule() { b --ei rouler $1 --ei etat $2 --ei rythme 600 --ez gros true; }
input keyevent HOME; sleep 1; acc ON; roule 2 32; sleep 5; s ba_1
roule 0 32; sleep 4; s ba_2
roule 2 32; sleep 1.5; s ba_3
roule -1 32; sleep 2.5; s ba_4
roule 2 32; sleep 1.5; s ba_5; roule -1 32; sleep 2.5
sleep 1; acc OFF; sleep .3; am broadcast -a com.unisound.intent.action.DO_SLEEP >/dev/null; roule 0 0; input keyevent 223; sleep 2
input keyevent 224; sleep 1; s ba_6; sleep 1.5; s ba_10; acc ON; sleep 1; roule 2 32; sleep 2; s ba_7
am start -W -n $P/.SettingsActivity >/dev/null; sleep 1; roule 0 32; sleep 4; s ba_8
input keyevent HOME; roule 2 32; sleep 2; s ba_9; roule 0 32; acc OFF; sleep 1; acc ON
grep -v "xml version" $L; fin
