package dev.w0fv1.uclient.value.ipdeep;

import jakarta.validation.constraints.AssertTrue;
import org.apache.commons.lang3.StringUtils;
import org.jspecify.annotations.Nullable;

public record IpdeepOrderQuery(@Nullable String orderNo, @Nullable String requestOrderNo) {
    @AssertTrue
    public boolean isIdentityProvided() {
        return StringUtils.isNotBlank(orderNo) || StringUtils.isNotBlank(requestOrderNo);
    }
}
