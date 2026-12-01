package dev.w0fv1.uclient.value.article;

import java.time.OffsetDateTime;


public record ArticleCategoryView(String uuid, String title, String parentUuid, int sortOrder, String key,
                                  OffsetDateTime createdTime, OffsetDateTime updatedTime) {
}
