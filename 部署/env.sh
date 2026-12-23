export BASE=$HOME/jin-local
export PATH=$BASE/bin:$BASE/node_modules/.bin:$BASE/deps/bin:$BASE/bench/env/bin:/usr/local/bin:/usr/bin:/bin:/usr/sbin:/sbin
export FRAPPE_SITE=erp.localhost
cd "$BASE/bench/sites"
bench(){ python -m frappe.utils.bench_helper frappe "$@"; }
