import { describe, expect, it, vi } from "vitest";
import {
  DEVICE_IDENTITY_STORAGE_KEY,
  createUserverDeviceIdentity,
} from "../src/device.js";

describe("Userver browser device identity", () => {
  it("derives and persists the device id from the browser environment once", async () => {
    const storage = createStorage();
    const get = vi.fn(async () => ({
      visitorId: "environment-device-id",
      version: "5.2.0",
      confidence: { score: 0.99 },
    }));
    const loadFingerprint = vi.fn(async () => ({ get }));
    const device = createUserverDeviceIdentity({
      loadStorage: () => storage,
      loadFingerprint,
    });

    const [first, second] = await Promise.all([
      device.getIdentity(),
      device.getIdentity(),
    ]);

    expect(first).toEqual({
      deviceId: "environment-device-id",
      provider: "fingerprintjs",
      providerVersion: "5.2.0",
    });
    expect(second).toBe(first);
    expect(loadFingerprint).toHaveBeenCalledTimes(1);
    expect(get).toHaveBeenCalledTimes(1);
    expect(JSON.parse(storage.getItem(DEVICE_IDENTITY_STORAGE_KEY) || "null"))
      .toEqual(first);
    await expect(device.getDeviceId()).resolves.toBe("environment-device-id");
  });

  it("reuses a valid locally stored environment identity without recalculating", async () => {
    const storage = createStorage();
    storage.setItem(DEVICE_IDENTITY_STORAGE_KEY, JSON.stringify({
      deviceId: "stored-device-id",
      provider: "fingerprintjs",
      providerVersion: "5.2.0",
    }));
    const loadFingerprint = vi.fn();
    const device = createUserverDeviceIdentity({
      loadStorage: () => storage,
      loadFingerprint,
    });

    await expect(device.getDeviceId()).resolves.toBe("stored-device-id");
    expect(loadFingerprint).not.toHaveBeenCalled();
  });

  it("replaces malformed local data with a newly derived environment identity", async () => {
    const storage = createStorage();
    storage.setItem(DEVICE_IDENTITY_STORAGE_KEY, "not-json");
    const device = createUserverDeviceIdentity({
      loadStorage: () => storage,
      loadFingerprint: async () => ({
        get: async () => ({
          visitorId: "recovered-device-id",
          version: "5.2.0",
          confidence: { score: 0.8 },
        }),
      }),
    });

    await expect(device.getDeviceId()).resolves.toBe("recovered-device-id");
    expect(JSON.parse(storage.getItem(DEVICE_IDENTITY_STORAGE_KEY) || "null"))
      .toEqual({
        deviceId: "recovered-device-id",
        provider: "fingerprintjs",
        providerVersion: "5.2.0",
      });
  });

  it("accesses browser storage lazily and rejects asynchronously when unavailable", async () => {
    const loadStorage = vi.fn(() => {
      throw new Error("blocked storage");
    });
    const device = createUserverDeviceIdentity({
      loadStorage,
      loadFingerprint: vi.fn(),
    });

    expect(loadStorage).not.toHaveBeenCalled();
    const result = device.getDeviceId();

    expect(result).toBeInstanceOf(Promise);
    await expect(result).rejects.toThrow("blocked storage");
    expect(loadStorage).toHaveBeenCalledTimes(1);
  });

  it("retries derivation after a transient provider failure", async () => {
    const storage = createStorage();
    const loadFingerprint = vi
      .fn()
      .mockRejectedValueOnce(new Error("temporary failure"))
      .mockResolvedValueOnce({
        get: async () => ({
          visitorId: "recovered-device-id",
          version: "5.2.0",
        }),
      });
    const device = createUserverDeviceIdentity({
      loadStorage: () => storage,
      loadFingerprint,
    });

    await expect(device.getDeviceId()).rejects.toThrow("temporary failure");
    await expect(device.getDeviceId()).resolves.toBe("recovered-device-id");
    expect(loadFingerprint).toHaveBeenCalledTimes(2);
  });
});

function createStorage(): Storage {
  const values = new Map<string, string>();
  return {
    get length() {
      return values.size;
    },
    clear() {
      values.clear();
    },
    getItem(key: string) {
      return values.get(key) ?? null;
    },
    key(index: number) {
      return [...values.keys()][index] ?? null;
    },
    removeItem(key: string) {
      values.delete(key);
    },
    setItem(key: string, value: string) {
      values.set(key, value);
    },
  };
}
