#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")/.."
base="$HOME/jin-local"
test -d "$base/bench/apps/erpnext_china/erpnext_china" || { echo '请先按 README 准备本机 Bench 环境'; exit 1; }
test -d jinbooks/jinbooks/jinbooks-web || { echo '请先执行 git submodule update --init'; exit 1; }
install -m 644 联动/ErpBridge.java jinbooks/jinbooks/jinbooks-web/src/main/java/com/jinbooks/ErpBridge.java
install -m 644 联动/local_bridge.py "$base/bench/apps/erpnext_china/erpnext_china/local_bridge.py"
patchfile="$PWD/部署/realtime.patch"
if ! git -C "$base/bench/apps/frappe" apply --reverse --check "$patchfile" 2>/dev/null; then
 git -C "$base/bench/apps/frappe" apply "$patchfile"
fi
bash runtime/build.sh
