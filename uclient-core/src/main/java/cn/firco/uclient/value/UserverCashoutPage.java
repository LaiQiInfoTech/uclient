package cn.firco.uclient.value;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserverCashoutPage {
    private List<UserverCashout> items;
    private long offset;
    private int size;
    private long total;
}
