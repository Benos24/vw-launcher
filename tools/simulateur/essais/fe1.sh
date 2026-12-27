# nos fenetres : cadre, visible, surface (celles sans surface ne coutent rien) ; page voiture, tuiles, Reglages
. /data/local/tmp/lib.sh
l() { echo "-- $1"; dumpsys window windows | awk '/Window #/{n=$0; k=(n ~ /VW Launcher|passat/)} k&&/ty=/{match($0,/ty=[A-Z_]*/); ty=substr($0,RSTART,RLENGTH)} k&&/mHasSurface=/{match($0,/mHasSurface=[a-z]*/); h=substr($0,RSTART,RLENGTH)} k&&/ frame=|mFrame=/{match($0,/frame=\[[^ ]*/); f=substr($0,RSTART,RLENGTH)} k&&/isVisible=/{v=$1; print ty,h,f,v}'; }
page 1; sleep 2; l voiture; page 0; sleep 2; l tuiles; set1; l reglages; input keyevent HOME; fin
