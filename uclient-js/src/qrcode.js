import { createRuntime, URL } from './runtime.js'

export function createUserverQrCode(options = {}) {
  const runtime = createRuntime(options)
  if (!runtime.origin) {
    throw new Error('baseUrl is required outside a browser')
  }

  function qrCodeUrl(content, { style = 'a2', background = 'opaque' } = {}) {
    if (typeof content !== 'string' || !content.trim()) {
      throw new Error('QR code content is required')
    }
    if (style !== 'a1' && style !== 'a2') {
      throw new Error('QR code style must be a1 or a2')
    }
    if (background !== 'opaque' && background !== 'transparent') {
      throw new Error('QR code background must be opaque or transparent')
    }

    const url = new URL('/api/qrcode.png', runtime.origin)
    url.searchParams.set('content', content)
    url.searchParams.set('style', style)
    url.searchParams.set('background', background)
    return url.toString()
  }

  async function generateQrCode(content, { signal, ...qrOptions } = {}) {
    const result = await runtime.fetchBinary(qrCodeUrl(content, qrOptions), {
      credentials: 'omit',
      headers: { Accept: 'image/png' },
      signal,
    })
    if (!result.ok) {
      throw new Error('QR code request failed (HTTP ' + result.status + ')')
    }
    if (result.headers.get('content-type')?.split(';', 1)[0].trim().toLowerCase() !== 'image/png') {
      throw new Error('QR code response must be image/png')
    }
    return result.arrayBuffer()
  }

  return Object.freeze({ qrCodeUrl, generateQrCode })
}
