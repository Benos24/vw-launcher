# choix « Temperature » par les reglages puis valide ; Conduite et Etat en rouge sur fond noir
. /data/local/tmp/lib.sh; logcat -c
mets() { grep -v "name=\"$2\"" $X | sed "s#</map>#    <$1 name=\"$2\" value=\"$3\" />\n</map>#" > x.xml; cat x.xml > $X; }
regle() { input keyevent HOME; sleep .3; kill -STOP $(pidof $P); mets boolean day $1; mets int accent $2; mets boolean bg_black $3; mets int top_info 0; kill -9 $(pidof $P); sleep .4; input keyevent HOME; sleep 5; }
set1; t 756 52; sleep .8; t 958 682; sleep .8; s sk9_1; t 1090 418; sleep 1; echo "regle : $(grep top_info $X)"; input keyevent HOME; sleep 1.5; s sk9_2
regle false -53176 true; t 248 44; sleep 1.3; s sk9_3; t 763 121; sleep 1.2; s sk9_4
regle true -13709074 false; s sk9_5; fin
