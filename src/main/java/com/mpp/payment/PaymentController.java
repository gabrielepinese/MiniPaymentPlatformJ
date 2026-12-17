package com.mpp.payment;

import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/payments")
@Validated
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping
    public ResponseEntity<PaymentResponse> create(
            @RequestHeader("Idempotency-Key")
            @NotBlank(message = "Idempotency-Key header is required")
            String idempotencyKey,
            @Valid @RequestBody CreatePaymentRequest request) {
        var payment = paymentService.create(idempotencyKey, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(PaymentResponse.from(payment));
    }

    @GetMapping("/{id}")
    public PaymentResponse getById(@PathVariable UUID id) {
        return PaymentResponse.from(paymentService.findById(id));
    }

    @PostMapping("/{id}/authorize")
    public PaymentResponse authorize(@PathVariable UUID id) {
        return PaymentResponse.from(paymentService.authorize(id));
    }

    @PostMapping("/{id}/capture")
    public PaymentResponse capture(@PathVariable UUID id) {
        return PaymentResponse.from(paymentService.capture(id));
    }

    @PostMapping("/{id}/settle")
    public PaymentResponse settle(@PathVariable UUID id) {
        return PaymentResponse.from(paymentService.settle(id));
    }

    @PostMapping("/{id}/cancel")
    public PaymentResponse cancel(@PathVariable UUID id) {
        return PaymentResponse.from(paymentService.cancel(id));
    }

    @PostMapping("/{id}/fail")
    public PaymentResponse fail(@PathVariable UUID id) {
        return PaymentResponse.from(paymentService.fail(id));
    }

    @PostMapping("/{id}/refund")
    public PaymentResponse refund(@PathVariable UUID id, @Valid @RequestBody RefundRequest request) {
        return PaymentResponse.from(paymentService.refund(id, request.amountMinorUnits()));
    }
}
