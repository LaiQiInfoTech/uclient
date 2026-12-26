import { describe, expect, it, vi } from 'vitest'
import { createShellLogin } from '../src/shell-login.js'

function setup() {
    const host = new EventTarget()
    const storage = new Map<string, string>()
    const bridge = {
        callbackScheme: 'webshell.example.app',
        returnedSession: vi.fn<() => string | null>().mockReturnValue(null),
        openBrowser: vi.fn().mockResolvedValue(undefined),
        cancel: vi.fn(),
    }
    const replace = vi.fn()
    const reportError = vi.fn()
    Object.assign(host, {
        crypto: globalThis.crypto,
        location: { href: 'https://app.example.test/#/login', replace },
        localStorage: {
            getItem: (key: string) => storage.get(key) ?? null,
            setItem: (key: string, value: string) => storage.set(key, value),
            removeItem: (key: string) => storage.delete(key),
        },
        web_shell: { userver: { auth: bridge } },
        reportError,
    })
    const createLoginSession = vi.fn().mockResolvedValue('session-1')
    const consumeLoginSession = vi.fn().mockResolvedValue(undefined)
    const connect = () => createShellLogin(host, 'auth-shell-52', createLoginSession, consumeLoginSession)
    return { bridge, connect, consumeLoginSession, createLoginSession, replace, reportError, storage }
}

describe('Web Shell browser login', () => {
    it('redeems only the matching callback, including after a cold restart', async () => {
        const { bridge, connect, consumeLoginSession, createLoginSession, replace, storage } = setup()
        const login = connect()
        const returnTo = 'https://app.example.test/#/order/order-1'
        await login.open('https://accounts.example.test/login?id=52', returnTo)
        const [url, sessionId] = bridge.openBrowser.mock.calls[0]
        expect(new URL(url).searchParams.get('shellSession')).toBe('session-1')
        expect(new URL(url).searchParams.get('shellScheme')).toBe(bridge.callbackScheme)
        expect(sessionId).toBe('session-1')
        expect(createLoginSession).toHaveBeenCalledWith(expect.stringMatching(/^[\w-]{43}$/))
        bridge.returnedSession.mockReturnValue('unrelated')
        await login.resume()
        expect(consumeLoginSession).not.toHaveBeenCalled()
        login.dispose()
        bridge.returnedSession.mockReturnValue(sessionId)
        const restarted = connect()
        await restarted.resume()
        expect(consumeLoginSession).toHaveBeenCalledWith(sessionId, expect.stringMatching(/^[\w-]{43}$/))
        expect(bridge.cancel).toHaveBeenCalledTimes(1)
        expect(replace).toHaveBeenCalledWith(returnTo)
        expect(storage.size).toBe(0)
        restarted.dispose()
    })

    it('clears an expired or rejected handoff and rejects a cross-origin return', async () => {
        const { bridge, connect, consumeLoginSession, storage } = setup()
        const login = connect()
        const endpoint = 'https://accounts.example.test/login?id=52'
        const returnTo = 'https://app.example.test/#/'
        await expect(login.open(endpoint, 'https://unrelated.example/')).rejects.toThrow()
        bridge.openBrowser.mockRejectedValueOnce(new Error('cannot open'))
        await expect(login.open(endpoint, returnTo)).rejects.toThrow('cannot open')
        expect(storage.size).toBe(0)
        await login.open(endpoint, returnTo)
        storage.set('auth-shell-52', JSON.stringify({...JSON.parse(storage.get('auth-shell-52')!), expiresAt: 1}))
        bridge.returnedSession.mockReturnValue('session-1')
        await login.resume()
        expect(consumeLoginSession).not.toHaveBeenCalled()
        expect(storage.size).toBe(0)
        login.dispose()
    })
})
