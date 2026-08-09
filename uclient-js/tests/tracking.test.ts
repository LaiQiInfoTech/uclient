import { describe, expect, it, vi } from "vitest"

import { createUserverTracker } from "../src/tracking.js"

describe("Userver behavior tracking", () => {
  it("tracks a stable behavior key through an injected transport", async () => {
    const transport = vi.fn(async () => undefined)
    const tracker = createUserverTracker({
      trackPath: "/api/userver/track",
      transport,
    })

    await tracker.track("page.home.open")

    expect(transport).toHaveBeenCalledWith(
      "/api/userver/track",
      { key: "page.home.open" },
    )
  })

  it("rejects dynamic or malformed behavior keys before transport", async () => {
    const transport = vi.fn(async () => undefined)
    const tracker = createUserverTracker({
      trackPath: "/api/userver/track",
      transport,
    })

    await expect(tracker.track("button.order.4d54ea0c-1f3a-4b03-b32a-fb69b399ca86.click"))
      .rejects.toThrow("behavior key")
    expect(transport).not.toHaveBeenCalled()
  })

  it("uses the Userver IResponse protocol with browser fetch by default", async () => {
    const fetcher = vi.fn(async () => new Response(JSON.stringify({
      isf: false,
      code: "1",
      msg: "no error",
    }), {
      status: 200,
      headers: { "Content-Type": "application/json" },
    }))
    const tracker = createUserverTracker({
      trackPath: "/api/userver/track",
      fetch: fetcher,
    })

    await tracker.track("button.purchase.submit.click")

    expect(fetcher).toHaveBeenCalledWith("/api/userver/track", {
      method: "POST",
      keepalive: true,
      headers: {
        Accept: "application/json",
        "Content-Type": "application/json",
      },
      body: JSON.stringify({ key: "button.purchase.submit.click" }),
    })
  })
})
