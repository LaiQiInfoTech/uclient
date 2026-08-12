package dev.w0fv1.uclient.dto.rss;

import java.time.OffsetDateTime;

public record UserverRssArticleDetailData(
        Long id,
        String uuid,
        Long sourceId,
        String sourceUuid,
        String sourceName,
        String sourceSiteUrl,
        String title,
        String link,
        String author,
        String summary,
        String textContent,
        String htmlContent,
        String contentFormat,
        OffsetDateTime publishedTime,
        OffsetDateTime entryUpdatedTime
) {
}
