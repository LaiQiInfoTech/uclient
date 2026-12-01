package dev.w0fv1.uclient.dto.article;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;

public record ArticleCategoryInput(@NotBlank @Size(max = 256) String title, @Nullable String parentUuid, int sortOrder,
                                   @Nullable @Size(max = 255) String key) {
    public ArticleCategoryInput(String title, String parentUuid, int sortOrder) {
        this(title, parentUuid, sortOrder, null);
    }
}
