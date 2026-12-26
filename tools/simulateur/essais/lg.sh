. /data/local/tmp/lib.sh; f() { b --ei boite $1 --es octets "$2"; }; v() { dumpsys meminfo $P 2>/dev/null | grep -E "TOTAL PSS|ViewRootImpl" | tr -s ' ' | tr '\n' ' '; echo; }
home; sleep 1; kill -10 $(pidof $P); sleep 1; v; for i in 1 2 3 4 5 6 7 8; do f 65 "01 21"; sleep .5; t 640 300; f 65 "01 20"; sleep .4; done; sleep 2; v; kill -10 $(pidof $P); sleep 2; v; kill -10 $(pidof $P); sleep 2; v
