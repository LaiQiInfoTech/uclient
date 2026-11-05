package dev.w0fv1.uclient.value.ipdeep;

import org.jspecify.annotations.Nullable;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;
import java.util.List;

public record IpdeepStaticProxy(@JsonFormat(shape = JsonFormat.Shape.STRING) long instanceId, String host, String ip, int port, String username,
                               String password, String protocol, OffsetDateTime expiresAt,
                               String countryCode, String countryName, String cityCode, String cityName,
                               int status) {
    @Override
    public String toString() {
        return "IpdeepStaticProxy[instanceId=" + instanceId + ",host=" + host + ",port=" + port + "]";
    }

    public record Query(@Min(1) int page, @Min(1) @Max(100) int size, @Min(0) @Max(1) @Nullable Integer ipType,
                        @Size(max = 10) @Nullable String countryCode) {
    }

    public record Page(int currentPage, int itemsPerPage, long totalItems, List<IpdeepStaticProxy> items) {
        public Page {
            items = List.copyOf(items);
        }
    }
}
