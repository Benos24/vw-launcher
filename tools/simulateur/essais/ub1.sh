# tuile CarPlay : titres courts et longs, la taille s'adapte a la place
. /data/local/tmp/lib.sh; logcat -c; home; am start -n $(cmd package resolve-activity --brief -c android.intent.category.LAUNCHER com.zjinnova.zlink | tail -1) >/dev/null; sleep 1.5
Z="am broadcast -a com.zjinnova.zlink --es phoneMode carplay_wireless --es status"; $Z CONNECTED >/dev/null; $Z MAIN_AUDIO_START >/dev/null; home; b --ei rouler 2 --ei etat 0 --ei rythme 600 --ez gros true; sleep 3   # partir de la page des tuiles : depuis Conduite, bouton voiture (248,44)
n=1; while IFS='|' read a c; do am broadcast -a fausse.morceau --es titre "$a" --es artiste "$c" --ei duree 153000 --ei position 41000 --ei etat 1 </dev/null >/dev/null; sleep 1; s ub_$n </dev/null; n=$((n+1)); done <<F
Satak Tchala|Stormy, Manal
Couci Couca|Draganov, TIF
C’est pas joli|Raste
PER LA VITA|Stormy
Une histoire d’amour impossible à oublier|Shaw
Blinding Lights|The Weeknd, Rosalía et Daft Punk
Le titre vraiment très long d’une chanson en concert (version acoustique)|Orchestre national de Casablanca et ses invités
Anticonstitutionnellement|Anne-Sophie
F
am force-stop com.zjinnova.zlink; $Z DISCONNECT >/dev/null; fin
