# essais de calcul, sans simulateur : conduite, habitacle, stations, icones et versions
cd "$(dirname "$0")/.."; J="/c/Program Files/Android/Android Studio/jbr/bin"; [ -d "$J" ] || J="$(cygpath "$JAVA_HOME")/bin"; D=$(cygpath -m "$TEMP/vw-calcul"); mkdir -p "$D"
AJ=$(ls -d "$(cygpath "$LOCALAPPDATA")"/Android/Sdk/platforms/android-*/android.jar | tail -1)
"$J/javac" -nowarn -encoding UTF-8 -cp "$(cygpath -w "$AJ")" -d "$D" $(find build/gen -name R.java) src/ma/passat/mib/*.java tools/*Check.java 2>&1 | grep -E "error|erreur" | head
for c in $(grep -l "void main" tools/*Check.java); do n=$(basename $c .java); grep -q "^package" $c && n=ma.passat.mib.$n; echo "== $n"; "$J/java" -cp "$D;$(cygpath -w "$AJ")" $n 2>&1 | tail -3; done
