#!/bin/bash
cd "$(dirname "$0")"/../jinbooks/jinbooks-ui
exec /usr/local/bin/node --dns-result-order=ipv4first node_modules/vite/bin/vite.js --host 127.0.0.1 --strictPort
