# ou passe le temps : profil d'un changement clair / sombre et de l'entree en plein ecran de Performance
. /data/local/tmp/lib.sh; b --ei rouler 57 --ei etat 32 --ei rythme 600 --ez gros true; home; sleep 1; D=/data/local/tmp/prof; mkdir -p $D; chmod 777 $D; rm -f $D/*
pr() { am profile start --sampling 1000 $P $D/$1.trace; sleep .5; eval "$2"; sleep 1.2; am profile stop $P; sleep 1.5; }
pr nuit "t 157 44"; pr jour "t 157 44"; t 899 676; sleep 2; pr plein "t 640 360; sleep .1; t 640 360"; pr sort "t 640 360; sleep .1; t 640 360"; t 899 676; ls -la $D; fin
