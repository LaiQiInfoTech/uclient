import { describe, it, expect } from 'vitest';
import { WebSocketServer } from 'ws';
import { UserverThreadClient } from '../src/thread.js';

describe('read-only thread WebSocket', () => {
  it('receives different threads through an all-thread subscription', async () => {
    const server = new WebSocketServer({ host: '127.0.0.1', port: 0 });
    await new Promise<void>(resolve => server.once('listening', resolve));
    const address = server.address() as { port: number };
    server.on('connection', socket => {
      for (const [cursor, threadUuid] of [[1, 'first'], [2, 'second']] as const) {
        socket.send(JSON.stringify({ cursor, threadUuid, type: 'thread.progress' }));
      }
    });
    const controller = new AbortController();
    const received: string[] = [];
    const client = new UserverThreadClient({ subscription: async () => ({
      url: `ws://127.0.0.1:${address.port}/`, expiresAt: new Date(Date.now() + 60000).toISOString(),
      websiteId: 7, userAccessId: 'owner', agentUuid: 'agent', threadUuid: null,
    }) });
    try {
      await client.listen({ signal: controller.signal,
        checkpoint: () => ({ load: () => 0, save: cursor => { if (cursor === 2) controller.abort(); } }),
        onConnected: async () => { await new Promise(resolve => setTimeout(resolve, 10)); received.push('snapshot'); },
        receive: async event => { received.push(event.threadUuid); },
      });
      expect(received).toEqual(['snapshot', 'first', 'second']);
    } finally {
      controller.abort();
      for (const socket of server.clients) socket.terminate();
      await new Promise<void>((resolve, reject) => server.close(error => error ? reject(error) : resolve()));
    }
  });

  it('renews links, replays failed work and checkpoints only completed processing', async () => {
    const server = new WebSocketServer({ host: '127.0.0.1', port: 0 });
    await new Promise<void>(resolve => server.once('listening', resolve));
    const address = server.address() as { port: number };
    const cursors: string[] = [];
    let writes = 0;
    server.on('connection', (socket, request) => {
      cursors.push(new URL(request.url!, 'http://localhost').searchParams.get('after')!);
      socket.on('message', () => { writes++; });
      socket.send(JSON.stringify({ cursor: 5, type: 'thread.progress', threadUuid: 'thread-1' }));
    });
    let links = 0;
    let attempts = 0;
    let saved = 0;
    const controller = new AbortController();
    const client = new UserverThreadClient({ subscription: async () => {
      if (++links === 1) throw new Error('site temporarily unavailable');
      return { url: `ws://127.0.0.1:${address.port}/?ticket=test`, expiresAt: new Date(Date.now() + 60000).toISOString(),
        websiteId: 7, userAccessId: 'owner', agentUuid: 'agent-1', threadUuid: 'thread-1' };
    } });
    try {
      await client.listen({ signal: controller.signal,
        checkpoint: () => ({ load: () => saved, save: cursor => { saved = cursor; controller.abort(); } }),
        receive: async () => { expect(saved).toBe(0); if (++attempts === 1) throw new Error('turn failed'); },
      });
      expect(links).toBe(3);
      expect(attempts).toBe(2);
      expect(saved).toBe(5);
      expect(cursors).toEqual(['0', '0']);
      expect(writes).toBe(0);
    } finally {
      controller.abort();
      for (const socket of server.clients) socket.terminate();
      await new Promise<void>((resolve, reject) => server.close(error => error ? reject(error) : resolve()));
    }
  });
});
