# reglages communs : adb, dossier des essais (E), dossier des resultats (O, hors du depot)
A=$LOCALAPPDATA/Android/Sdk/platform-tools/adb.exe; export MSYS_NO_PATHCONV=1
E=$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd); O=$(cygpath "$TEMP")/vw-essais; mkdir -p "$O"; W=$(cygpath -m "$O"); T=/data/local/tmp
CH="/c/Program Files (x86)/Google/Chrome/Application/chrome.exe"; [ -f "$CH" ] || CH="/c/Program Files/Google/Chrome/Application/chrome.exe"
envoie() { $A push "$(cygpath -m "$1")" $T/$(basename $1) >/dev/null 2>&1; }
planche() { timeout 50 "$CH" --headless=new --disable-gpu --hide-scrollbars --user-data-dir="$W/prof_$1" --virtual-time-budget=8000 --window-size=$2 --screenshot="$W/$1.png" "file:///$W/$1.html" >/dev/null 2>&1; }
