#!/bin/bash
cd ~/jin-local
export DYLD_LIBRARY_PATH="$PWD/dylib:$PWD/db/lib"
exec db/bin/mariadbd --no-defaults --basedir="$PWD/db" --datadir="$PWD/data" --socket="$PWD/m.sock" --pid-file="$PWD/m.pid" --port=13356 --bind-address=127.0.0.1 --character-set-server=utf8mb4 --collation-server=utf8mb4_unicode_ci --lower-case-table-names=2 --skip-name-resolve --local-infile=0
