# barre du bas : applis en metal comme les boutons fixes, ou en couleur ; nuit et jour ; page Barres des reglages
. /data/local/tmp/lib.sh; logcat -c; cp $X garde_bm.xml
c() { cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.LAUNCHER $1 | tail -1; }
met() {   # jour metal style-vw bas0 bas1 bas2 bas3
  input keyevent HOME; sleep .3; kill -STOP $(pidof $P)
  { grep -v -E 'name="(slot_bot.|slot_top.|day|foot_metal|vw_icons)"|</map>' garde_bm.xml; echo "<boolean name=\"day\" value=\"$1\" /><boolean name=\"foot_metal\" value=\"$2\" /><boolean name=\"vw_icons\" value=\"$3\" /><string name=\"slot_top0\">$(c com.tw.color)</string><string name=\"slot_top1\">$(c com.waze)</string>"
    n=0; for a in $4 $5 $6 $7; do echo "<string name=\"slot_bot$n\">$(c $a)</string>"; n=$((n+1)); done; echo "</map>"; } > neuf.xml
  [ $(wc -c < neuf.xml) -gt 1000 ] && cat neuf.xml > $X; kill -9 $(pidof $P); sleep .4; input keyevent HOME; sleep 5
}
A="com.waze com.tw.color com.navimods.radio com.google.android.youtube"; B="com.android.chrome com.google.android.apps.maps com.google.android.calendar com.google.android.deskclock"
met false true true $A; s a_nuit; met true true true $A; s b_jour; met false true false $A; s c_formes; met false true false $B; s d_formes2; met true true false $B; s e_formes2_jour
met false false true $A; s f_couleur; met true false true $A; s g_couleur_jour
fin
