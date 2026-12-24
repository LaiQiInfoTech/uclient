package cn.firco.uclient.value;

import java.time.OffsetDateTime;

public record ShortLinkView(String code, String shortUrl, String targetUrl, OffsetDateTime createdTime) {
}
