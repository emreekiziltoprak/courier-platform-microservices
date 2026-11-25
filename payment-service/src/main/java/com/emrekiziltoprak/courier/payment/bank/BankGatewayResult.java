package com.emrekiziltoprak.courier.payment.bank;

import java.util.Objects;

public sealed interface BankGatewayResult {

    record Approved(String authorizationRef) implements BankGatewayResult {
        public Approved {
            Objects.requireNonNull(authorizationRef, "authorizationRef cant be null");
        }
    }

    record Captured() implements BankGatewayResult {
    }

    record Declined(String reason) implements BankGatewayResult {
        public Declined {
            Objects.requireNonNull(reason, "reason cant be null");
        }
    }
}
