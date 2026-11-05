package com.emrekiziltoprak.courier.contract.payment;

import java.math.BigDecimal;
import java.util.Currency;
import java.util.Objects;

public record Amount(BigDecimal totalAmount, Currency currency) {
    public Amount {
        Objects.requireNonNull(totalAmount, "totalAmount cant be null");
        Objects.requireNonNull(currency, "currency cant be null");
    }
}
