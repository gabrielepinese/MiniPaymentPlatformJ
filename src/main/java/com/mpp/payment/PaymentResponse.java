package com.mpp.payment;

import java.time.Instant;
import java.util.UUID;

public record PaymentResponse(
        UUID id,
        long amountMinorUnits,
        String currency,
        PaymentStatus status,
        long refundedAmountMinorUnits,
        Instant createdAt) {

    public static PaymentResponse from(Payment payment) {
        return new PaymentResponse(payment.id(), payment.amountMinorUnits(), payment.currency(),
                payment.status(), payment.refundedAmountMinorUnits(), payment.createdAt());
    }
}
