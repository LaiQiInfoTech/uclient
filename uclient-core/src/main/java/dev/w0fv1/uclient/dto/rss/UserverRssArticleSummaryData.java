package dev.w0fv1.uclient.dto.rss;

import java.time.OffsetDateTime;

public record UserverRssArticleSummaryData(
        Long id,
        String uuid,
        Long sourceId,
        String sourceUuid,
        String sourceName,
        String title,
        String link,
        String author,
        String summary,
        OffsetDateTime publishedTime,
        OffsetDateTime entryUpdatedTime,
        boolean favorited
) {
}
