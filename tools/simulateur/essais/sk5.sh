# apercu des reglages, porte blanche, puis remise en cyan de jour
. /data/local/tmp/lib.sh; logcat -c
mets() { grep -v "name=\"$2\"" $X | sed "s#</map>#    <$1 name=\"$2\" value=\"$3\" />\n</map>#" > x.xml; cat x.xml > $X; }
regle() { input keyevent HOME; sleep .5; kill -STOP $(pidof $P); mets boolean day $1; mets int accent $2; mets boolean bg_black false; kill -9 $(pidof $P); sleep .5; input keyevent HOME; sleep 7; }
regle false -1; s sk5_1; b --ei message 1285 --es octets "A8"; sleep 1.4; s sk5_2; b --ei message 1285 --es octets "00"; sleep 2; set1; sleep 1; s sk5_3
regle true -13709074; page 0; set1; sleep 1.5; s sk5_4; t 1175 152; sleep 1.2; s sk5_5; input keyevent HOME; sleep 1; fin
