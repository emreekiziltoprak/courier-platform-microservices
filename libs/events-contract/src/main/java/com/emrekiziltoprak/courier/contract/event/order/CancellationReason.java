package com.emrekiziltoprak.courier.contract.event.order;

public enum CancellationReason {
    OUT_OF_STOCK,
    PAYMENT_DECLINED,
    NO_COURIER_AVAILABLE,
    TIMEOUT,
    CUSTOMER_REQUEST
}
