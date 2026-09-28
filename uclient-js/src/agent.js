export class UserverAgentClient {
  #base;
  #secret;
  #fetch;

  constructor({ baseUrl, websiteId, secret, fetch: fetcher = globalThis.fetch }) {
    const url = new URL(baseUrl);
    if (!['http:', 'https:'].includes(url.protocol) || !Number.isSafeInteger(websiteId) || websiteId < 1 || !secret?.trim()) {
      throw new Error('Userver Agent connection is invalid');
    }
    this.#base = `${url.origin}/api/agent/w/${websiteId}`;
    this.#secret = secret;
    this.#fetch = fetcher;
  }

  async #request(path, { signal } = {}) {
    const response = await this.#fetch(this.#base + path, {
      method: 'GET',
      headers: { Authorization: `Bearer ${this.#secret}`, Accept: 'application/json' },
      signal: signal ? AbortSignal.any([signal, AbortSignal.timeout(30000)]) : AbortSignal.timeout(30000),
      redirect: 'error',
    });
    if (!response.ok) throw new Error(`Userver Agent request failed (${response.status})`);
    const result = await response.json();
    if (result.code !== '1') throw new Error(result.msg || 'Userver Agent request failed');
    return result.data;
  }

  me(signal) { return this.#request('/me', { signal }); }
  threads({ page = 0, size = 20, sectionUuid } = {}, signal) {
    const query = new URLSearchParams({ page: String(page), size: String(size) });
    if (sectionUuid) query.set('sectionUuid', sectionUuid);
    return this.#request(`/thread?${query}`, { signal });
  }
  thread(uuid, signal) { return this.#request(`/thread/${encodeURIComponent(uuid)}`, { signal }); }
  messages(uuid, { page = 0, size = 20 } = {}, signal) {
    return this.#request(`/thread/${encodeURIComponent(uuid)}/message?page=${page}&size=${size}`, { signal });
  }
  message(uuid, messageUuid, signal) {
    return this.#request(`/thread/${encodeURIComponent(uuid)}/message/${encodeURIComponent(messageUuid)}`, { signal });
  }
  events(uuid, after = 0, signal) {
    return this.#request(`/thread/${encodeURIComponent(uuid)}/event?after=${after}&limit=100`, { signal });
  }

}
