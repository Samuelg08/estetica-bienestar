import { defineConfig } from 'vite'
import type { Plugin } from 'vite'
import { svelte } from '@sveltejs/vite-plugin-svelte'
import tailwindcss from '@tailwindcss/vite'

const RUTA_SPA_PROTEGIDA = /^\/(?:catalog|catalogo|providers|proveedores|provider|proveedor|services|servicios|service|servicio|solicitar-recuperacion|restablecer-password)(?:\/|$)/i

function spaRutasConPuntoPlugin(): Plugin {
  const reescribir = (req: { method?: string; url?: string; headers?: Record<string, string | string[] | undefined> }, _res: unknown, next: () => void) => {
    const metodo = req.method?.toUpperCase()
    const url = req.url?.split('?')[0] ?? ''
    const acepta = String(req.headers?.accept ?? '')
    if (
      (metodo === 'GET' || metodo === 'HEAD') &&
      !url.startsWith('/api/') &&
      RUTA_SPA_PROTEGIDA.test(url) &&
      (acepta.includes('text/html') || acepta.includes('*/*') || acepta === '')
    ) {
      req.url = '/index.html'
    }
    next()
  }

  return {
    name: 'aura-spa-fallback',
    configureServer(server) {
      server.middlewares.use(reescribir)
    },
    configurePreviewServer(server) {
      server.middlewares.use(reescribir)
    }
  }
}

export default defineConfig({
  plugins: [
    spaRutasConPuntoPlugin(),
    svelte(),
    tailwindcss()
  ],
  server: {
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true
      }
    }
  }
})