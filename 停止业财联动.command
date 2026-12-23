#!/bin/bash
cd "$(dirname "$0")" || exit 1
exec "$HOME/jin-local/bench/env/bin/python" 联动/control.py stop "$@"
