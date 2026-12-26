import { afterEach, describe, expect, it, vi } from 'vitest'
import { connectUserverAuth, createUserverTracker } from '../src/index.js'
import { createRuntime } from '../src/runtime.js'

afterEach(() => vi.unstubAllGlobals())

describe('UniApp runtime through the shared SDK entry', () => {
  it('does not send a request that was already aborted', async () => {
    const request = vi.fn()
    vi.stubGlobal('window', undefined)
    vi.stubGlobal('uni', { request })
    const controller = new AbortController()
    controller.abort()
    await expect(createRuntime({ baseUrl: 'https://example.com' }).fetch('/api/order', { signal: controller.signal }))
      .rejects.toMatchObject({ name: 'AbortError' })
    expect(request).not.toHaveBeenCalled()
  })

  it('preserves a Request object when translating it to UniApp', async () => {
    const request = vi.fn(({ success }) => success({ statusCode: 200, header: {}, data: 'ok' }))
    vi.stubGlobal('uni', { request })
    const input = new Request('https://example.com/api/order', { method: 'POST', headers: { 'content-type': 'application/json' }, body: '{"quantity":1}' })
    await createRuntime({ baseUrl: 'https://example.com' }).fetch(input)
    expect(request).toHaveBeenCalledWith(expect.objectContaining({ method: 'POST', header: { 'content-type': 'application/json' } }))
    expect(new TextDecoder().decode(request.mock.calls[0][0].data)).toBe('{"quantity":1}')
  })
  it('uses UniApp ahead of browser fetch and resolves relative API paths', async () => {
    const fetcher = vi.fn()
    const request = vi.fn(({ success }) => success({ statusCode: 200, header: { 'Content-Type': 'application/json' }, data: { isf: false } }))
    vi.stubGlobal('fetch', fetcher)
    vi.stubGlobal('uni', { request })
    const tracker = createUserverTracker({ trackPath: '/api/userver/track', baseUrl: 'https://example.com' })
    await tracker.track('page.home.open')
    expect(fetcher).not.toHaveBeenCalled()
    expect(request).toHaveBeenCalledWith(expect.objectContaining({ url: 'https://example.com/api/userver/track', method: 'POST', data: JSON.stringify({ key: 'page.home.open' }) }))
  })

  it('signs in, renews credentials and signs out without browser globals', async () => {
    const storage = new Map<string, string>()
    const first = jwt(3600)
    const renewed = jwt(7200)
    const navigateTo = vi.fn()
    const request = vi.fn(({ url, header, success }) => {
      let data: unknown
      if (url.endsWith('/auth-bootstrap')) data = { websiteId: 1, userverOrigin: 'https://example.com', trackPath: '/api/userver/track', notificationDevicePath: '/api/userver/notification/device' }
      else if (url.endsWith('/login')) data = { accessToken: { accessToken: first }, user: { accessId: 'alice', nickname: '小明' } }
      else if (url.endsWith('/user-session')) data = { sessionId: 'one-time-session' }
      else if (url.endsWith('/user-session/one-time-session')) data = { auth: { accessToken: {accessToken: first}, user: {accessId: 'alice', nickname: '小明'} } }
      else {
        expect(header['access-authorization']).toBe(first)
        success({ statusCode: 200, header: { 'Content-Type': 'application/json' }, data: { isf: false, data: { ok: true }, att: [{ type: 'ACCESS_TOKEN', value: renewed }] } })
        return
      }
      success({ statusCode: 200, header: { 'Content-Type': 'application/json' }, data: { isf: false, data } })
    })
    vi.stubGlobal('window', undefined)
    vi.stubGlobal('fetch', undefined)
    vi.stubGlobal('Headers', undefined)
    vi.stubGlobal('Response', undefined)
    vi.stubGlobal('atob', undefined)
    vi.stubGlobal('uni', {
      request, navigateTo,
      getStorageSync: (key: string) => storage.get(key) ?? '',
      setStorageSync: (key: string, value: string) => storage.set(key, value),
      removeStorageSync: (key: string) => storage.delete(key),
    })
    const { auth } = await connectUserverAuth({ site: 'site-a', appBasePath: '/m', baseUrl: 'https://example.com', loginPage: '/page/account/index' })
    expect(await auth.createLoginSession()).toBe('one-time-session')
    await auth.consumeLoginSession('one-time-session')
    expect(auth.getUserInfo()?.accessId).toBe('alice')
    await auth.signIn({ account: 'alice', password: 'test-password' })
    await auth.signIn({ authType: 'WECHAT_MINIAPP', appId: 'wx-host', code: 'wx-temporary-code' })
    expect(await auth.createWebSession()).toBe('one-time-session')
    await auth.refresh()
    const sent = request.mock.calls.map(([options]) => options as { url: string; data?: string })
    expect(sent.some(options => options.url.endsWith('/login') && JSON.parse(options.data || '{}').authType === 'WECHAT_MINIAPP')).toBe(true)
    expect(sent.some(options => options.url.endsWith('/login') && JSON.parse(options.data || '{}').appId === 'wx-host')).toBe(true)
    expect(sent.some(options => options.url.endsWith('/login') && JSON.parse(options.data || '{}').sessionId === 'one-time-session' && JSON.parse(options.data || '{}').token === first)).toBe(true)
    expect(sent.every(options => !options.url.includes(first))).toBe(true)
    expect(auth.getState().info?.nickname).toBe('小明')
    await auth.fetch('/api/orders')
    expect(storage.get('userver:1:access_token')).toBe(renewed)
    await auth.logout({ redirect: false })
    expect(auth.checkTokenStatus()).toBe('unauthenticated')
    auth.login()
    expect(navigateTo).toHaveBeenCalledWith(expect.objectContaining({ url: '/page/account/index' }))
    auth.dispose()
  })
})

function jwt(seconds: number) {
  return `header.${Buffer.from(JSON.stringify({ accessId: 'alice', exp: Math.floor(Date.now() / 1000) + seconds })).toString('base64url')}.signature`
}
