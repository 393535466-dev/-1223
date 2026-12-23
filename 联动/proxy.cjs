const http=require('node:http'),fs=require('node:fs'),path=require('node:path');
const proxy=require(process.env.HOME+'/jin-local/node_modules/http-proxy').createProxyServer({});
const target=req=>({target:'http://127.0.0.1:'+(req.url.startsWith('/socket.io/')?'19000':'18001')});
proxy.on('error',(e,r,s)=>{if(s.writeHead)s.writeHead(502);s.end()});
const server=http.createServer((req,res)=>{
 if(req.headers.host!=='127.0.0.1:18000'){res.writeHead(400);res.end();return}
 if(req.url==='/bridge'){res.writeHead(200,{'Content-Type':'text/html;charset=utf-8','Cache-Control':'no-store'});res.end(fs.readFileSync(path.join(__dirname,'dashboard.html')));return}
 req.url=req.url.replace(/^\/assets\/\/assets\//,'/assets/');
 proxy.web(req,res,target(req));
});
server.on('upgrade',(req,s,h)=>{if(req.url.startsWith('/socket.io/')&&req.headers.origin==='http://127.0.0.1:18000')proxy.ws(req,s,h,target(req));else s.destroy()});
server.listen(18000,'127.0.0.1');
