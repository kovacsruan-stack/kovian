import { createServer } from 'node:http'
import { readFile } from 'node:fs/promises'
import { extname, join, normalize, relative, sep } from 'node:path'

const port = Number(process.env.PORT || 8080)
const root = join(process.cwd(), 'public', 'app')
const apiBase = (process.env.KOVI_API_URL || 'https://kovi-ai-production.up.railway.app').replace(/\/$/, '')
const mime = {
  '.html': 'text/html; charset=utf-8',
  '.js': 'text/javascript; charset=utf-8',
  '.css': 'text/css; charset=utf-8',
  '.svg': 'image/svg+xml',
  '.png': 'image/png',
  '.ico': 'image/x-icon',
  '.webmanifest': 'application/manifest+json',
}

async function proxy(req, res) {
  const target = new URL(req.url || '/', apiBase)
  const headers = new Headers()
  for (const [key, value] of Object.entries(req.headers)) {
    if (value && key !== 'host') headers.set(key, Array.isArray(value) ? value.join(',') : value)
  }

  const body = req.method === 'GET' || req.method === 'HEAD' ? undefined : req

  try {
    const response = await fetch(target, {
      method: req.method,
      headers,
      body,
      duplex: body ? 'half' : undefined,
    })

    res.statusCode = response.status
    response.headers.forEach((value, key) => res.setHeader(key, value))
    res.end(Buffer.from(await response.arrayBuffer()))
  } catch {
    res.statusCode = 502
    res.setHeader('content-type', 'application/json; charset=utf-8')
    res.end(JSON.stringify({ error: 'UPSTREAM_UNAVAILABLE' }))
  }
}

const server = createServer(async (req, res) => {
  const url = new URL(req.url || '/', `http://${req.headers.host || 'localhost'}`)

  if (url.pathname === '/health') {
    res.statusCode = 200
    res.setHeader('content-type', 'application/json; charset=utf-8')
    res.setHeader('cache-control', 'no-store')
    return res.end(JSON.stringify({ status: 'UP', service: 'kovi-ai-web' }))
  }

  if (url.pathname.startsWith('/v1/')) return proxy(req, res)

  let pathname = url.pathname
  if (pathname === '/') pathname = '/index.html'
  else if (pathname === '/app' || pathname === '/app/') pathname = '/index.html'
  else if (pathname.startsWith('/app/')) pathname = pathname.slice('/app'.length)
  else pathname = '/index.html'

  const safePath = normalize(pathname).replace(/^([/\\])+/, '')
  const file = join(root, safePath)
  const pathRelativeToRoot = relative(root, file)

  if (pathRelativeToRoot === '..' || pathRelativeToRoot.startsWith(`..${sep}`) || pathRelativeToRoot.includes(`..${sep}`)) {
    res.statusCode = 400
    return res.end('Bad request')
  }

  try {
    const data = await readFile(file)
    res.statusCode = 200
    res.setHeader('content-type', mime[extname(file).toLowerCase()] || 'application/octet-stream')
    res.setHeader(
      'cache-control',
      pathname.endsWith('.html') ? 'no-cache' : 'public, max-age=31536000, immutable',
    )
    res.end(data)
  } catch {
    try {
      const data = await readFile(join(root, 'index.html'))
      res.statusCode = 200
      res.setHeader('content-type', mime['.html'])
      res.end(data)
    } catch {
      res.statusCode = 500
      res.end('Frontend unavailable')
    }
  }
})

server.listen(port, '0.0.0.0', () => console.log(`KOVI static frontend listening on ${port}`))
