# deux pages d'accueil seulement ; Conduite / Etat par le bouton voiture. Une photo par geste.
. /data/local/tmp/lib.sh; logcat -c; n=0
f() { sleep .9; n=$((n+1)); s sk13_$n; }
g() { input swipe 900 300 300 300 160; }; d() { input swipe 300 300 900 300 160; }
input keyevent HOME; sleep 1; for i in 1 2 3; do d; sleep .4; done; f      # 1 tuiles
g; f; g; f; g; f                     # 2 voiture, 3 voiture, 4 voiture
t 157 44; f; t 157 44; f; t 157 44; f  # bouton de page : 5 tuiles, 6 voiture, 7 tuiles
t 248 44; f; d; f; g; f; g; f; d; f; d; f   # 8 Conduite, 9 Conduite, 10 Etat, 11 Etat, 12 Conduite, 13 Conduite
t 248 44; f; t 248 44; f; t 157 44; f  # 14 tuiles, 15 Conduite, 16 voiture (bouton de page)
t 248 44; f; input keyevent HOME; f    # 17 Conduite, 18 touche Accueil
t 899 676; f; d; f; g; f               # 19 performance, 20 retour au doigt, 21
t 248 44; sleep .12; g; f; t 248 44; sleep .1; d; f; g; f   # 22 a 24 : gestes pendant le glissement
fin
