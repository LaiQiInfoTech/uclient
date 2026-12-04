import URL from 'core-js-pure/features/url/index.js';

export { URL };

export function requestHeaders(input = {}) {
  const entries = typeof input.entries === 'function' ? [...input.entries()]
    : Array.isArray(input) ? input : Object.entries(input);
  return Object.fromEntries(entries.map(([key, value]) => [key.toLowerCase(), String(value)]));
}

export function createRuntime(options = {}) {
  const browser = typeof window !== 'undefined' && window.location ? window : null;
  const platform = typeof uni !== 'undefined' && typeof uni.request === 'function' ? {
    request: options => uni.request(options),
    getStorageSync: key => uni.getStorageSync(key),
    setStorageSync: (key, value) => uni.setStorageSync(key, value),
    removeStorageSync: key => uni.removeStorageSync(key),
    onAppShow: listener => uni.onAppShow?.(listener),
    offAppShow: listener => uni.offAppShow?.(listener),
    navigateTo: options => uni.navigateTo(options),
    redirectTo: options => uni.redirectTo(options),
  } : null;
  const baseUrl = options.baseUrl || browser?.location.origin;
  const origin = baseUrl ? new URL(baseUrl).origin : null;
  const browserFetch = browser?.fetch?.bind(browser) || globalThis.fetch?.bind(globalThis);
  const storage = platform ? {
    getItem: key => platform.getStorageSync(key) || null,
    setItem: (key, value) => platform.setStorageSync(key, value),
    removeItem: key => platform.removeStorageSync(key),
  } : {
    getItem: key => browser.localStorage.getItem(key),
    setItem: (key, value) => browser.localStorage.setItem(key, value),
    removeItem: key => browser.localStorage.removeItem(key),
  };

  function resolveUrl(path) {
    if (origin) return new URL(String(path), origin).toString();
    if (/^https?:\/\//.test(String(path))) return String(path);
    if (platform) throw new Error('baseUrl is required outside a browser');
    return path;
  }

  async function platformFetch(input, init = {}, responseType = 'text') {
    if (typeof input === 'object' && input.url) {
      const request = input;
      init = { method: request.method, headers: request.headers, credentials: request.credentials, signal: request.signal, ...init };
      if (init.body === undefined && request.body) init.body = await request.clone().arrayBuffer();
      input = request.url;
    }
    return new Promise((resolve, reject) => {
      if (init.signal?.aborted) {
        reject(Object.assign(new Error('Request aborted'), { name: 'AbortError' }));
        return;
      }
      const header = requestHeaders(init.headers);
      let completed = false;
      const task = platform.request({
        url: resolveUrl(input),
        method: init.method || 'GET',
        header,
        data: init.body,
        dataType: 'text',
        responseType,
        withCredentials: init.credentials !== 'omit',
        success: result => resolve(new UniResponse(result)),
        fail: error => reject(new Error(error.errMsg || 'Network request failed')),
        complete: () => {
          completed = true;
          init.signal?.removeEventListener('abort', abort);
        },
      });
      function abort() {
        reject(Object.assign(new Error('Request aborted'), { name: 'AbortError' }));
        task.abort();
      }
      if (!completed) init.signal?.addEventListener('abort', abort, { once: true });
    });
  }

  function fetchBrowser(input, init) {
    if (!browserFetch) throw new Error('Browser fetch or UniApp request is required');
    return browserFetch(options.baseUrl ? resolveUrl(input) : input, init);
  }

  const fetcher = options.fetch || (platform ? platformFetch : fetchBrowser);
  const fetchBinary = options.fetch || (platform
    ? (input, init) => platformFetch(input, init, 'arraybuffer')
    : fetchBrowser);

  function subscribe(listener) {
    if (browser) {
      browser.addEventListener('storage', listener);
      browser.addEventListener('focus', listener);
      return () => {
        browser.removeEventListener?.('storage', listener);
        browser.removeEventListener?.('focus', listener);
      };
    }
    platform?.onAppShow?.(listener);
    return () => platform?.offAppShow?.(listener);
  }

  function navigate(url, replace = false) {
    if (browser) {
      browser.location[replace ? 'replace' : 'assign'](url);
      return;
    }
    if (!platform || !url.startsWith('/') || url.startsWith('//')) {
      throw new Error('A UniApp page path is required for navigation');
    }
    platform[replace ? 'redirectTo' : 'navigateTo']({ url });
  }

  return Object.freeze({ browser, platform, origin, storage, fetch: fetcher, fetchBinary, subscribe, navigate, resolveUrl });
}

class UniResponse {
  constructor(result) {
    this.result = result;
    this.status = result.statusCode;
    this.ok = this.status >= 200 && this.status < 300;
    const headers = requestHeaders(result.header || {});
    this.headers = { get: name => headers[name.toLowerCase()] || null };
  }

  async json() {
    return typeof this.result.data === 'string' ? JSON.parse(this.result.data) : this.result.data;
  }

  async text() {
    return typeof this.result.data === 'string' ? this.result.data : JSON.stringify(this.result.data);
  }

  async arrayBuffer() {
    if (!(this.result.data instanceof ArrayBuffer)) {
      throw new Error('UniApp did not return an ArrayBuffer');
    }
    return this.result.data;
  }

  clone() { return new UniResponse(this.result); }
}
