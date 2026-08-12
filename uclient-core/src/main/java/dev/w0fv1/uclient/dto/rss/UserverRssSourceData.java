package dev.w0fv1.uclient.dto.rss;

import java.time.OffsetDateTime;

public record UserverRssSourceData(
        Long id,
        String uuid,
        String name,
        String feedUrl,
        String siteUrl,
        String faviconUrl,
        String description,
        long articleCount,
        OffsetDateTime lastArticlePublishedTime,
        OffsetDateTime lastSuccessfulFetchTime,
        String lastFetchError,
        boolean pinned
) {
}
