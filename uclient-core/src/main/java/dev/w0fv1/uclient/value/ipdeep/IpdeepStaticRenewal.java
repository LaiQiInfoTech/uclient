package dev.w0fv1.uclient.value.ipdeep;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record IpdeepStaticRenewal(@NotBlank String requestOrderNo, @NotEmpty List<Long> instanceIds,
                                  @NotBlank String setmealId) {
    public IpdeepStaticRenewal {
        instanceIds = List.copyOf(instanceIds);
    }
}
