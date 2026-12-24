package cn.firco.uclient.value.article;

import java.time.OffsetDateTime;


public record ArticleCategoryView(String uuid, String title, String parentUuid, int sortOrder, String key,
                                  OffsetDateTime createdTime, OffsetDateTime updatedTime) {
}
