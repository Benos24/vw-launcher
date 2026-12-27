# $1 = jour, $2 = tuile, puis couleurs nom:valeur
. /data/local/tmp/lib.sh; J=$1; K=$2; shift 2
mets() { grep -v "name=\"$2\"" $X | sed "s#</map>#    <$1 name=\"$2\" value=\"$3\" />\n</map>#" > x.xml; cat x.xml > $X; }
for q in "$@"; do kill -STOP $(pidof $P); mets boolean day $J; mets int mon_tile $K; mets int accent ${q#*:}; kill -9 $(pidof $P); sleep 1; input keyevent HOME; sleep 4
t 248 44; sleep 1.3; t 763 121; sleep 1; b --ei boite 65 --es octets "01 20"; sleep 1.6; s et_${q%:*}_$J$K; done; fin
