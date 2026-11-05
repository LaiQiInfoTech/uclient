package dev.w0fv1.uclient.value.ipdeep;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.jspecify.annotations.Nullable;

public record IpdeepOrderPageQuery(@Min(1) int page, @Min(1) @Max(100) int size, @Nullable String orderNo) {
}
