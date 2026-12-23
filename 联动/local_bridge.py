from pathlib import Path
import json, frappe
@frappe.whitelist()
def status():
    if frappe.session.user!='Administrator':
        frappe.throw('仅限本地管理员', frappe.PermissionError)
    return json.loads((Path.home()/'jin-local/sync.json').read_text())
