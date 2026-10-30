import type { HttpClient } from "../http.js";
import { requireData, toResult } from "../result.js";
import type { ArticleInput, ArticleCategoryInput, ArticleView, ArticleCategoryView, ArticleWorkspace } from "../types/article.js";

export class ArticleResource {
  constructor(private readonly http: HttpClient) {}

  list() {
    return this.http.apiw<ArticleWorkspace>("GET", "/article").then(response => requireData(response, "查询文章与分类"));
  }

  save(uuid: string | null, input: ArticleInput) {
    return this.http.apiw<ArticleView>(uuid === null ? "POST" : "PUT", "/article" + (uuid === null ? "" : "/" + encodeURIComponent(uuid)), { body: input })
      .then(response => requireData(response, "保存文章"));
  }

  delete(uuid: string) {
    return this.http.apiw<null>("DELETE", "/article/" + encodeURIComponent(uuid)).then(response => toResult(response, "删除文章"));
  }

  saveCategory(uuid: string | null, input: ArticleCategoryInput) {
    return this.http.apiw<ArticleCategoryView>(uuid === null ? "POST" : "PUT", "/article/category" + (uuid === null ? "" : "/" + encodeURIComponent(uuid)), { body: input })
      .then(response => requireData(response, "保存分类"));
  }

  deleteCategory(uuid: string) {
    return this.http.apiw<null>("DELETE", "/article/category/" + encodeURIComponent(uuid)).then(response => toResult(response, "删除分类"));
  }
}
