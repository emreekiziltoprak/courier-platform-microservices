package com.emrekiziltoprak.courier.orderservice.pricing;

import com.emrekiziltoprak.courier.contract.geo.Location;
import com.emrekiziltoprak.courier.contract.payment.Amount;
import com.emrekiziltoprak.courier.orderservice.entity.OrderItem;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Currency;
import java.util.List;
import java.util.Objects;

@Component
public class FakePriceCalculator implements PriceCalculator {

    private static final BigDecimal UNIT_PRICE = BigDecimal.valueOf(50);
    private static final Currency CURRENCY = Currency.getInstance("TRY");

    @Override
    public Amount calculate(List<OrderItem> items, Location pickup, Location dropoff) {
        Objects.requireNonNull(items, "items cant be null");
        BigDecimal total = items.stream()
                .map(item -> UNIT_PRICE.multiply(BigDecimal.valueOf(item.quantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new Amount(total, CURRENCY);
    }
}
