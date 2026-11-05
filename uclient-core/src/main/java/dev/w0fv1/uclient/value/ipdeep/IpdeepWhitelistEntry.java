package dev.w0fv1.uclient.value.ipdeep;

import org.jspecify.annotations.Nullable;

import java.time.OffsetDateTime;

public record IpdeepWhitelistEntry(long id, String ip, String remark, @Nullable OffsetDateTime createdAt) {
}
