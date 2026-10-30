package dev.w0fv1.uclient.dto.article;

import dev.w0fv1.uclient.value.article.ArticlePublication;
import dev.w0fv1.uclient.value.article.ArticleVisibility;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;

public record ArticleInput(@NotBlank @Size(max = 256) String title,
        @NotNull @Size(max = 2000000) String markdown, @NotBlank String categoryUuid,
        @NotNull ArticleVisibility visibility, @NotNull ArticlePublication publication,
        @Nullable String authorAccessId, int sortOrder) {}
