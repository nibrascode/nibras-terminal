#!/bin/sh
# Tests for nibras-explain (offline explain), nibras-guard (safety guard) and n keep / n why.
# Run: sh tests/explain-guard-test.sh [shell]   (CI: dash and bash). Does not touch your real home.
SH=${1:-sh}
ROOT=$(cd "$(dirname "$0")/.." && pwd)
G=$ROOT/app/src/main/assets/guest
W=$(mktemp -d 2>/dev/null || { mkdir -p /tmp/egt.$$ && echo /tmp/egt.$$; })
trap 'rm -rf "$W"' EXIT
mkdir -p "$W/bin" "$W/home/.nibras" "$W/tmp"
for t in nibras-num nibras-guard nibras-explain; do printf '#!/bin/sh\nexec %s "%s" "$@"\n' "$SH" "$G/$t" > "$W/bin/$t"; chmod +x "$W/bin/$t"; done
export PATH="$W/bin:$PATH" HOME=$W/home TMPDIR=$W/tmp NIBRAS_LANG=en NIBRAS_EXPLAIN_DIR=$G NIBRAS_NUM_DEFAULTS=$G/numbers-default.tsv NIBRAS_GUARD_STDIN=1
fail=0; total=0
ok() { total=$((total + 1)); [ "$1" = "$2" ] || { fail=$((fail + 1)); printf 'FAIL %s\n  expected: %s\n  got:      %s\n' "$3" "$1" "$2"; }; }
has() { total=$((total + 1)); case $2 in *"$1"*) ;; *) fail=$((fail + 1)); printf 'FAIL %s\n  missing: %s\n  in: %s\n' "$3" "$1" "$2" ;; esac; }
hasnt() { total=$((total + 1)); case $2 in *"$1"*) fail=$((fail + 1)); printf 'FAIL %s\n  unexpected: %s\n' "$3" "$1" ;; esac; }
E() { $SH "$G/nibras-explain" "$@"; }
GU() { $SH "$G/nibras-guard" "$@"; }

# --- data files
python3 "$ROOT/tools/gen-explain.py" --check >/dev/null 2>&1; ok 0 $? "explain data matches tools/gen-explain.py"
bad=; while IFS="	" read -r c en az tr ru ar ex; do case $c in '#'*|'') continue ;; esac
  for v in "$en" "$az" "$tr" "$ru" "$ar" "$ex"; do [ -n "$v" ] || bad="$bad $c"; done; done < "$G/explain.tsv"
ok "" "$bad" "every explain page has 5 languages and examples"
n=$(grep -vc '^#' "$G/explain.tsv" | tr -d ' '); [ "$n" -ge 80 ]; ok 0 $? "at least 80 commands ($n)"

# --- explain
out=$(E tar -xzf a.tgz -C out)
has "Pack or unpack" "$out" "tar summary"; has "-x" "$out" "combined flags split"; has "gzip" "$out" "-z meaning"; has "change to this folder first" "$out" "-C"; has "a.tgz out" "$out" "arguments"
out=$(NIBRAS_LANG=az E ls); has "Faylları və qovluqları göstərir" "$out" "az summary"; has "nümunələr" "$out" "az examples heading"
out=$(NIBRAS_LANG=ru E grep -rn x .); has "Ищет текст" "$out" "ru summary"
out=$(NIBRAS_LANG=ar E pwd); has "يطبع المجلد الحالي" "$out" "ar summary"
out=$(NIBRAS_LANG=tr E cd); has "Geçerli klasörü değiştirir" "$out" "tr summary"
out=$(E 'find . -name "*.py" | xargs grep -rn TODO'); has "Find files" "$out" "pipeline part 1"; has "Search text in files" "$out" "xargs hands over to grep"; has "show line numbers" "$out" "grep flags after xargs"
out=$(E git commit -am msg); has "Save staged changes" "$out" "two-word page"; has "also stage changed tracked files" "$out" "git -a"
out=$(E dd if=x of=/dev/sda bs=4M); has "OUTPUT file" "$out" "key= flags"; has "⚠" "$out" "danger note in explain"
out=$(E ls -la); hasnt "⚠" "$out" "no danger note for ls"
out=$(E nosuchcmd -x); has "no offline page" "$out" "unknown command"; E nosuchcmd >/dev/null; ok 2 $? "unknown command exits 2 (online fallback)"
out=$(E 13); has "rm -ri" "$out" "explain a number"; has "ask before each file" "$out" "number flags"
echo 'git status -sb' > "$HOME/.nibras/last-cmd"; out=$(E); has "Show changed files" "$out" "no args = last command"
out=$(E ls --color=auto); has "--color=auto" "$out" "--x=y flag shown"

# --- guard: rules
chk() { GU --check "$@" >/dev/null 2>&1 && echo bad || echo fine; }
ok bad "$(chk rm -rf /)" "rm -rf /"; ok bad "$(chk rm -rf "$HOME")" "rm -rf home"; ok bad "$(chk rm -fr /sdcard/)" "rm -fr /sdcard/"
ok bad "$(chk rm -R --verbose /etc)" "rm -R /etc"; ok bad "$(chk rm -r --no-preserve-root /x)" "--no-preserve-root"
ok fine "$(chk rm -rf build)" "rm -rf build is fine"; ok fine "$(chk rm -f /)" "rm without -r"; ok fine "$(chk rm -- -r)" "file named -r"
ok bad "$(cd "$HOME" && chk rm -rf .)" "rm -rf . in home"; ok fine "$(mkdir -p "$HOME/p" && cd "$HOME/p" && chk rm -rf .)" "rm -rf . in a project"
ok bad "$(chk dd if=a of=/dev/block/sda)" "dd to a device"; ok fine "$(chk dd if=/dev/zero of=x.img)" "dd to a file"; ok fine "$(chk dd if=a of=/dev/null)" "dd to /dev/null"
ok bad "$(chk mkfs.ext4 /dev/x)" "mkfs"
ok bad "$(chk chmod -R 777 /)" "chmod -R /"; ok fine "$(chk chmod -R 755 site)" "chmod -R on a project"; ok fine "$(chk chmod 777 /)" "chmod without -R"
ok bad "$(chk chown -R u /usr)" "chown -R /usr"
ok bad "$(chk mv a /dev/null)" "mv to /dev/null"
ok bad "$(chk git push --force)" "git push --force"; ok bad "$(chk git push origin +main)" "git push +branch"; ok fine "$(chk git push --force-with-lease)" "--force-with-lease"; ok fine "$(chk git push)" "git push"
ok bad "$(chk git reset --hard HEAD~1)" "git reset --hard"; ok fine "$(chk git reset HEAD~1)" "git reset"
ok bad "$(chk git clean -fdx)" "git clean -fdx"; ok fine "$(chk git clean -n)" "git clean -n"
ok bad "$(chk git -C repo branch -D old)" "git -C x branch -D"; ok fine "$(chk git branch -d old)" "branch -d"
out=$(GU --line 'cd x && rm -rf ~'); has "rm_all" "$out" "--line finds the dangerous part"; GU --line 'ls | grep x' >/dev/null; ok 1 $? "--line safe"
# --- guard: asking
printf 'yes\n' | GU --ask rm -rf / 2>/dev/null; ok 0 $? "yes runs"
printf 'y\n' | GU --ask rm -rf / 2>/dev/null; ok 1 $? "y is not enough"
printf 'bəli\n' | GU --ask rm -rf / 2>/dev/null; ok 0 $? "bəli runs"
printf '\n' | GU --ask rm -rf / 2>/dev/null; ok 1 $? "empty answer does not run"
GU --ask rm -rf build </dev/null 2>/dev/null; ok 0 $? "safe commands never ask"
out=$(printf 'no\n' | NIBRAS_LANG=az GU --ask rm -rf / 2>&1); has "HƏR ŞEYİ" "$out" "az warning"
GU off >/dev/null; GU --ask rm -rf / </dev/null 2>/dev/null; ok 0 $? "guard off: no question"; has "off" "$(GU status)" "status off"
GU on >/dev/null; GU --ask rm -rf / </dev/null 2>/dev/null; ok 1 $? "guard on again"
# --- the interactive functions from profile.sh (run with stubs)
sed -n '/^case \$- in \*i\*)/,/^;; esac/p' "$G/profile.sh" | sed '1d;$d' > "$W/fns.sh"
ok 7 "$(grep -c '() {' "$W/fns.sh" | tr -d ' ')" "profile.sh defines 7 guard functions"
out=$(printf 'no\n' | $SH -c ". '$W/fns.sh'; rm -r '$HOME'; echo rc=\$?" 2>&1); has "rc=1" "$out" "rm -r (single flag) is caught too"
out=$(printf 'no\n' | $SH -c ". '$W/fns.sh'; chmod -R 700 /; echo rc=\$?" 2>&1); has "rc=1" "$out" "chmod -R / is caught"
mkdir -p "$W/victim"; : > "$W/victim/f"
out=$(cd "$W" && printf 'no\n' | $SH -c ". '$W/fns.sh'; rm -rf '$HOME'; echo rc=\$?" 2>&1); has "rc=1" "$out" "rm function refuses without yes"; [ -d "$HOME" ]; ok 0 $? "home still there"
out=$($SH -c ". '$W/fns.sh'; rm -rf '$W/victim'; echo rc=\$?" 2>&1 </dev/null); has "rc=0" "$out" "rm function lets a normal rm -rf through"; [ ! -d "$W/victim" ]; ok 0 $? "normal rm really ran"

# --- n keep / n why
echo 'du -sh .' > "$HOME/.nibras/last-cmd"
out=$($SH "$G/nibras-num" keep); has "Saved: 59" "$out" "n keep uses the next free number"; has "du -sh ." "$($SH "$G/nibras-num" show 59)" "kept command"
$SH "$G/nibras-num" keep 90 -l Mine -c -- git status >/dev/null; out=$($SH "$G/nibras-num" show 90); has "Mine ⚠" "$out" "keep with label and -c"; has "git status" "$out" "keep with an explicit command"
out=$($SH "$G/nibras-num" keep 90 2>&1); has "already used" "$out" "keep refuses a used number"
rm -f "$HOME/.nibras/last-cmd"; out=$(HISTFILE= $SH "$G/nibras-num" keep 91 2>&1); has "No last command" "$out" "nothing to keep"
out=$($SH "$G/nibras-num" why 6); has "long list" "$out" "n why explains a number"

echo "explain-guard-test ($SH): $((total - fail))/$total passed"
[ "$fail" -eq 0 ]
