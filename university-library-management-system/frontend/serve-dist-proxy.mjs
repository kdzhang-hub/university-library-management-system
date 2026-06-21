import http from 'node:http'
import { createReadStream, existsSync } from 'node:fs'
import { stat } from 'node:fs/promises'
import path from 'node:path'
import { fileURLToPath } from 'node:url'

const __dirname = path.dirname(fileURLToPath(import.meta.url))
const distDir = path.join(__dirname, 'dist')
const port = Number(process.env.PORT || 5173)
const backendUrl = new URL(process.env.BACKEND_URL || 'http://127.0.0.1:8080')

const mimeTypes = {
  '.html': 'text/html; charset=utf-8',
  '.js': 'application/javascript; charset=utf-8',
  '.css': 'text/css; charset=utf-8',
  '.json': 'application/json; charset=utf-8',
  '.png': 'image/png',
  '.jpg': 'image/jpeg',
  '.jpeg': 'image/jpeg',
  '.svg': 'image/svg+xml',
  '.ico': 'image/x-icon',
  '.woff': 'font/woff',
  '.woff2': 'font/woff2'
}

function proxyApi(req, res) {
  const proxyReq = http.request(
    {
      hostname: backendUrl.hostname,
      port: backendUrl.port || (backendUrl.protocol === 'https:' ? 443 : 80),
      protocol: backendUrl.protocol,
      path: req.url,
      method: req.method,
      headers: req.headers
    },
    (proxyRes) => {
      res.writeHead(proxyRes.statusCode || 502, proxyRes.headers)
      proxyRes.pipe(res)
    }
  )

  proxyReq.on('error', () => {
    res.writeHead(502, { 'Content-Type': 'application/json; charset=utf-8' })
    res.end(JSON.stringify({ code: 500, message: '后端服务暂未启动', data: null }))
  })

  req.pipe(proxyReq)
}

async function serveStatic(req, res) {
  const rawPath = decodeURIComponent((req.url || '/').split('?')[0])
  const relativePath = rawPath.replace(/^[/\\]+/, '')
  let filePath = path.resolve(distDir, relativePath)
  const allowedRoot = distDir + path.sep
  if (filePath !== distDir && !filePath.startsWith(allowedRoot)) {
    res.writeHead(403, { 'Content-Type': 'text/plain; charset=utf-8' })
    res.end('Forbidden')
    return
  }

  try {
    const info = await stat(filePath)
    if (info.isDirectory()) filePath = path.join(filePath, 'index.html')
  } catch {
    filePath = path.join(distDir, 'index.html')
  }

  if (!existsSync(filePath)) {
    res.writeHead(404, { 'Content-Type': 'text/plain; charset=utf-8' })
    res.end('Not found')
    return
  }

  const ext = path.extname(filePath).toLowerCase()
  res.writeHead(200, { 'Content-Type': mimeTypes[ext] || 'application/octet-stream' })
  createReadStream(filePath).pipe(res)
}

http
  .createServer((req, res) => {
    if ((req.url || '').startsWith('/api/')) {
      proxyApi(req, res)
      return
    }
    serveStatic(req, res)
  })
  .listen(port, '127.0.0.1', () => {
    console.log(`前端已启动：http://127.0.0.1:${port}`)
  })
