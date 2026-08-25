package dev.w0fv1.uclient.value;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserverWallet {
    private String walletUuid;
    private BigDecimal balance;
}
