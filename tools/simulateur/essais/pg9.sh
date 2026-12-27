. /data/local/tmp/lib.sh; page 1
m() { dumpsys gfxinfo $P reset >/dev/null; t 899 676; sleep .8; echo "== $1"; dumpsys gfxinfo $P framestats | grep -E '^Flags|^[0-9]+,'; t 899 676; sleep 1; }
m chaude1; m chaude2; sleep 32; m froide; m rechaude; m rechaude2
