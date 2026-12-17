package com.mpp.payment;

import java.time.Instant;
import java.util.UUID;

public record Payment(
        UUID id,
        String idempotencyKey,
        long amountMinorUnits,
        String currency,
        PaymentStatus status,
        long refundedAmountMinorUnits,
        Instant createdAt) {

    public Payment withStatus(PaymentStatus newStatus) {
        return new Payment(id, idempotencyKey, amountMinorUnits, currency, newStatus,
                refundedAmountMinorUnits, createdAt);
    }

    public Payment withRefund(long totalRefunded, PaymentStatus newStatus) {
        return new Payment(id, idempotencyKey, amountMinorUnits, currency, newStatus,
                totalRefunded, createdAt);
    }
}
