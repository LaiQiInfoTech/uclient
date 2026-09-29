import { UserverAgentClient } from './agent.js';

export class UserverThreadClient {
  #subscription;

  constructor({ subscription }) {
    this.#subscription = subscription;
  }

  static forAgent({ baseUrl, websiteId, secret, subscriptionUrl, threadUuid = null }) {
    const agent = new UserverAgentClient({ baseUrl, websiteId, secret });
    return new UserverThreadClient({ subscription: async signal => {
      const url = new URL(subscriptionUrl);
      url.searchParams.delete('threadUuid');
      if (threadUuid !== null) url.searchParams.set('threadUuid', threadUuid);
      const response = await fetch(url, { headers: { Authorization: `Bearer ${secret}` },
        signal: AbortSignal.any([signal, AbortSignal.timeout(30000)]), redirect: 'error' });
      if (!response.ok) throw new Error(`Site subscription failed (${response.status})`);
      const result = await response.json();
      if (result.code !== '1') throw new Error(result.msg || 'Site subscription failed');
      const subscription = result.data;
      if (subscription.threadUuid !== threadUuid || subscription.websiteId !== websiteId || !subscription.agentUuid) {
        throw new Error('Unexpected thread subscription');
      }
      const identity = await agent.me(signal);
      if (identity.uuid !== subscription.agentUuid || identity.ownerAccessId !== subscription.userAccessId) {
        throw new Error('Subscription belongs to another Agent');
      }
      return subscription;
    } });
  }

  async listen({ checkpoint, receive, signal, onError = () => {}, onConnected = async () => {} }) {
    let delay = 1000;
    while (!signal.aborted) {
      try {
        const subscription = await this.#subscription(signal);
        signal.throwIfAborted();
        const store = checkpoint(subscription);
        let cursor = await store.load();
        if (!Number.isSafeInteger(cursor) || cursor < 0) throw new Error('Invalid thread cursor');
        const url = new URL(subscription.url);
        if (!['ws:', 'wss:'].includes(url.protocol)) throw new Error('Invalid WebSocket URL');
        url.searchParams.set('after', String(cursor));
        const lifetime = Date.parse(subscription.expiresAt) - Date.now();
        if (!Number.isFinite(lifetime) || lifetime <= 0) throw new Error('Thread subscription expired');
        const socket = new WebSocket(url);
        let queue = Promise.resolve();
        let pending = 0;
        let active = true;
        let failure;
        let finish;
        const closed = new Promise(resolve => { finish = resolve; });
        const stop = () => {
          active = false;
          socket.close();
          finish();
        };
        const expires = setTimeout(stop, lifetime);
        const handshake = setTimeout(() => { failure = new Error('WebSocket connection timed out'); stop(); }, 30000);
        signal.addEventListener('abort', stop, { once: true });
        socket.onopen = () => {
          clearTimeout(handshake);
          delay = 1000;
          queue = queue.then(async () => {
            if (active && !signal.aborted) await onConnected(subscription);
          }).catch(error => { failure = error; stop(); });
        };
        socket.onclose = stop;
        socket.onerror = () => { failure = new Error('Thread WebSocket disconnected'); stop(); };
        socket.onmessage = message => {
          if (!active) return;
          if (++pending > 256) { failure = new Error('Thread consumer is behind; reconnecting from checkpoint'); stop(); return; }
          queue = queue.then(async () => {
            if (!active || signal.aborted) return;
            const event = JSON.parse(message.data);
            if (typeof event.threadUuid !== 'string' || !event.threadUuid || (subscription.threadUuid !== null && event.threadUuid !== subscription.threadUuid) || !Number.isSafeInteger(event.cursor) || event.cursor < 1) {
              throw new Error('Invalid thread event');
            }
            if (event.cursor <= cursor) return;
            await receive(event, subscription);
            await store.save(event.cursor);
            cursor = event.cursor;
          }).catch(error => { failure = error; stop(); }).finally(() => { pending--; });
        };
        if (signal.aborted) stop();
        try {
          await closed;
          await queue;
          if (failure) throw failure;
        } finally {
          clearTimeout(handshake);
          clearTimeout(expires);
          signal.removeEventListener('abort', stop);
          stop();
        }
      } catch (error) {
        if (signal.aborted) return;
        onError(error);
      }
      if (signal.aborted) return;
      await new Promise(resolve => {
        const done = () => { clearTimeout(timer); signal.removeEventListener('abort', done); resolve(); };
        const timer = setTimeout(done, delay);
        signal.addEventListener('abort', done, { once: true });
        if (signal.aborted) done();
      });
      delay = Math.min(30000, delay * 2);
    }
  }
}
