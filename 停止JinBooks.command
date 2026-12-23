#!/bin/bash
cd "$(dirname "$0")" || exit
for port in 3154 2154 13354; do
 pid=$(lsof -nP -tiTCP:$port -sTCP:LISTEN)
 [[ -n "$pid" ]] || continue
 cwd=$(lsof -a -p "$pid" -d cwd -Fn |sed -n 's/^n//p')
 case "$cwd" in "$PWD/runtime"|"$PWD/runtime/data"|"$PWD/jinbooks/jinbooks-ui") kill "$pid"; sleep 2;; esac
done
