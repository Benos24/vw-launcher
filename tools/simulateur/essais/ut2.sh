# aucun appui perdu : apres chaque geste, le reglage ecrit et l'image doivent dire la meme chose
. /data/local/tmp/lib.sh; logcat -c; N() { t 1092 676; }; e() { sleep 2; s ut2_$1; echo "$1 attendu $2 ecrit $(grep -o 'name="day" value="[a-z]*"' $X | cut -d'"' -f4)"; }
page 0; if grep -q 'name="day" value="true"' $X; then N; sleep 2; fi; e 0depart false
N; N; N; N; N; N; N; e 1sept_fois true
N; b --ei vol 9; e 2volume false; sleep 2
N; input swipe 900 300 300 300 160; e 3balayage true
N; t 64 44; e 4menu false; input keyevent HOME; sleep 1
N; input keyevent HOME; e 5accueil true
N; rev 1; e 6marche_arriere false; rev 0; sleep 1; fin
