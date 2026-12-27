# ecran « Au revoir » : tuiles nuit et jour, porte ouverte en direct, toucher, contact remis ; centre ; depuis une appli
. /data/local/tmp/lib.sh; logcat -c
input keyevent HOME; sleep 1.5; t 248 44; sleep 1.2
b --ei boite 65 --es octets "01 00"; sleep .5
acc OFF; sleep .6; s bye1_1
b --ei boite 65 --es octets "01 21"; am broadcast -a com.zjinnova.zlink.action.OUT_DARK_START >/dev/null; sleep .8; s bye1_2
acc ON; sleep 1; s bye1_3
b --ei boite 65 --es octets "01 00"; sleep 1.6
am broadcast -a com.zjinnova.zlink.action.OUT_DARK_STOP >/dev/null
t 1083 676; sleep 1.5; b --ei boite 65 --es octets "01 22"; sleep 1; acc OFF; sleep .8; s bye1_4
t 640 300; sleep .7; s bye1_5; acc ON; sleep .5; b --ei boite 65 --es octets "01 00"; sleep 1.5
t 1083 676; sleep 1.5
am start -W -n $P/.SettingsActivity >/dev/null; sleep 1; acc OFF; sleep .8; s bye1_6; acc ON; sleep .8; s bye1_7
input keyevent HOME; sleep 1; fin
