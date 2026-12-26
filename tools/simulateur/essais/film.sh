# film.sh nom debut pas nombre : images d'un film (screenrecord) laisse par un essai
. "$(dirname "$0")/commun.sh"; cd "$O"; $A pull $T/$1.mp4 "$W/" >/dev/null 2>&1
H=""; for i in $(seq 0 $(($4-1))); do t=$(awk "BEGIN{print $2+$i*$3}"); H="$H<div><video src='$1.mp4#t=$t' muted preload=auto></video>$t</div>"; done
echo "<style>body{margin:0;background:#888;display:grid;grid-template-columns:repeat(5,1fr);gap:3px;font:13px sans-serif}video{width:100%;display:block}</style>$H" > film_$1.html; rm -f film_$1.png
planche film_$1 2000,$(( ($4+4)/5*246 )); ls "$W/film_$1.png"
