from pathlib import Path
import json,secrets,pymysql
base=Path.home()/'jin-local'
cfg=json.loads((base/'bench/sites/erp.localhost/site_config.json').read_text())
secret=base/'reader'
if not secret.exists():secret.write_text(secrets.token_hex(24));secret.chmod(0o600)
conn=pymysql.connect(host='127.0.0.1',port=13356,user='root',password=(base/'rootkey').read_text().strip(),database=cfg['db_name'])
with conn.cursor() as c:
 c.execute("CREATE USER IF NOT EXISTS 'jb_read'@'127.0.0.1' IDENTIFIED BY %s",(secret.read_text(),))
 c.execute("""CREATE OR REPLACE SQL SECURITY DEFINER VIEW jb_gl AS
 SELECT g.voucher_type kind,g.voucher_no ref,g.posting_date dt,g.is_cancelled cancelled,g.debit,g.credit,g.party,a.account_name account,a.account_currency currency,g.name entry_id
 FROM `tabGL Entry` g JOIN tabAccount a ON a.name=g.account
 WHERE g.company='联动演示商贸' AND g.voucher_type IN ('Purchase Receipt','Purchase Invoice','Sales Invoice','Delivery Note','Stock Entry','Stock Reconciliation')""")
 c.execute(f"GRANT SELECT ON `{cfg['db_name']}`.jb_gl TO 'jb_read'@'127.0.0.1'")
(base/'dbname').write_text(cfg['db_name'])
