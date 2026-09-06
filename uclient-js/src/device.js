
export const DEVICE_IDENTITY_STORAGE_KEY = "userver:device-identity";

const root = typeof window === "undefined" ? globalThis : window;
const browserDevice = createUserverDeviceIdentity({
  loadStorage: () => root.localStorage,
  loadFingerprint: async () => {
    const { default: FingerprintJS } = await import("@fingerprintjs/fingerprintjs");
    return FingerprintJS.load({ monitoring: false });
  },
});

export function createUserverDeviceIdentity(input) {
  const loadStorage = input?.loadStorage;
  const loadFingerprint = input?.loadFingerprint;
  let identityPromise = null;

  function getIdentity() {
    if (!identityPromise) {
      const pendingIdentity = resolveIdentity(loadStorage, loadFingerprint);
      identityPromise = pendingIdentity;
      pendingIdentity.catch(() => {
        if (identityPromise === pendingIdentity) {
          identityPromise = null;
        }
      });
    }
    return identityPromise;
  }

  function getDeviceId() {
    return getIdentity().then(identity => identity.deviceId);
  }

  return Object.freeze({ getIdentity, getDeviceId });
}

async function resolveIdentity(loadStorage, loadFingerprint) {
  if (typeof loadStorage !== "function") {
    throw new Error("Browser local storage is unavailable");
  }
  const storage = loadStorage();
  const stored = readIdentity(storage);
  return stored || deriveIdentity(storage, loadFingerprint);
}

export function getUserverDeviceIdentity() {
  return browserDevice.getIdentity();
}

export function getUserverDeviceId() {
  return browserDevice.getDeviceId();
}

function readIdentity(storage) {
  if (!storage || typeof storage.getItem !== "function") {
    return null;
  }
  const raw = storage.getItem(DEVICE_IDENTITY_STORAGE_KEY);
  if (!raw) {
    return null;
  }
  try {
    return normalizeIdentity(JSON.parse(raw));
  } catch {
    return null;
  }
}

async function deriveIdentity(storage, loadFingerprint) {
  if (!storage || typeof storage.setItem !== "function") {
    throw new Error("Browser local storage is unavailable");
  }
  if (typeof loadFingerprint !== "function") {
    throw new Error("Browser fingerprint provider is unavailable");
  }
  const agent = await loadFingerprint();
  if (!agent || typeof agent.get !== "function") {
    throw new Error("Browser fingerprint provider is invalid");
  }
  const result = await agent.get();
  const identity = normalizeIdentity({
    deviceId: result?.visitorId,
    provider: "fingerprintjs",
    providerVersion: result?.version,
  });
  if (!identity) {
    throw new Error("Browser fingerprint result is invalid");
  }
  storage.setItem(DEVICE_IDENTITY_STORAGE_KEY, JSON.stringify(identity));
  return identity;
}

function normalizeIdentity(value) {
  if (!value || typeof value !== "object" || Array.isArray(value)) {
    return null;
  }
  const deviceId = normalizeText(value.deviceId);
  const providerVersion = normalizeText(value.providerVersion);
  if (!deviceId || value.provider !== "fingerprintjs" || !providerVersion) {
    return null;
  }
  return Object.freeze({
    deviceId,
    provider: "fingerprintjs",
    providerVersion,
  });
}

function normalizeText(value) {
  return typeof value === "string" && value.trim() ? value.trim() : null;
}
