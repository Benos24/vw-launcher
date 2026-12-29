c() { cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.LAUNCHER $1 | tail -1; }
met() {   # jour metal style-vw bas0 bas1 bas2 bas3
  input keyevent HOME; sleep .3; kill -STOP $(pidof $P)
  { grep -v -E 'name="(slot_bot.|slot_top.|day|foot_metal|vw_icons)"|</map>' garde_bm.xml; echo "<boolean name=\"day\" value=\"$1\" /><boolean name=\"foot_metal\" value=\"$2\" /><boolean name=\"vw_icons\" value=\"$3\" /><string name=\"slot_top0\">$(c com.tw.color)</string><string name=\"slot_top1\">$(c com.waze)</string>"
    n=0; for a in $4 $5 $6 $7; do echo "<string name=\"slot_bot$n\">$(c $a)</string>"; n=$((n+1)); done; echo "</map>"; } > neuf.xml
  [ $(wc -c < neuf.xml) -gt 1000 ] && cat neuf.xml > $X; kill -9 $(pidof $P); sleep .4; input keyevent HOME; sleep 5
}
