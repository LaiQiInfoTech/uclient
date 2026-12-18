package dev.w0fv1.uclient.value;

import java.time.OffsetDateTime;

public record ShortLinkView(String code, String shortUrl, String targetUrl, OffsetDateTime createdTime) {
}
