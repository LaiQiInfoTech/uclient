export function createUserverAuth(config: Record<string, unknown>): UserverAuth

export interface UserverResponse {
  readonly ok: boolean
  readonly status: number
  readonly headers: Pick<Headers, "get">
  readonly body?: ReadableStream<Uint8Array> | null
  json(): Promise<any>
  text(): Promise<string>
  clone(): UserverResponse
}

export type UserverFetch = (...args: Parameters<typeof fetch>) => Promise<UserverResponse>

export function connectUserverAuth(options: ConnectUserverAuthOptions): Promise<UserverAuthConnection>

export function autoConnectUserverAuth(script: HTMLScriptElement | null): Promise<UserverAuth | null>

export type UserverDeviceIdentity = {
  deviceId: string
  provider: "fingerprintjs"
  providerVersion: string
}

export function getUserverDeviceIdentity(): Promise<UserverDeviceIdentity>

export function getUserverDeviceId(): Promise<string>

export type UserverNotificationBinding = {
  sync(): Promise<void>
  detach(): Promise<void>
  dispose(): void
}

export function createUserverNotificationBinding(config: Record<string, unknown>): UserverNotificationBinding

export type UserverBehavior = {
  key: string
}

export type UserverTrackingTransport = (
  trackPath: string,
  behavior: UserverBehavior
) => Promise<void>

export type UserverTracker = {
  track(key: string): Promise<void>
}

export function createUserverTracker(options: {
  trackPath: string
  baseUrl?: string
  transport?: UserverTrackingTransport
  fetch?: typeof fetch
}): UserverTracker

export type UserverQrCodeOptions = {
  style?: "a1" | "a2"
  background?: "opaque" | "transparent"
}

export type UserverQrCode = {
  qrCodeUrl(content: string, options?: UserverQrCodeOptions): string
  generateQrCode(content: string, options?: UserverQrCodeOptions & { signal?: AbortSignal }): Promise<ArrayBuffer>
}

export function createUserverQrCode(options?: { baseUrl?: string; fetch?: typeof fetch }): UserverQrCode

declare global {
  type UserverAuthUser = {
    accessId?: string
    username?: string
    nickname?: string
    avatar?: string
    email?: string
    phone?: string
    gender?: string
  }

  type UserverAuthState = {
    accessId?: string | null
    info: UserverAuthUser | null
    status: string
  }

  type UserverAuthStartResult = {
    handled: boolean
    redirect: string | null
    cleanUrl: string | null
    status?: string
  }

  type UserverAuth = {
    signIn(credentials: { authType?: 'PASSWORD'; account: string; password: string } | { authType: 'WECHAT_MINIAPP'; appId: string; code: string; sessionId?: string }): Promise<UserverAuthState>
    refresh(): Promise<UserverAuthState>
    createWebSession(): Promise<string>
    createLoginSession(codeChallenge?: string): Promise<string>
    consumeLoginSession(sessionId: string, codeVerifier?: string): Promise<UserverAuthState>
    dispose(): void
    start(): Promise<UserverAuthStartResult>
    login(options?: { redirect?: string }): string
    loginInShell(options?: { redirect?: string }): Promise<boolean>
    logout(options?: { redirect?: string | false }): Promise<void>
    getAccessToken(): string | null
    getUserInfo(): UserverAuthUser | null
    fetch: UserverFetch
    buildLoginLink(redirect?: string): string
    buildAccountLink(redirect?: string): string
    buildWalletLink(redirect?: string): string
  buildArticleLink(uuid: string): string
  openArticle(uuid: string): Promise<string>
    checkTokenStatus(): string
    getState(): UserverAuthState
    on(type: "change", listener: (state: UserverAuthState) => void): () => void
    on(type: "event", listener: (event: string) => void): () => void
    off(type: "change", listener: (state: UserverAuthState) => void): void
    off(type: "event", listener: (event: string) => void): void
  }

  type UserverAuthConnection = {
    auth: UserverAuth
    track(key: string): Promise<void>
    result: UserverAuthStartResult
    bootstrap: {
      websiteId: number
      userverOrigin: string
      trackPath: string
      notificationDevicePath: string
    }
  }

  type ConnectUserverAuthOptions = {
    site: string
    appBasePath: string
    baseUrl?: string
    loginPage?: string
    afterLogin?: string
    afterLogout?: string
    bootstrapPath?: string
    tokenHeader?: string
    expirationWindow?: number
    webShellBrowserLogin?: boolean
    notificationApplication?: string
    notificationChannels?: string[]
    fetch?: typeof fetch
    checkResponse?: (status: number, input: Parameters<typeof fetch>[0], response: UserverResponse) => void | Promise<void>
  }

  interface Window {
    createUserverAuth?: (config: Record<string, unknown>) => UserverAuth
    connectUserverAuth?: (options: ConnectUserverAuthOptions) => Promise<UserverAuthConnection>
    createUserverQrCode?: typeof createUserverQrCode
    userverAuthReady?: Promise<UserverAuth | null>
    getUserverDeviceIdentity?: () => Promise<UserverDeviceIdentity>
    getUserverDeviceId?: () => Promise<string>
    userverDeviceReady?: Promise<string>
    __userverFetchInstalled?: boolean
  }
}
