package dev.w0fv1.uclient.value.ipdeep;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public record IpdeepStaticOrder(String orderNo, String requestOrderNo, int status, int successCount,
                                BigDecimal orderPrice, String packageName, String proxyType, int duration,
                                OffsetDateTime createdAt, List<IpdeepStaticProxy> proxies) {
    public IpdeepStaticOrder {
        proxies = List.copyOf(proxies);
    }

    @Override
    public String toString() {
        return "IpdeepStaticOrder[orderNo=" + orderNo + ", requestOrderNo=" + requestOrderNo
                + ", status=" + status + ", successCount=" + successCount + "]";
    }
}
