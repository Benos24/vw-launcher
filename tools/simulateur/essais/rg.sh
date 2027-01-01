# rapatrie et met en planche : rg.sh sortie colonnes image...
. "$(dirname "$0")/commun.sh"; F="/c/Program Files/MediaHuman/YouTube to MP3 Converter/ffmpeg/ffmpeg.exe"; o=$1; c=$2; shift 2; cd "$O"; n=$#; a=""; for i in "$@"; do $A pull $T/$i.png "$W/$i.png" >/dev/null 2>&1; a="$a -i $i.png"; done
f=""; l=""; k=0; for i in "$@"; do f="$f[$k]scale=900:-1[s$k];"; l="$l${l:+|}$((k%c*910))_$((k/c*516))"; k=$((k+1)); done; for i in $(seq 0 $((n-1))); do f="$f[s$i]"; done
"$F" -y -loglevel error $a -filter_complex "${f}xstack=inputs=$n:layout=$l:fill=red" $o.png
