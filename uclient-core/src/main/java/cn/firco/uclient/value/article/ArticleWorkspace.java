package cn.firco.uclient.value.article;

import java.util.List;

public record ArticleWorkspace(List<ArticleView> articles, List<ArticleCategoryView> categories, boolean canManage) {}
