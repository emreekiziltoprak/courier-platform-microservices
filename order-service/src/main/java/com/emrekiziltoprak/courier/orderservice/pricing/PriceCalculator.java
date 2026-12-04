package com.emrekiziltoprak.courier.orderservice.pricing;

import com.emrekiziltoprak.courier.contract.geo.Location;
import com.emrekiziltoprak.courier.contract.payment.Amount;
import com.emrekiziltoprak.courier.orderservice.entity.OrderItem;

import java.util.List;

public interface PriceCalculator {
    Amount calculate(List<OrderItem> items, Location pickup, Location dropoff);
}
