# Commands that must change this Android shell. $NB is ~/bin.
jump() { if [ $# -eq 0 ]; then sh "$NB/nibras-work" jump; return; fi; d=$(sh "$NB/nibras-work" jump-path "$1") || return 1; cd "$d"; }
goto() { d=$(sh "$NB/nibras-work" goto-path "${1:?name}") || return 1; cd "$d"; }
dotenv() {
  if [ "${1:-}" = lock ] || [ "${1:-}" = unlock ]; then sh "$NB/nibras-work" dotenv "$1"; return; fi
  [ -f "${1:-.env}" ] || { echo "no ${1:-.env}"; return 1; }
  while IFS= read -r line; do
    case "$line" in [A-Za-z_]*=*) export "$line" ;; esac
  done <<EOF
$(sh "$NB/nibras-work" dotenv-print "${1:-.env}")
EOF
  echo "✓"
}
again() { line=$(sh "$NB/nibras-work" again-line) || return 1; printf '%s\n' "$line"; sh "$NB/nibras-api" work confirm "Run again?" >/dev/null || return 1; eval "$line"; }
clone() { git clone "$@" || return; last=; for a in "$@"; do last=$a; done; if [ -d "$last" ]; then cd "$last"; return; fi; base=$(basename "$last" .git); [ -d "$base" ] && cd "$base"; }
palette() { c=$(sh "$NB/nibras-work" palette-pick) || return 1; "$c"; }
incognito() { export NIBRAS_INCOGNITO=1 HISTFILE=/dev/null; if [ -n "${NIBRAS_SESSION:-}" ]; then : > "$HOME/.nibras-incognito-$NIBRAS_SESSION"; fi; echo "this session is not saved and not written to history"; }

# nibras-show is a bundled pack. The file is copied to $HOME/bin only after
# `pkg install nibras-show`. This function is always defined so the same-line
# `pkg install nibras-show -y && nibras-show` works in the Android shell, where
# exec() of files in app storage is blocked.
nibras-show() {
  if [ -f "$HOME/bin/nibras-show" ]; then
    sh "$HOME/bin/nibras-show" "$@"
  else
    echo "pkg: nibras-show is not installed yet. Run:  pkg install nibras-show -y"
    return 1
  fi
}


# Numbered commands (n 5, n 2 vim). Runs in this shell so cd works.
n() {
  case "${1:-}" in
    ''|*[!0-9]*) sh "$NB/nibras-num" "$@"; return $? ;;
  esac
  __nl=$(sh "$NB/nibras-num" --line "$@") || return $?
  [ -n "$__nl" ] || return 0
  printf '\033[2m→ %s\033[0m\n' "$__nl"
  eval "$__nl"
}

# Offline explain and the safety guard (asks before rm -rf ~, dd to a device, git push --force …).
explain() { sh "$NB/nibras-explain" "$@"; }
guard() { sh "$NB/nibras-guard" "$@"; }
rm() { case " $* " in *" -"[rR]*|*" -"[!-]*[rR]*|*" --recursive"*|*--no-preserve-root*) sh "$NB/nibras-guard" --ask rm "$@" || return 1 ;; esac; command rm "$@"; }
dd() { case " $* " in *of=/dev/*) sh "$NB/nibras-guard" --ask dd "$@" || return 1 ;; esac; command dd "$@"; }
chmod() { case " $* " in *" -"R*|*" -"[!-]*R*|*" --recursive"*) sh "$NB/nibras-guard" --ask chmod "$@" || return 1 ;; esac; command chmod "$@"; }
chown() { case " $* " in *" -"R*|*" -"[!-]*R*|*" --recursive"*) sh "$NB/nibras-guard" --ask chown "$@" || return 1 ;; esac; command chown "$@"; }
mv() { case " $* " in *" /dev/null "*) sh "$NB/nibras-guard" --ask mv "$@" || return 1 ;; esac; command mv "$@"; }
git() { case "${1:-}" in push|reset|clean|branch) sh "$NB/nibras-guard" --ask git "$@" || return 1 ;; esac; command git "$@"; }
