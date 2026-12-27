# a charger apres lib.sh : regle '<ligne xml>' cle  -> change une ligne des reglages du launcher ; garde une copie, et n'ecrit rien si le resultat n'est pas complet
regle() {
  input keyevent HOME; sleep .3; kill -STOP $(pidof $P); [ -f garde.xml ] || cp $X garde.xml
  { grep -v -e "name=\"$2\"" -e "</map>" $X; [ -n "$1" ] && echo "$1"; echo "</map>"; } > neuf.xml
  if [ $(wc -c < neuf.xml) -gt 1000 ] && [ $(wc -l < neuf.xml) -ge $(($(wc -l < $X) - 1)) ]; then cat neuf.xml > $X; else echo "reglage refuse : $2"; fi
  kill -9 $(pidof $P); sleep .4; input keyevent HOME; sleep 6
}
