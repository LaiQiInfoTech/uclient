package dev.w0fv1.uclient.value.karvl;

import java.util.UUID;
import java.time.OffsetDateTime;
import jakarta.validation.constraints.NotNull;

public record KarvlUsageQuery(@NotNull UUID service, @NotNull OffsetDateTime start, @NotNull OffsetDateTime end) {}
