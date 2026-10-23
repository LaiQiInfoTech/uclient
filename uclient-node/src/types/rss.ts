export interface UserverRssSourceData {
  id: number;
  uuid: string;
  name: string;
  feedUrl: string;
  siteUrl: string | null;
  faviconUrl: string | null;
  description: string | null;
  articleCount: number;
  lastArticlePublishedTime: string | null;
  lastSuccessfulFetchTime: string | null;
  lastFetchError: string | null;
  pinned: boolean;
}

export interface UserverRssArticleSummaryData {
  id: number;
  uuid: string;
  sourceId: number;
  sourceUuid: string;
  sourceName: string;
  title: string;
  link: string;
  author: string | null;
  summary: string | null;
  publishedTime: string | null;
  entryUpdatedTime: string | null;
  favorited: boolean;
}

export interface UserverRssArticleDetailData {
  id: number;
  uuid: string;
  sourceId: number;
  sourceUuid: string;
  sourceName: string;
  sourceSiteUrl: string | null;
  title: string;
  link: string;
  author: string | null;
  summary: string | null;
  textContent: string | null;
  htmlContent: string | null;
  contentFormat: string | null;
  publishedTime: string | null;
  entryUpdatedTime: string | null;
}
