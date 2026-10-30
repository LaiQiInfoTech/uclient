export type ArticleVisibility = "PUBLIC" | "PRIVATE" | "PROTECTED";
export type ArticlePublication = "DRAFT" | "PUBLISHED";
export interface ArticleInput {
  title: string;
  markdown: string;
  categoryUuid: string;
  visibility: ArticleVisibility;
  publication: ArticlePublication;
  authorAccessId?: string | null;
  sortOrder: number;
}
export interface ArticleCategoryInput { title: string; parentUuid?: string | null; sortOrder: number }
export interface ArticleView extends ArticleInput { uuid: string; readingUrl: string; updatedTime: string }
export interface ArticleCategoryView extends ArticleCategoryInput { uuid: string }
export interface ArticleWorkspace { articles: ArticleView[]; categories: ArticleCategoryView[]; canManage: boolean }
