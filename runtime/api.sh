#!/bin/bash
cd "$(dirname "$0")"
umask 077
exec env -i HOME="$HOME" PATH=/usr/bin:/bin LANG=en_US.UTF-8 DATABASE_HOST=127.0.0.1 DATABASE_PORT=13354 DATABASE_PWD="$(cat dbkey)" ./amazon-corretto-17.jdk/Contents/Home/bin/java -Xmx640m -jar ../jinbooks/jinbooks/jinbooks-web/build/libs/jinbooks-boot*.jar --local.erp.enabled=true --server.address=127.0.0.1 --logging.level.com.jinbooks=WARN
