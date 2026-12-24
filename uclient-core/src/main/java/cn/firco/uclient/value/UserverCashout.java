package cn.firco.uclient.value;

import cn.firco.uclient.value.eunm.CashoutStatus;
import cn.firco.uclient.value.eunm.UserReceiveType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserverCashout {
    private String uuid;
    private BigDecimal amount;
    private UserReceiveType receiveType;
    private CashoutStatus status;
    private String remark;
    private String handlingRemark;
    private OffsetDateTime createdTime;
    private OffsetDateTime processingTime;
    private OffsetDateTime completedTime;
    private String key;
    private OffsetDateTime updatedTime;
}
