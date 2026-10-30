package dev.w0fv1.uclient.value.article;

import java.util.List;

public record ArticleWorkspace(List<ArticleView> articles, List<ArticleCategoryView> categories, boolean canManage) {}
