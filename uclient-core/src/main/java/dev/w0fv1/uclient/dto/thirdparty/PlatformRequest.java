package dev.w0fv1.uclient.dto.thirdparty;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

public record PlatformRequest<C, T>(@NotNull @Valid C credential, @Valid T input) {
    @Override
    public String toString() { return "PlatformRequest[redacted]"; }
}
