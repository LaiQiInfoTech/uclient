package dev.w0fv1.uclient.value.article;

import dev.w0fv1.uclient.value.article.ArticlePublication;
import dev.w0fv1.uclient.value.article.ArticleVisibility;
import java.time.OffsetDateTime;

public record ArticleView(String uuid, String title, String markdown, String categoryUuid,
        String authorAccessId, ArticleVisibility visibility, ArticlePublication publication,
        int sortOrder, String readingUrl, OffsetDateTime updatedTime, String key, OffsetDateTime createdTime) {
}
