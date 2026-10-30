package dev.w0fv1.uclient.operation;

import dev.w0fv1.uclient.dto.article.*;
import dev.w0fv1.uclient.value.article.*;
import dev.w0fv1.uclient.value.Result;

public class UserverArticleOperation {
    private final UserverContext context;

    public UserverArticleOperation(UserverContext context) { this.context = context; }

    public Result<ArticleWorkspace> list() {
        return context.userverApiClient().listArticles(context.websiteCredential().getId(), context.authHeaders()).requireData("查询文章与分类");
    }

    public Result<ArticleView> save(String uuid, ArticleInput input) {
        return context.userverApiClient().saveArticle(context.websiteCredential().getId(), context.authHeaders(), uuid, input).requireData("保存文章");
    }

    public Result<Void> delete(String uuid) {
        return context.userverApiClient().deleteArticle(context.websiteCredential().getId(), context.authHeaders(), uuid).toResult("删除文章");
    }

    public Result<ArticleCategoryView> saveCategory(String uuid, ArticleCategoryInput input) {
        return context.userverApiClient().saveArticleCategory(context.websiteCredential().getId(), context.authHeaders(), uuid, input).requireData("保存分类");
    }

    public Result<Void> deleteCategory(String uuid) {
        return context.userverApiClient().deleteArticleCategory(context.websiteCredential().getId(), context.authHeaders(), uuid).toResult("删除分类");
    }
}
