package dev.w0fv1.uclient.value;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class UserverStatsData {
    private long userCount;
    private long websiteCount;
    private long fileCount;
    private long paymentCount;
    private long mailCount;
    private long eventLogCount;
    private long codeCount;
    private long recentTenMailReceiveDelayMillis;
}
