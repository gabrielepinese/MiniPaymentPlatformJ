package com.mpp.payment;

import jakarta.validation.constraints.Positive;

public record RefundRequest(
        @Positive(message = "amountMinorUnits must be greater than zero when provided")
        Long amountMinorUnits) {
}
