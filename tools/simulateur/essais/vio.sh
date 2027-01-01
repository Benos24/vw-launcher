# vio.sh intervalle nom : ph14 puis compte du violet ; le film reste sous ph14_nom.mp4
cd "$(dirname "$0")"; . ./commun.sh; bash un.sh ph14 $1 | grep -E "err|MAL"; $A pull /data/local/tmp/ph14_$1.mp4 "$(cygpath -m $O)/ph14_$2.mp4" >/dev/null 2>&1
/c/Users/EasyGaming/AppData/Local/Programs/Python/Python314/python.exe -I "$(cygpath -m $PWD/violet.py)" "$(cygpath -m $O/ph14_$2.mp4)"
