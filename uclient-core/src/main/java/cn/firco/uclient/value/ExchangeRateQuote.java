package cn.firco.uclient.value;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Currency;

public record ExchangeRateQuote(Currency base, Currency quote, BigDecimal rate, LocalDate date, String source) {
    public static final String RATE_UNAVAILABLE = "RATE_UNAVAILABLE";
}
