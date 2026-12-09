package dev.w0fv1.uclient.value.ipdeep;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.AssertTrue;
import org.apache.commons.lang3.StringUtils;
import org.jspecify.annotations.Nullable;

import java.time.OffsetDateTime;

public record IpdeepOrderQuery(@Nullable String orderNo, @Nullable String requestOrderNo,
                              @JsonInclude(JsonInclude.Include.NON_NULL) @Nullable OffsetDateTime earliestCreatedTime) {
    public IpdeepOrderQuery(@Nullable String orderNo, @Nullable String requestOrderNo) {
        this(orderNo, requestOrderNo, null);
    }

    @AssertTrue
    public boolean isIdentityProvided() {
        return StringUtils.isNotBlank(orderNo) || StringUtils.isNotBlank(requestOrderNo);
    }
}
