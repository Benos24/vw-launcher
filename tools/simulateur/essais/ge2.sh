# vrai travail par etape sur $1 tours (en 1/100 s cumules) : principal et dessin, « nous » = notre calcul, « noyau » = attente de la carte graphique simulee
. /data/local/tmp/lib.sh; pid=$(pidof $P); rt=$(for d in /proc/$pid/task/*; do grep -q '^RenderThread' $d/comm 2>/dev/null && basename $d; done | head -1)
u() { l=$(cat /proc/$pid/task/$1/stat); set -- ${l##*) }; echo "${12} ${13}"; }
snap() { set -- $(u $pid) $(u $rt); a=$1; b=$2; c=$3; d=$4; }
add() { oa=$a; ob=$b; oc=$c; od=$d; snap; eval "$1a=\$((\${$1a:-0}+a-oa)); $1b=\$((\${$1b:-0}+b-ob)); $1c=\$((\${$1c:-0}+c-oc)); $1d=\$((\${$1d:-0}+d-od))"; }
page 1; sleep 2; i=0; snap
while [ $i -lt $1 ]; do am start -n $P/.SettingsActivity >/dev/null; sleep 1.8; add S; input keyevent HOME; sleep 2; add H; t 1123 44; sleep 1.2; add G; i=$((i+1)); done
echo "Reglages : principal nous $Sa noyau $Sb, dessin nous $Sc noyau $Sd | Accueil : $Ha $Hb, $Hc $Hd | page : $Ga $Gb, $Gc $Gd | fenetres $(dumpsys window windows | grep 'Window #' | grep -cE 'VW Launcher|passat')"; fin
