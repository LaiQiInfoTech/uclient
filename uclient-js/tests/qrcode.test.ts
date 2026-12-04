import { afterEach, describe, expect, it, vi } from 'vitest'
import { createUserverQrCode } from '@laiqi/uclient-js'

afterEach(() => vi.unstubAllGlobals())

const png = Uint8Array.of(137, 80, 78, 71, 13, 10, 26, 10).buffer

describe('public QR code client', () => {
  it('uses the browser origin and preserves the full content and defaults', () => {
    vi.stubGlobal('window', { location: { origin: 'https://browser.example' } })
    const ux = createUserverQrCode()
    const content = '商品 二维码：https://example.test/?x=1+2#设置'
    const url = new URL(ux.qrCodeUrl(content))

    expect(url.origin).toBe('https://browser.example')
    expect(url.pathname).toBe('/api/qrcode.png')
    expect(Object.fromEntries(url.searchParams)).toEqual({ content, style: 'a2', background: 'opaque' })
  })

  it('fetches binary PNG without authentication and accepts explicit styles', async () => {
    vi.stubGlobal('uni', undefined)
    const fetch = vi.fn(async () => new Response(png, { headers: { 'Content-Type': 'image/png' } }))
    const ux = createUserverQrCode({ baseUrl: 'https://backend.example/app', fetch })
    const controller = new AbortController()

    await expect(ux.generateQrCode('订单', {
      style: 'a1', background: 'transparent', signal: controller.signal,
    })).resolves.toEqual(png)
    expect(fetch).toHaveBeenCalledWith(ux.qrCodeUrl('订单', { style: 'a1', background: 'transparent' }),
      expect.objectContaining({ credentials: 'omit', signal: controller.signal }))
  })

  it('requests raw ArrayBuffer in UniApp without using browser fetch', async () => {
    const browserFetch = vi.fn()
    const request = vi.fn(({ success }) => success({ statusCode: 200, header: { 'Content-Type': 'image/png' }, data: png }))
    vi.stubGlobal('window', undefined)
    vi.stubGlobal('fetch', browserFetch)
    vi.stubGlobal('uni', { request })

    const ux = createUserverQrCode({ baseUrl: 'https://app.example' })
    await expect(ux.generateQrCode('a + b')).resolves.toEqual(png)
    expect(request).toHaveBeenCalledWith(expect.objectContaining({
      url: ux.qrCodeUrl('a + b'), responseType: 'arraybuffer', dataType: 'text', withCredentials: false,
    }))
    expect(browserFetch).not.toHaveBeenCalled()
  })

  it('rejects invalid content and does not return error pages as PNG', async () => {
    const fetch = vi.fn()
      .mockResolvedValueOnce(new Response('{}', { status: 400, headers: { 'Content-Type': 'application/json' } }))
      .mockResolvedValueOnce(new Response('<html>', { headers: { 'Content-Type': 'text/html' } }))
    const ux = createUserverQrCode({ baseUrl: 'https://backend.example', fetch })

    expect(() => ux.qrCodeUrl(' ')).toThrow('content')
    await expect(ux.generateQrCode('value')).rejects.toThrow('400')
    await expect(ux.generateQrCode('value')).rejects.toThrow('image/png')
  })
})
