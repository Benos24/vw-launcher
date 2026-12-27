# « Au revoir » centre, sans rien a signaler, puis l'apercu des Reglages ; la temperature oubliee au contact suivant
. /data/local/tmp/lib.sh; . /data/local/tmp/reglage.sh; logcat -c; regle '<int name="bye" value="1" />' bye
b --ei boite 65 --es octets "02 03 20 00 00 05 82 00 8C 02 2C 2C 2A"; b --ei boite 65 --es octets "01 00"; am broadcast -a com.zjinnova.zlink.action.OUT_DARK_STOP >/dev/null; sleep .4
acc OFF; sleep .7; s bye6_1; acc ON; sleep .8; s bye6_2; regle '' bye
am start -W -n $P/.SettingsActivity >/dev/null; sleep 1.2; t 1036 52; sleep .8; t 1005 153; sleep .8; s bye6_3; input keyevent HOME; fin
