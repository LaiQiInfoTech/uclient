package dev.w0fv1.uclient.value;

import dev.w0fv1.uclient.value.eunm.WalletTransferRequestStatus;
import dev.w0fv1.uclient.value.eunm.WalletTransferTargetType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserverWalletTransferRequest {
    private String uuid;
    private String requestId;
    private String sourceWebsiteUuid;
    private String requesterWebsiteUuid;
    private WalletTransferTargetType targetType;
    private String targetWebsiteUuid;
    private String targetUserAccessId;
    private BigDecimal amount;
    private WalletTransferRequestStatus status;
    private String title;
    private String description;
    private OffsetDateTime createdTime;
    private OffsetDateTime completedTime;
}
