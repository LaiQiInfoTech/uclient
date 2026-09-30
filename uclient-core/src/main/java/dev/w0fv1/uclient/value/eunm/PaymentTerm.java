package dev.w0fv1.uclient.value.eunm;

import java.time.Duration;
import java.time.OffsetDateTime;

public enum PaymentTerm {
    SHORT(Duration.ofMinutes(30)),
    LONG(Duration.ofHours(48));

    private final Duration duration;

    PaymentTerm(Duration duration) {
        this.duration = duration;
    }

    public OffsetDateTime createdBefore(OffsetDateTime now) {
        return now.minus(duration);
    }

    public OffsetDateTime expiresAt(OffsetDateTime createdAt) {
        return createdAt.plus(duration);
    }
}
