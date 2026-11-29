#!/bin/sh
# Tests for nibras-num (numbered commands). Run:  sh tests/numbers-test.sh [shell]   (default: sh; CI runs dash and bash)
# Needs only a POSIX sh, sed, sort, grep, tr. Does not touch your real ~/.nibras.
SH=${1:-sh}
ROOT=$(cd "$(dirname "$0")/.." && pwd)
G=$ROOT/app/src/main/assets/guest
W=$(mktemp -d 2>/dev/null || { mkdir -p /tmp/nnt.$$ && echo /tmp/nnt.$$; })
trap 'rm -rf "$W"' EXIT
export HOME=$W/home TMPDIR=$W/tmp NIBRAS_NUM_DEFAULTS=$G/numbers-default.tsv NIBRAS_LANG=en
mkdir -p "$HOME" "$TMPDIR"
unset NIBRAS_YES
fail=0; total=0
N() { $SH "$G/nibras-num" "$@"; }
ok() { total=$((total + 1)); if [ "$1" = "$2" ]; then :; else fail=$((fail + 1)); printf 'FAIL %s\n  expected: %s\n  got:      %s\n' "$3" "$1" "$2"; fi; }
has() { total=$((total + 1)); case $2 in *"$1"*) ;; *) fail=$((fail + 1)); printf 'FAIL %s\n  missing: %s\n  in: %s\n' "$3" "$1" "$2" ;; esac; }
hasnt() { total=$((total + 1)); case $2 in *"$1"*) fail=$((fail + 1)); printf 'FAIL %s\n  unexpected: %s\n' "$3" "$1" ;; esac; }

# --- the shipped default table
n=0; prev=0; bad=
while IFS="	" read -r num fl key en az tr ru ar cmd; do
  case $num in ''|'#'*) continue ;; esac
  n=$((n + 1))
  [ "$num" -eq $((prev + 1)) ] || bad="$bad gap-at-$num"; prev=$num
  case $fl in -|c) ;; *) bad="$bad flag-$num" ;; esac
  for l in "$en" "$az" "$tr" "$ru" "$ar" "$key" "$cmd"; do [ -n "$l" ] || bad="$bad empty-$num"; done
  printf '%s' "$cmd" | $SH -n 2>/dev/null || bad="$bad syntax-$num"
  # every {?} placeholder must be balanced
  case $cmd in *'{?'*) case $cmd in *'}'*) ;; *) bad="$bad brace-$num" ;; esac ;; esac
done < "$NIBRAS_NUM_DEFAULTS"
ok "" "$bad" "default table is sane ($n rows)"
[ "$n" -ge 50 ] || { fail=$((fail + 1)); echo "FAIL fewer than 50 defaults"; }
total=$((total + 1))

# --- list, languages
out=$(N); has "1  Update all packages" "$out" "list en"; has "4  Remove a package ⚠" "$out" "confirm mark"
out=$(NIBRAS_LANG=az N); has "Paket quraşdır" "$out" "list az"
out=$(NIBRAS_LANG=ru N); has "Установить пакет" "$out" "list ru"
out=$(NIBRAS_LANG=ar N); has "تثبيت حزمة" "$out" "list ar"
out=$(NIBRAS_LANG=xx N); has "Install a package" "$out" "unknown language falls back to English"
out=$(N find ssh); has "Connect with SSH" "$out" "find"; hasnt "Update all" "$out" "find filters"

# --- running: placeholders, arguments, quoting
ok "pkg install 'vim'" "$(N --line 2 vim)" "argument answers {?}"
ok "pkg install 'a b'" "$(N --line 2 'a b')" "argument with a space"
ok "pkg install 'it'\\''s'" "$(N --line 2 "it's")" "single quote is escaped"
ok "pkg install 'x'" "$(printf 'x\n' | N --line 2 2>/dev/null)" "prompt answered on stdin"
ok "cp -r 'a' 'b'" "$(N --line 11 a b)" "two placeholders"
ok 'cd "$HOME"' "$(N --line 8 '~')" "~ stays home"
ok 'cd "$HOME"' "$(printf '\n' | N --line 8 2>/dev/null)" "default answer"
ok 'cd "$HOME"'"'/x y'" "$(N --line 8 '~/x y')" "~/ path"
ok "ls -la '/sdcard'" "$(N --line 6 /sdcard)" "extra words go to the end"
printf '\n' | N --line 2 >/dev/null 2>&1; ok 3 $? "empty answer cancels"
ok "none" "$(N --line 999 2>&1 | grep -q 'No command has number 999' && echo none)" "unknown number"
NIBRAS_NUM_FILE=$W/p.tsv N add 200 'echo ${?} {?Name}' >/dev/null
ok "echo \${?} 'Bob'" "$(NIBRAS_NUM_FILE=$W/p.tsv N --line 200 Bob)" '${?} is not a placeholder'
# confirmation
printf 'n\n' | N --line 13 x >/dev/null 2>&1; ok 3 $? "n declines"
ok "rm -ri 'x'" "$(printf 'y\n' | N --line 13 x 2>/dev/null)" "y accepts"
ok "rm -ri 'x'" "$(printf 'да\n' | N --line 13 x 2>/dev/null)" "да accepts"
ok "rm -ri 'x'" "$(NIBRAS_YES=1 N --line 13 x 2>/dev/null)" "NIBRAS_YES skips"
printf '' | N --line 13 x >/dev/null 2>&1; ok 3 $? "no answer is no"
# running for real
N add 300 'echo hi {?}' >/dev/null
out=$(N 300 there 2>/dev/null); ok "hi there" "$out" "n 300 runs echo"
ok "ok" "$(N add 301 'cd /tmp && pwd' >/dev/null; N 301 | grep -q '^/tmp$' && echo ok)" "runs through sh -c"

# --- changing the table
rm -rf "$HOME/.nibras"
N set 5 -l Mine 'pkg list-installed | sort' >/dev/null
out=$(N); has "5  Mine ✎  ·  pkg list-installed | sort" "$out" "set command and label"
N set 5 -c >/dev/null; out=$(N show 5); has "⚠" "$out" "set -c"
N set 5 -C >/dev/null; out=$(N show 5); hasnt "⚠" "$out" "set -C"
N reset 5 >/dev/null; out=$(N show 5); has "List installed packages" "$out" "reset one number"; ok "0" "$(grep -vc '^#' "$HOME/.nibras/numbers.tsv" | tr -d ' ')" "reset removes the override line"
N set 2 'pkg install {?}' >/dev/null; ok "0" "$(grep -vc '^#' "$HOME/.nibras/numbers.tsv" | tr -d ' ')" "same as default is not stored"
N add -l "Short status" 'git status -sb' >/dev/null; out=$(N); has "59  Short status ✎  ·  git status -sb" "$out" "add takes the next free number"
N add 100 -c htop >/dev/null; out=$(N show 100); has "⚠" "$out" "add with number and -c"
out=$(N add 100 top 2>&1); has "already used" "$out" "add refuses a used number"
N label 100 Monitor >/dev/null; out=$(N); has "100  Monitor ⚠ ✎" "$out" "label"
N mv 100 5 >/dev/null; out=$(N show 5); has "htop" "$out" "mv swaps: htop now at 5"; out=$(N show 100); has "List installed packages" "$out" "mv swaps: default now at 100"
N mv 100 150 >/dev/null; out=$(N show 150); has "List installed packages" "$out" "mv to a free number"; out=$(N); hasnt "  100  " "$out" "old number is gone"
N del 150 >/dev/null; out=$(N); hasnt "List installed packages" "$out" "del removes a default"
N del 59 >/dev/null; out=$(N); hasnt "Short status" "$out" "del removes your own"
N del 7 >/dev/null; out=$(N); hasnt "Show the current folder" "$out" "del default"; N reset 7 >/dev/null; out=$(N); has "Show the current folder" "$out" "reset brings a deleted default back"
out=$(N set 0 x 2>&1); has "1 to 9999" "$out" "bad number"
out=$(N set 99 x 2>&1); has "No command has number 99" "$out" "set on a missing number"
out=$(N add 2>&1); has "Write the command" "$out" "add without a command"
# user file survives and tabs are cleaned
N add 400 "echo a	b" >/dev/null; out=$(N show 400); has "echo a b" "$out" "tab becomes space"

# --- export / import
N export "$W/e.json" >/dev/null
has '"n":5,' "$(cat "$W/e.json")" "export has changes"
has '"cmd":"htop"' "$(cat "$W/e.json")" "export cmd"
N set 401 x >/dev/null 2>&1
N add 500 -l 'Quote "q" \ back' 'echo "a" ${HOME} {?X}' >/dev/null
N export "$W/e2.json" >/dev/null
rm -rf "$HOME/.nibras"
out=$(N import "$W/e2.json"); has "Imported" "$out" "import message"
ok "echo \"a\" \${HOME} 'z'" "$(N --line 500 z)" "braces, quotes and backslashes survive export/import"
out=$(N show 500); has 'Quote "q" \ back' "$out" "label survives"
N import "$W/e.json" >/dev/null; out=$(N show 5); has "htop" "$out" "import merges"; out=$(N show 500); has "echo" "$out" "merge keeps the rest"
N import --replace "$W/e.json" >/dev/null; out=$(N 2>&1); hasnt "Quote" "$out" "--replace drops old changes"
printf '[ {"n":7,"deleted":true}, {"n":3,"cmd":"pkg search {?} --all"}, {"n":600,"label":"Raw","cmd":"echo ${A} {?}"} ]' > "$W/h.json"
N import --replace "$W/h.json" >/dev/null; out=$(N); hasnt "Show the current folder" "$out" "import deleted:true"; ok "pkg search 'q' --all" "$(N --line 3 q)" "import hand-written file with raw braces"
ok "echo \${A} 'w'" "$(N --line 600 w)" "raw \${A} and {?} in hand-written JSON"
out=$(echo 'not json' > "$W/bad.json"; N import "$W/bad.json" 2>&1); has "not a Nibras numbers JSON" "$out" "bad file"
N export --all "$W/all.json" >/dev/null; has '"n":58' "$(cat "$W/all.json")" "export --all"
# full reset
ok "0" "$(NIBRAS_YES=1 N reset >/dev/null; ls "$HOME/.nibras/numbers.tsv" 2>/dev/null | wc -l | tr -d ' ')" "reset all"
out=$(printf 'n\n' | N set 1 -l X x >/dev/null; printf 'n\n' | N reset 2>&1); has "Cancelled" "$out" "reset all asks first"
out=$(N help); has "n set 5" "$out" "help"

# --- the app, profile and README stay in sync
python3 "$ROOT/tools/gen-numbers.py" --check >/dev/null 2>&1; r=$?
command -v python3 >/dev/null 2>&1 && ok 0 $r "README and guides match numbers-default.tsv (python3 tools/gen-numbers.py)"
grep -q 'nibras-num' "$ROOT/app/src/main/java/com/nibras/terminal/core/Rootfs.kt"; ok 0 $? "Rootfs installs nibras-num"
grep -q 'n "\$@"; return \$? ;; esac; __nibras_native' "$G/profile.sh"; ok 0 $? "profile.sh handles bare numbers"

echo "numbers-test ($SH): $((total - fail))/$total passed"
[ "$fail" -eq 0 ]
