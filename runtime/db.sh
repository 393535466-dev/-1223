#!/bin/bash
cd "$(dirname "$0")"
exec mysql/bin/mysqld --no-defaults --basedir="$PWD/mysql" --datadir="$PWD/data" --socket="$PWD/db.sock" --port=13354 --bind-address=127.0.0.1 --mysqlx=OFF --secure-file-priv=NULL --lower-case-table-names=2
