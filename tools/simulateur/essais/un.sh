# un.sh nom "arguments" debut_des_photos : UN essai, simulateur controle avant et apres ; planche dans %TEMP%\vw-essais\nom.png
. "$(dirname "$0")/commun.sh"; bash "$E/sain.sh" || { echo "ESSAI NON LANCE"; exit 1; }
cd "$O"; rm -rf "o_$1" "$1.png" "$1.html"; mkdir "o_$1"; envoie "$E/lib.sh"; envoie "$E/$1.sh"
timeout 105 $A shell "cd $T; rm -f $3*.png; sh $T/$1.sh $2" | tr -d '\r' | cut -c1-180
H=""; n=0; for i in $($A shell "cd $T; ls $3*.png 2>/dev/null" | tr -d '\r'); do $A pull $T/$i "$W/o_$1/" >/dev/null 2>&1; H="$H<figure><img src='o_$1/$i'><figcaption>${i%.png}</figcaption></figure>"; n=$((n+1)); done
if [ $n -gt 0 ]; then echo "<style>body{margin:0;background:#888;display:grid;grid-template-columns:repeat(4,1fr);gap:5px;font:14px sans-serif}figure{margin:0}img{width:100%;display:block}</style>$H" > "$1.html"; planche $1 2560,$(( (n+3)/4*384 )); fi
echo "$n photos : $W/$1.png"; bash "$E/sain.sh" || echo "ESSAI $1 A REFAIRE"
[ $n -gt 0 ] && cd "o_$1" && md5sum *.png | sort | awk '{if($1==p)print "identiques : "q" "$2;p=$1;q=$2}'
