package com.mpp.payment;

import java.util.Map;
import java.util.Set;

public final class PaymentStateMachine {

    private static final Map<PaymentStatus, Set<PaymentStatus>> ALLOWED_TRANSITIONS = Map.of(
            PaymentStatus.CREATED, Set.of(PaymentStatus.AUTHORIZED, PaymentStatus.FAILED, PaymentStatus.CANCELLED),
            PaymentStatus.AUTHORIZED, Set.of(PaymentStatus.CAPTURED, PaymentStatus.FAILED, PaymentStatus.CANCELLED),
            PaymentStatus.CAPTURED, Set.of(PaymentStatus.SETTLED, PaymentStatus.REFUNDED),
            PaymentStatus.SETTLED, Set.of(PaymentStatus.REFUNDED),
            PaymentStatus.FAILED, Set.of(),
            PaymentStatus.REFUNDED, Set.of(),
            PaymentStatus.CANCELLED, Set.of());

    private static final Set<PaymentStatus> REFUNDABLE_STATUSES =
            Set.of(PaymentStatus.CAPTURED, PaymentStatus.SETTLED);

    private PaymentStateMachine() {
    }

    public static void assertTransition(PaymentStatus from, PaymentStatus to) {
        if (!ALLOWED_TRANSITIONS.get(from).contains(to)) {
            throw new InvalidPaymentStateException("Cannot transition payment from " + from + " to " + to);
        }
    }

    public static void assertCanRefund(PaymentStatus status) {
        if (!REFUNDABLE_STATUSES.contains(status)) {
            throw new InvalidPaymentStateException("Cannot refund payment in status " + status);
        }
    }
}
