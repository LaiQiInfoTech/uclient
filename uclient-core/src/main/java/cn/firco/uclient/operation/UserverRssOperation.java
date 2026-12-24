package cn.firco.uclient.operation;

import cn.firco.base.Result;
import cn.firco.uclient.dto.rss.UserverRssArticleDetailData;
import cn.firco.uclient.dto.rss.UserverRssArticleSummaryData;
import cn.firco.uclient.dto.rss.UserverRssSourceData;
import cn.firco.uclient.value.UserverWebsiteCredential;

import java.time.OffsetDateTime;
import java.util.List;

public class UserverRssOperation {
    private final UserverContext context;

    public UserverRssOperation(UserverContext context) {
        this.context = context;
    }

    public Result<List<UserverRssSourceData>> listRssSources(Integer limit) {
        UserverWebsiteCredential credential = context.websiteCredential();
        return context.userverApiClient().listRssSources(
                credential.getId(), context.authHeaders(), limit).dataOrElse("获取RSS订阅源列表", List.of());
    }

    public Result<List<UserverRssArticleSummaryData>> listRssArticles(Long sourceId, String keyword, OffsetDateTime since, Integer limit) {
        UserverWebsiteCredential credential = context.websiteCredential();
        return context.userverApiClient().listRssArticles(
                credential.getId(), context.authHeaders(), sourceId, keyword, since, limit).dataOrElse("获取RSS文章摘要列表", List.of());
    }

    public Result<UserverRssArticleDetailData> getRssArticleDetail(Long articleId, String articleUuid, String format) {
        UserverWebsiteCredential credential = context.websiteCredential();
        return context.userverApiClient().getRssArticleDetail(
                credential.getId(), context.authHeaders(), articleId, articleUuid, format).requireData("获取RSS文章详情");
    }
}
