import frappe
frappe.init(site='erp.localhost',sites_path='.')
frappe.connect()
frappe.set_user('Administrator')
from frappe.desk.page.setup_wizard.setup_wizard import setup_complete
from datetime import date
yr=date.today().year
try:
 print(setup_complete(dict(language='简体中文',country='China',timezone='Asia/Shanghai',currency='CNY',company_name='联动演示商贸',company_abbr='LD',chart_of_accounts='小企业会计准则(2024)',fy_start_date=f'{yr}-01-01',fy_end_date=f'{yr}-12-31',domain='Distribution',enable_telemetry=0)))
 frappe.db.set_single_value('System Settings','language','zh')
 frappe.db.set_value('User','Administrator','language','zh')
 frappe.db.commit()
 print(frappe.get_all('Company',fields=['name','default_inventory_account','default_receivable_account','default_income_account','default_expense_account','default_payable_account','stock_adjustment_account','stock_received_but_not_billed']))
finally:frappe.destroy()
