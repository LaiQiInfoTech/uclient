package cn.firco.uclient.value;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserverWalletTransactionPage {
    private List<UserverWalletTransaction> items;
    private long offset;
    private int size;
    private long total;
}
