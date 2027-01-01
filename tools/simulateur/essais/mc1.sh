# page voiture en mode clair puis sombre : Conduite, faisceau, État, Info, passage de l'un a l'autre (lancer en mode clair, page fermée)
. /data/local/tmp/lib.sh; logcat -c; b --ei rouler 57 --ei etat 32 --ei rythme 600 --ez gros true; t 248 44; sleep 1.6; s k1; t 110 224; sleep 2.1; s k2; sleep .15; s k3; sleep 9; s k4; t 110 308; sleep 4; s k5
t 1080 676; sleep .15; s k6; sleep 1.5; s k7; t 110 224; sleep 11; s k8; t 110 140; sleep 4; s k9; t 1080 676; sleep 2; t 248 44; sleep .6; fin
