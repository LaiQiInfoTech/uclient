export function createUserverAuth(config: Record<string, unknown>): UserverAuth

export function connectUserverAuth(options: ConnectUserverAuthOptions): Promise<UserverAuthConnection>

declare global {
  type UserverAuthUser = {
    accessId?: string
    username?: string
    nickname?: string
    avatar?: string
    email?: string
    phone?: string
    gender?: string
    expiration?: number
  }

  type UserverAuthState = {
    accessToken: string | null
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
    start(): Promise<UserverAuthStartResult>
    handleCallback(): Promise<UserverAuthStartResult>
    login(options?: { redirect?: string }): string
    logout(options?: { redirect?: string | false }): Promise<void>
    clear(): void
    getAccessToken(): string | null
    getUserInfo(): UserverAuthUser | null
    getAuthHeaders(headers?: Record<string, string>): Record<string, string>
    createFetch(options?: {
      baseUrl?: string
      fetch?: typeof fetch
    }): typeof fetch
    buildLoginLink(redirect?: string): string
    checkTokenStatus(): string
    getState(): UserverAuthState
    on(type: "change", listener: (state: UserverAuthState) => void): () => void
    off(type: "change", listener: (state: UserverAuthState) => void): void
  }

  type UserverAuthConnection = {
    auth: UserverAuth
    result: UserverAuthStartResult
    bootstrap: {
      websiteId: number
      userverOrigin: string
    }
  }

  type ConnectUserverAuthOptions = {
    site: string
    appBasePath: string
    afterLogin?: string
    afterLogout?: string
    bootstrapPath?: string
    tokenHeader?: string
    expirationWindow?: number
    fetch?: typeof fetch
  }

  interface Window {
    createUserverAuth?: (config: Record<string, unknown>) => UserverAuth
    connectUserverAuth?: (options: ConnectUserverAuthOptions) => Promise<UserverAuthConnection>
  }
}
