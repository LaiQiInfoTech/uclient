import type { HttpClient } from "../http.js";
import type { Result } from "../result.js";
import { dataOrElse, requireData } from "../result.js";
import type {
  UserverRssArticleDetailData,
  UserverRssArticleSummaryData,
  UserverRssSourceData,
} from "../types/rss.js";

export interface ArticleListOptions {
  sourceId?: number | null;
  keyword?: string | null;
  since?: string | null;
  limit?: number | null;
}

export interface ArticleDetailOptions {
  articleId?: number | null;
  articleUuid?: string | null;
  format?: string | null;
}

export class RssResource {
  constructor(private readonly http: HttpClient) {}

  listSources(limit?: number | null): Promise<Result<UserverRssSourceData[]>> {
    return this.http
      .apiw<UserverRssSourceData[]>("GET", "/rss/source", { query: { limit } })
      .then((response) => dataOrElse(response, "获取RSS订阅源列表", []));
  }

  listArticles(options: ArticleListOptions = {}): Promise<Result<UserverRssArticleSummaryData[]>> {
    return this.http
      .apiw<UserverRssArticleSummaryData[]>("GET", "/rss/article", { query: { ...options } })
      .then((response) => dataOrElse(response, "获取RSS文章摘要列表", []));
  }

  getArticle(options: ArticleDetailOptions = {}): Promise<Result<UserverRssArticleDetailData>> {
    return this.http
      .apiw<UserverRssArticleDetailData>("GET", "/rss/article/detail", { query: { ...options } })
      .then((response) => requireData(response, "获取RSS文章详情"));
  }
}
