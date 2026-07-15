package dev.w0fv1.uclient.value;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.w0fv1.uclient.value.eunm.PaymentType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserverWebsitePaymentTest {
    private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();

    @Test
    void deserializesOnlineProperty() throws Exception {
        UserverWebsitePayment payment = objectMapper.readValue("{\"online\":false}", UserverWebsitePayment.class);

        assertFalse(payment.isOnline());
    }

    @Test
    void serializesOnlinePropertyWithCanonicalName() throws Exception {
        UserverWebsitePayment payment = new UserverWebsitePayment();
        payment.setOnline(true);

        JsonNode json = objectMapper.valueToTree(payment);

        assertTrue(json.get("online").booleanValue());
        assertFalse(json.has("isOnline"));
    }

    @Test
    void paymentNotificationPreservesFinalPaymentType() {
        UserverWebsitePayment payment = new UserverWebsitePayment();
        payment.setPaymentType(PaymentType.POINTS);

        UserverPaymentNotify notify = new UserverPaymentNotify(payment);

        assertTrue(notify.getPaymentType() == PaymentType.POINTS);
    }

    @Test
    void serializesReservedRefundAmountAsDecimal() {
        UserverWebsitePayment payment = new UserverWebsitePayment();
        payment.setReservedRefundAmount(new BigDecimal("12.30"));

        JsonNode json = objectMapper.valueToTree(payment);

        assertEquals(
                0,
                new BigDecimal("12.30").compareTo(json.get("reservedRefundAmount").decimalValue())
        );
    }
}
