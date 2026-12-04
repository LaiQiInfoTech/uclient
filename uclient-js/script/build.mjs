import { cp, mkdir, rm } from "node:fs/promises";
import { dirname, resolve } from "node:path";
import { fileURLToPath } from "node:url";
import { build } from "esbuild";

const projectRoot = resolve(dirname(fileURLToPath(import.meta.url)), "..");
const repositoryRoot = resolve(projectRoot, "../../..");
const sourceRoot = resolve(projectRoot, "src");
const distRoot = resolve(projectRoot, "dist");
const staticRoot = resolve(repositoryRoot, "src/main/resources/userver/static");

await rm(distRoot, { recursive: true, force: true });
await mkdir(distRoot, { recursive: true });
await build({
  entryPoints: [resolve(sourceRoot, "index.js")],
  outfile: resolve(distRoot, "index.js"),
  bundle: true,
  format: "esm",
  target: "es2022",
});
await build({
  stdin: {
    contents: `
      import {autoConnectUserverAuth, connectUserverAuth, createUserverAuth} from "./auth.js";
      import {getUserverDeviceId, getUserverDeviceIdentity} from "./device.js";
      import {createUserverQrCode} from "./qrcode.js";
      const nativeFetch = window.fetch.bind(window);
      window.connectUserverAuth = function(options) {
        return connectUserverAuth({ ...options, fetch: options?.fetch || nativeFetch });
      };
      window.createUserverAuth = createUserverAuth;
      window.createUserverQrCode = function(options) {
        return createUserverQrCode({ ...options, fetch: options?.fetch || nativeFetch });
      };
      window.getUserverDeviceId = getUserverDeviceId;
      window.getUserverDeviceIdentity = getUserverDeviceIdentity;
      const deviceReady = getUserverDeviceId();
      deviceReady.catch(() => null);
      window.userverDeviceReady = deviceReady;
      const authReady = autoConnectUserverAuth(window.document.currentScript);
      window.userverAuthReady = authReady;
      if (!window.__userverFetchInstalled) {
        window.__userverFetchInstalled = true;
        window.fetch = async function(input, init) {
          const inputUrl = input instanceof Request ? input.url : String(input);
          const url = new URL(inputUrl, window.location.origin);
          if (url.origin !== window.location.origin) {
            return nativeFetch(input, init);
          }
          const auth = await authReady.catch(() => null);
          return auth ? auth.fetch(input, init) : nativeFetch(input, init);
        };
      }
    `,
    resolveDir: sourceRoot,
    sourcefile: "script-entry.js",
  },
  outfile: resolve(distRoot, "auth.js"),
  bundle: true,
  format: "iife",
  target: "es2022",
});
await cp(resolve(sourceRoot, "auth.d.ts"), resolve(distRoot, "auth.d.ts"));

await mkdir(resolve(staticRoot, "js"), { recursive: true });
await cp(resolve(distRoot, "auth.js"), resolve(staticRoot, "js/auth.js"));
await cp(resolve(distRoot, "auth.d.ts"), resolve(staticRoot, "auth.d.ts"));
await build({
  entryPoints: [resolve(sourceRoot, "notifications.js")],
  outfile: resolve(distRoot, "notifications.js"),
  bundle: true,
  format: "esm",
  target: "es2022",
});
await cp(resolve(distRoot, "notifications.js"), resolve(staticRoot, "js/notifications.js"));
