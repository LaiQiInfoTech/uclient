package cn.firco.uclient;

import cn.firco.base.Result;
import cn.firco.uclient.value.ExchangeRateQuote;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Currency;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

class UserverExchangeRateTest {
    @Test
    void queriesThePublicApiAndPreservesQuoteAndFailure() throws Exception {
        try (MockWebServer server = new MockWebServer()) {
            server.enqueue(new MockResponse().setBody("""
                    {"code":"1","msg":"no error","isf":false,"data":{
                      "base":"USD","quote":"CNY","rate":6.654412345678901234567890123456789,"date":"2026-11-27","source":"ECB"
                    }}
                    """));
            server.enqueue(new MockResponse().setBody("""
                    {"code":"RATE_UNAVAILABLE","msg":"汇率不可用","isf":true}
                    """));
            Userver userver = new Userver(UserverConfig.builder()
                    .baseUrl("example.test").apiUrl(server.url("/public").toString()).build());
            Currency usd = Currency.getInstance("USD");
            Currency cny = Currency.getInstance("CNY");

            Result<ExchangeRateQuote> rate = userver.exchangeRate(usd, cny);
            assertThat(rate.getData()).isEqualTo(new ExchangeRateQuote(
                    usd, cny, new BigDecimal("6.654412345678901234567890123456789"), LocalDate.of(2026, 11, 27), "ECB"));
            RecordedRequest request = server.takeRequest(2, TimeUnit.SECONDS);
            assertThat(request.getMethod()).isEqualTo("GET");
            assertThat(request.getRequestUrl().encodedPath()).isEqualTo("/public/exchange-rate");
            assertThat(request.getRequestUrl().queryParameter("base")).isEqualTo("USD");
            assertThat(request.getRequestUrl().queryParameter("quote")).isEqualTo("CNY");
            assertThat(request.getHeader("Authorization")).isNull();

            Result<ExchangeRateQuote> unavailable = userver.exchangeRate(Currency.getInstance("ISK"), cny);
            assertThat(unavailable.isFailed()).isTrue();
            assertThat(unavailable.getCode()).isEqualTo(ExchangeRateQuote.RATE_UNAVAILABLE);
        }
    }
}
