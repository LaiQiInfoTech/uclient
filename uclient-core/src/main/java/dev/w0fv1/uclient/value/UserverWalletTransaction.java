package dev.w0fv1.uclient.value;

import dev.w0fv1.uclient.value.eunm.WalletTransactionType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserverWalletTransaction {
    private String uuid;
    private String counterpartyWalletUuid;
    private BigDecimal amount;
    private BigDecimal balanceAfter;
    private WalletTransactionType type;
    private String businessUuid;
    private String leg;
    private String title;
    private String description;
    private OffsetDateTime createdTime;
    private String key;
    private OffsetDateTime updatedTime;
}
