import { createRuntime } from "./runtime.js";

const behaviorKeyPattern = /^[a-z][a-z0-9_-]{0,31}(\.[a-z][a-z0-9_-]{0,31}){1,7}$/

export function createUserverTracker(input) {
  if (!input || typeof input !== "object") {
    throw new Error("tracking config is required")
  }
  const trackPath = requireLocalPath(input.trackPath, "trackPath")
  const transport = input.transport || createFetchTransport(createRuntime(input).fetch)
  if (typeof transport !== "function") {
    throw new Error("tracking transport must be a function")
  }

  async function track(key) {
    const behaviorKey = requireBehaviorKey(key)
    await transport(trackPath, Object.freeze({ key: behaviorKey }))
  }

  return Object.freeze({ track })
}

function createFetchTransport(fetcher) {
  const request = fetcher || globalThis.fetch?.bind(globalThis)
  if (typeof request !== "function") {
    throw new Error("tracking fetch or transport is required")
  }
  return async function send(trackPath, behavior) {
    const response = await request(trackPath, {
      method: "POST",
      keepalive: true,
      headers: {
        Accept: "application/json",
        "Content-Type": "application/json",
      },
      body: JSON.stringify(behavior),
    })
    const body = await response.json()
    if (!response.ok || !body || body.isf) {
      throw new Error(body && body.msg ? body.msg : "Failed to track behavior")
    }
  }
}

function requireBehaviorKey(value) {
  const key = requireText(value, "behavior key")
  if (key.length > 128 || !behaviorKeyPattern.test(key)) {
    throw new Error("behavior key must be a stable lowercase dotted name")
  }
  return key
}

function requireLocalPath(value, name) {
  const path = requireText(value, name)
  if (!path.startsWith("/") || path.startsWith("//") || path.includes("?") || path.includes("#")) {
    throw new Error(name + " must be a local path")
  }
  return path.length > 1 && path.endsWith("/") ? path.slice(0, -1) : path
}

function requireText(value, name) {
  if (typeof value !== "string" || !value.trim()) {
    throw new Error(name + " is required")
  }
  return value.trim()
}
