# arret du launcher puis contact : taille des photos (petite = ecran vide) et fenetres, seconde par seconde. $1 = 1 : avec contact
. /data/local/tmp/lib.sh; logcat -c; kill $(pidof $P); sleep .3; input keyevent HOME; sleep 4
z() { s qb1$1; echo "$1 $(stat -c %s qb1$1.png) $(dumpsys activity activities | grep -m1 topResumed | grep -o 'u0 [^ ]*') pid $(pidof $P)"; }
z a; [ "$1" = 1 ] && { acc ON; }; for k in b c d e f; do sleep 2.5; z $k; done; page 1; z g; t 899 676; sleep 1; z h; fin
logcat -d | grep -iE "surfaceflinger.*(error|fail)|gralloc|eglMakeCurrent|createWindow|RenderThread|OpenGLRenderer" | cut -c1-160 | sort | uniq -c | sort -rn | head -8
