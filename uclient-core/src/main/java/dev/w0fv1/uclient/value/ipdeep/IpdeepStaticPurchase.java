package dev.w0fv1.uclient.value.ipdeep;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record IpdeepStaticPurchase(@NotBlank String requestOrderNo, @NotBlank String areaCode,
                                   @NotBlank String countryCode, @NotBlank String cityCode,
                                   @NotBlank String setmealId, boolean autoRenew,
                                   @Min(0) @Max(1) int nativeType, @Min(1) int mbps, @Min(1) int quantity,
                                   boolean specialOffer) {
}
