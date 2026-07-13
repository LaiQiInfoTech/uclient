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
      import {connectUserverAuth, createUserverAuth} from "./auth.js";
      window.connectUserverAuth = connectUserverAuth;
      window.createUserverAuth = createUserverAuth;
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
