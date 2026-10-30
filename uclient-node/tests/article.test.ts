import { expect, it } from "vitest";
import { Userver } from "../src/index.js";
import { startFakeUserver, sendJson } from "./support/server.js";

it("sends article and category operations with website credentials and UUID paths", async () => {
  const server = await startFakeUserver((_request, response) => sendJson(response, { code: "1", msg: "ok", isf: false, data: { uuid: "article-uuid" } }));
  try {
    const userver = new Userver({ baseUrl: server.origin, website: { id: 7, uuid: "site-uuid", secret: "site-secret" } });
    const input = { title: "指南", markdown: "# 使用", categoryUuid: "category-uuid", visibility: "PUBLIC", publication: "DRAFT", sortOrder: 0 } as const;
    expect((await userver.article.save(null, input)).data?.uuid).toBe("article-uuid");
    await userver.article.save("article-uuid", input);
    await userver.article.saveCategory(null, { title: "文档", sortOrder: 0 });
    await userver.article.deleteCategory("category-uuid");
    await userver.article.delete("article-uuid");
    expect(server.requests.map(request => [request.method, request.url.pathname])).toEqual([
      ["POST", "/apiw/w/7/article"], ["PUT", "/apiw/w/7/article/article-uuid"],
      ["POST", "/apiw/w/7/article/category"], ["DELETE", "/apiw/w/7/article/category/category-uuid"],
      ["DELETE", "/apiw/w/7/article/article-uuid"],
    ]);
    expect(server.requests[0]?.headers["website-uuid"]).toBe("site-uuid");
    expect(server.requests[0]?.headers["website-secret"]).toBe("site-secret");
    expect(JSON.parse(server.requests[0]!.body)).toEqual(input);
  } finally { await server.close(); }
});
