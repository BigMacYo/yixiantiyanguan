const fs = require('fs');
const http = require('http');
const path = require('path');

const PORT = 10011;
const BACKEND = { host: '127.0.0.1', port: 10010 };
const ROOT = path.join(__dirname, 'public');
const VENDOR = {
  '/vendor/vue/vue.js': path.join(__dirname, 'node_modules/vue/dist/vue.js'),
  '/vendor/element-ui/index.css': path.join(__dirname, 'node_modules/element-ui/lib/theme-chalk/index.css'),
  '/vendor/element-ui/index.js': path.join(__dirname, 'node_modules/element-ui/lib/index.js'),
  '/vendor/axios/axios.min.js': path.join(__dirname, 'node_modules/axios/dist/axios.min.js'),
  '/vendor/echarts/echarts.min.js': path.join(__dirname, 'node_modules/echarts/dist/echarts.min.js')
};

function contentType(filePath) {
  if (filePath.endsWith('.html')) return 'text/html; charset=utf-8';
  if (filePath.endsWith('.js')) return 'application/javascript; charset=utf-8';
  if (filePath.endsWith('.css')) return 'text/css; charset=utf-8';
  if (filePath.endsWith('.json')) return 'application/json; charset=utf-8';
  if (filePath.endsWith('.svg')) return 'image/svg+xml';
  return 'application/octet-stream';
}

function sendFile(res, filePath) {
  fs.readFile(filePath, (error, data) => {
    if (error) {
      res.writeHead(404, { 'Content-Type': 'text/plain; charset=utf-8' });
      res.end('Not found');
      return;
    }
    res.writeHead(200, { 'Content-Type': contentType(filePath) });
    res.end(data);
  });
}

function proxyApi(req, res) {
  const options = {
    hostname: BACKEND.host,
    port: BACKEND.port,
    path: req.url,
    method: req.method,
    headers: req.headers
  };
  const proxy = http.request(options, backendRes => {
    res.writeHead(backendRes.statusCode || 500, backendRes.headers);
    backendRes.pipe(res);
  });
  proxy.on('error', error => {
    res.writeHead(502, { 'Content-Type': 'application/json; charset=utf-8' });
    res.end(JSON.stringify({ success: false, message: `后端未启动：${error.message}` }));
  });
  req.pipe(proxy);
}

const server = http.createServer((req, res) => {
  const urlPath = decodeURIComponent(req.url.split('?')[0]);
  if (urlPath.startsWith('/api/')) {
    proxyApi(req, res);
    return;
  }
  if (urlPath === '/favicon.ico') {
    res.writeHead(204);
    res.end();
    return;
  }
  if (urlPath.startsWith('/vendor/element-ui/fonts/')) {
    sendFile(res, path.join(__dirname, 'node_modules/element-ui/lib/theme-chalk/fonts', path.basename(urlPath)));
    return;
  }
  if (VENDOR[urlPath]) {
    sendFile(res, VENDOR[urlPath]);
    return;
  }
  const safePath = path.normalize(urlPath).replace(/^(\.\.[/\\])+/, '');
  const filePath = path.join(ROOT, safePath === '/' ? 'index.html' : safePath);
  sendFile(res, filePath);
});

server.listen(PORT, () => {
  console.log(`yxtyg-web running at http://localhost:${PORT}`);
});
