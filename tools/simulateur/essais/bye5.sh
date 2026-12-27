# « Au revoir » : allumage des tuiles et centrage. $1 = nom, $2 = couleur (accent), $3 = style des tuiles (mon_tile), $4 = presentation (bye)
. /data/local/tmp/lib.sh; . /data/local/tmp/reglage.sh; logcat -c
input keyevent HOME; kill -STOP $(pidof $P); [ -f garde5.xml ] || cp $X garde5.xml
{ grep -v -e '"accent"' -e '"mon_tile"' -e '"bye"' -e '</map>' garde5.xml; echo "<int name=\"accent\" value=\"$2\" /><int name=\"mon_tile\" value=\"$3\" /><int name=\"bye\" value=\"$4\" /></map>"; } > neuf5.xml
[ $(wc -c < neuf5.xml) -gt 1000 ] && cat neuf5.xml > $X; kill -9 $(pidof $P); sleep .4; input keyevent HOME; sleep 5
z=com.zjinnova.zlink; b --ei boite 65 --es octets "02 03 20 00 00 05 82 00 8C 02 2C 2C 2A"; b --ei boite 65 --es octets "01 20"; am broadcast -a $z.action.OUT_DARK_START >/dev/null; am broadcast -a $z --es status CONNECTED --es phoneMode carplay_wired >/dev/null; sleep .4
acc OFF; sleep .7; s bye5_$1_n; acc ON; sleep .4; b --ei boite 65 --es octets "02 03 20 00 00 05 82 00 8C 02 2C 2C 2A"; b --ei boite 65 --es octets "01 00"; am broadcast -a $z --es status DISCONNECT >/dev/null
t 1083 676; sleep 1.1; acc OFF; sleep .7; s bye5_$1_j; acc ON; sleep .3; t 1083 676; sleep .7
[ "$5" = fin ] && { kill -STOP $(pidof $P); cat garde5.xml > $X; rm garde5.xml; kill -9 $(pidof $P); sleep .4; input keyevent HOME; }
fin
