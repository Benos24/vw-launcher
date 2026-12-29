# 12 echanges Performance > Conduite > fermer ; la taille des images dit quelle page est la
. /data/local/tmp/lib.sh; logcat -c -b crash; z() { screencap -p > pt6.png; stat -c %s pt6.png; }
echo "accueil $(z)"; for k in 1 2 3 4 5 6 7 8 9 10 11 12; do t 899 676; sleep .$((k%4*3+1)); [ $k -gt 6 ] && sleep 1; t 248 44; sleep 1.3; a=$(z); t 248 44; sleep .8; echo "$k conduite $a accueil $(z)"; done; fin
