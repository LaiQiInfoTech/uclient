export function createNotificationBinding(config) {
  let queue = Promise.resolve();
  let bound = null;
  let retry = null;
  let stopped = false;
  let delay = 1000;
  const configured = config.application && config.channels?.length && (config.path || config.transport);

  async function request(method, session, device) {
    if (config.transport) return config.transport(method, session, device);
    const headers = { "Content-Type": "application/json", [config.tokenHeader]: session.token };
    let path = config.path;
    const init = { method, headers };
    if (method === "PUT") {
      init.body = JSON.stringify(device);
    } else {
      path += "?" + new URLSearchParams({ application: device.application, installation: device.installation });
    }
    const response = await config.fetch(path, init);
    const body = await response.json();
    if (!response.ok || body.isf) throw new Error(body.msg || "Device binding failed");
  }

  async function reconcile() {
    if (stopped || !configured) return;
    const native = config.root?.web_shell?.jiguang;
    if (!native) return;
    const state = await native.getState();
    const session = config.credentials();
    if (!session) return;
    if (state.privacyConsent !== "granted" || !state.enabled) {
      await request("DELETE", session, { application: config.application, installation: state.installationId });
      bound = null;
      return;
    }
    if (!state.registrationId) return;
    const device = { application: config.application, installation: state.installationId,
      channels: config.channels, token: state.registrationId, enabled: state.notificationPermission === "granted" };
    const key = JSON.stringify([session.owner, device]);
    if (bound?.key === key) {
      bound.session = session;
      return;
    }
    await request("PUT", session, device);
    bound = { key, session, device };
  }

  function sync() {
    if (retry) clearTimeout(retry);
    retry = null;
    queue = queue.then(reconcile).then(() => { delay = 1000; }).catch(error => {
      console.error("Userver notification synchronization failed", error);
      if (!stopped) {
        retry = setTimeout(sync, delay);
        delay = Math.min(delay * 2, 60000);
      }
    });
    return queue;
  }

  async function detach() {
    if (!configured) return;
    stopped = true;
    if (retry) clearTimeout(retry);
    await queue;
    try {
      const state = await config.root?.web_shell?.jiguang?.getState();
      const session = config.credentials() || bound?.session;
      if (state && session) {
        await request("DELETE", session, { application: config.application, installation: state.installationId });
      }
      bound = null;
    } finally {
      stopped = false;
    }
  }

  const events = ["webshell:ready", "webshell:jiguang-state", "online", "focus"];
  for (const event of events) {
    config.root?.addEventListener(event, sync);
  }
  function dispose() {
    stopped = true;
    if (retry) clearTimeout(retry);
    for (const event of events) config.root?.removeEventListener?.(event, sync);
  }
  return { sync, detach, dispose };
}
