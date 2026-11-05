package dev.w0fv1.uclient.value.ipdeep;

import java.math.BigDecimal;

public record IpdeepTraffic(BigDecimal dynamicHousing, BigDecimal dynamicComputer, BigDecimal dynamicMob,
                            int staticHousingUsable, int staticComputerUsable, int staticHousingAlmostExpire) {
}
