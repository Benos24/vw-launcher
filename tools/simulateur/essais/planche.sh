# toutes les icones des barres telles que l'appli installee les dessine, agrandies : JBR=<bin de Java> planche.sh ; il faut build/classes a jour
. "$(dirname "$0")/commun.sh"; cd "$E/../../.."; D="$W/pl"; mkdir -p "$D"; BT=$(ls -d "$(cygpath "$LOCALAPPDATA")"/Android/Sdk/build-tools/*/ | tail -1); AJ=$(cygpath -m "$(ls -d "$(cygpath "$LOCALAPPDATA")"/Android/Sdk/platforms/android-*/android.jar | tail -1)")
"$JBR/javac" -nowarn --release 11 -encoding UTF-8 -cp "$AJ;build/classes" -d "$D" tools/simulateur/planche/Planche.java 2>&1 | grep -A2 error
"$JBR/java" -cp "$(cygpath -m "$BT")/lib/d8.jar" com.android.tools.r8.D8 --lib "$AJ" --min-api 26 --output "$D/planche.jar" "$D/ma/passat/mib/Planche.class" 2>&1 | grep -i error
$A push "$D/planche.jar" $T/ >/dev/null 2>&1
$A shell "cd $T; CLASSPATH=$T/planche.jar:\$(pm path ma.passat.mib | cut -d: -f2) app_process / ma.passat.mib.Planche $T/planche.png 2>&1" | tail -12
$A pull $T/planche.png "$W/planche.png" >/dev/null 2>&1
