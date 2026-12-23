from pathlib import Path
import os,subprocess as sp,socket,time,sys,signal,json,urllib.request,fcntl
root=Path(__file__).resolve().parents[1]
base=Path.home()/'jin-local'
os.chdir(root)
os.umask(0o077)
lock=open(base/'start.lock','w')
fcntl.flock(lock,fcntl.LOCK_EX)
def port(p):
 try:
  with socket.create_connection(('127.0.0.1',p),timeout=.4):return True
 except OSError:return False
def wait(fn,label):
 for _ in range(160):
  if fn():return
  time.sleep(.5)
 raise RuntimeError(label+' 启动超时，查看 '+str(base/(label+'.log')))
def ours(pid):
 cmd=sp.getoutput('ps -p %d -o command='%pid)
 return ('frappe.utils.bench_helper' in cmd and str(base/'bench/sites') in sp.getoutput('lsof -a -p %d -d cwd -Fn'%pid)) or str(root/'联动') in cmd or ('apps/frappe/socketio.js' in cmd and str(base/'bench') in sp.getoutput('lsof -a -p %d -d cwd -Fn'%pid))
def service(label,cmd,p=None):
 pidfile=base/(label+'.pid')
 def running():
  if p:return port(p)
  if not pidfile.exists():return False
  return ours(int(pidfile.read_text()))
 if running():return
 with open(base/(label+'.log'),'ab') as log:
  proc=sp.Popen(cmd,stdin=sp.DEVNULL,stdout=log,stderr=log,start_new_session=True)
  pidfile.write_text(str(proc.pid))
 if p:wait(lambda:port(p),label)
 else:
  time.sleep(.8)
  if proc.poll() is not None:raise RuntimeError(label+' 退出，请查看日志')
 print('已启动',label,flush=True)
def stop(label):
 f=base/(label+'.pid')
 if not f.exists():return
 pid=int(f.read_text())
 cmd=sp.getoutput('ps -p %d -o command='%pid)
 if not ours(pid):return
 os.kill(pid,signal.SIGTERM)
 for _ in range(40):
  try:os.kill(pid,0)
  except ProcessLookupError:return
  time.sleep(.25)
def redis(p):
 return [str(base/'deps/bin/redis-cli'),'-p',str(p)]
if 'stop' in sys.argv:
 for name in ['proxy','web','scheduler','worker','realtime']:stop(name)
 sp.run(['/bin/bash','停止JinBooks.command'],check=True)
 for p in [16379,16380]:
  if port(p) and str(base/'redis') in sp.check_output(redis(p)+['config','get','dir'],text=True):
   sp.run(redis(p)+['shutdown','save'])
 if port(13356):sp.run(['联动/query','-e','shutdown'],check=True)
 sys.exit()
for p in [16379,16380]:
 if not port(p):sp.run([str(base/'deps/bin/redis-server'),'--bind','127.0.0.1','--port',str(p),'--dir',str(base/'redis'),'--dbfilename',str(p)+'.rdb','--daemonize','yes','--pidfile',str(base/'redis'/f'{p}.pid')],check=True)
 wait(lambda:port(p),str(p))
service('maria',['/bin/bash',str(base/'maria.sh')],13356)
service('db',['/bin/bash','runtime/db.sh'],13354)
service('api',['/bin/bash','runtime/api.sh'],2154)
service('ui',['/bin/bash','runtime/ui.sh'],3154)
for name,p in [('web',18001),('proxy',18000),('realtime',19000),('worker',None),('scheduler',None)]:
 service(name,['/bin/bash','联动/erp-services',name],p)
def check():
 try:
  for url in ['http://127.0.0.1:18000/api/method/ping','http://127.0.0.1:3154/jinbooks-api/login/get']:
   with urllib.request.urlopen(url,timeout=3) as r:json.load(r)
  f=base/'sync.json'
  return f.exists() and time.time()-f.stat().st_mtime<20
 except Exception:return False
wait(check,'api')
print((base/'sync.json').read_text()[:230])
if 'silent' not in sys.argv:
 sp.run(['open','http://127.0.0.1:18000/bridge'])
