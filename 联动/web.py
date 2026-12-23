import frappe.app
from werkzeug.serving import run_simple
frappe.app._site='erp.localhost'
run_simple('127.0.0.1',18001,frappe.app.application_with_statics(),threaded=True,use_debugger=False,use_reloader=False)
