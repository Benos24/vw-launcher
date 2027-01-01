# Reglages refaits : une photo de chaque page. rg1.sh [prefixe]
. ./lib.sh; p=${1:-r}; home; am force-stop com.android.settings
set1; sleep .5; s ${p}0
rail() { t 120 $((146+$1*91)); sleep 1; }
n=1; for y in 122 186 251 315 380 444 509 573; do t 480 $y; sleep 1.3; s ${p}a$n; t 298 47; sleep .7; n=$((n+1)); done
rail 1; s ${p}b1; t 1130 47; sleep .7; s ${p}b2
rail 2; s ${p}c1; t 1180 47; sleep .7; s ${p}c2
rail 3; s ${p}d; rail 4; s ${p}e; rail 5; s ${p}f
n=1; for y in 138 228 318 408; do t 480 $y; sleep .9; s ${p}f$n; t 298 47; sleep .6; n=$((n+1)); done; fin
