import { fromUint8Array } from "js-base64";

export function createShellLogin(host, storageKey, createLoginSession, consumeLoginSession) {
  let opening = false;
  let resuming = false;
  const available = () => typeof host.web_shell?.userver?.auth?.returnedSession === "function";

  async function open(loginUrl, returnUrl) {
    if (!available()) return false;
    if (opening || resuming) return true;
    const target = new URL(returnUrl, host.location.href);
    if (target.origin !== new URL(host.location.href).origin) {
      throw new Error("App 登录返回地址无效");
    }
    opening = true;
    try {
      const bridge = host.web_shell.userver.auth;
      const verifier = fromUint8Array(host.crypto.getRandomValues(new Uint8Array(32)), true);
      const digest = await host.crypto.subtle.digest("SHA-256", new TextEncoder().encode(verifier));
      const sessionId = await createLoginSession(fromUint8Array(new Uint8Array(digest), true));
      host.localStorage.setItem(storageKey, JSON.stringify({
        sessionId, verifier, returnUrl: target.href, expiresAt: Date.now() + 600_000,
      }));
      const url = new URL(loginUrl);
      url.searchParams.set("shellSession", sessionId);
      url.searchParams.set("shellScheme", bridge.callbackScheme);
      try {
        await bridge.openBrowser(url.href, sessionId);
      } catch (error) {
        host.localStorage.removeItem(storageKey);
        throw error;
      }
      return true;
    } finally {
      opening = false;
    }
  }

  async function resume() {
    if (!available() || resuming) return;
    const bridge = host.web_shell.userver.auth;
    const raw = host.localStorage.getItem(storageKey);
    if (!raw) return;
    const pending = JSON.parse(raw);
    if (pending.expiresAt <= Date.now()) {
      host.localStorage.removeItem(storageKey);
      bridge.cancel();
      return;
    }
    if (bridge.returnedSession() !== pending.sessionId) return;
    resuming = true;
    try {
      await consumeLoginSession(pending.sessionId, pending.verifier);
      host.localStorage.removeItem(storageKey);
      bridge.cancel();
      host.location.replace(pending.returnUrl);
    } finally {
      resuming = false;
    }
  }

  const resumeWhenReady = () => {
    void resume().catch(error => host.reportError(error));
  };
  const events = ["webshell:ready", "webshell:auth-return", "focus"];
  events.forEach(event => host.addEventListener(event, resumeWhenReady));

  return {
    available, open, resume,
    dispose() { events.forEach(event => host.removeEventListener(event, resumeWhenReady)); },
  };
}
