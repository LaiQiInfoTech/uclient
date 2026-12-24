package cn.firco.uclient.value.ipdeep;

import jakarta.validation.constraints.NotBlank;

public record IpdeepCredential(@NotBlank String key, @NotBlank String secret) {
    @Override
    public String toString() {
        return "IpdeepCredential[redacted]";
    }
}
