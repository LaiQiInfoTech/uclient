package dev.w0fv1.uclient.value;

import dev.w0fv1.uclient.value.eunm.PayType;
import dev.w0fv1.uclient.value.eunm.PaymentType;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PaymentTypeTest {
    @Test
    void exposesOnlyCanonicalPaymentTypes() {
        assertThat(PaymentType.values()).extracting(Enum::name).containsExactly(
                "ALIPAY_PC_WEB_PAY",
                "ALIPAY_PHONE_WEB_PAY",
                "WECHAT_JSAPI_PAY",
                "WECHAT_NATIVE_PAY",
                "WECHAT_H5_PAY",
                "WECHAT_MINIAPP_PAY",
                "BANK",
                "CASH",
                "POINTS"
        );
        assertThat(PayType.values()).extracting(Enum::name)
                .containsExactlyElementsOf(
                        java.util.Arrays.stream(PaymentType.values()).map(Enum::name).toList()
                );
    }
}
