package com.mpp.payment;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import com.mpp.outbox.OutboxEvent;
import com.mpp.outbox.OutboxRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.ObjectMapper;

@Service
public class PaymentService {

    private static final Logger logger = LoggerFactory.getLogger(PaymentService.class);

    private final PaymentRepository paymentRepository;
    private final OutboxRepository outboxRepository;
    private final TransactionTemplate transaction;
    private final ObjectMapper objectMapper;

    public PaymentService(PaymentRepository paymentRepository, OutboxRepository outboxRepository,
                          TransactionTemplate transaction, ObjectMapper objectMapper) {
        this.paymentRepository = paymentRepository;
        this.outboxRepository = outboxRepository;
        this.transaction = transaction;
        this.objectMapper = objectMapper;
    }

    public Payment create(String idempotencyKey, CreatePaymentRequest request) {
        var existing = paymentRepository.findByIdempotencyKey(idempotencyKey);
        if (existing.isPresent()) {
            return existing.get();
        }

        // Microseconds is the precision PostgreSQL keeps.
        var payment = new Payment(UUID.randomUUID(), idempotencyKey, request.amountMinorUnits(),
                request.currency(), PaymentStatus.CREATED, 0, Instant.now().truncatedTo(ChronoUnit.MICROS));

        try {
            transaction.executeWithoutResult(tx -> {
                paymentRepository.insert(payment);
                outboxRepository.insert(eventFor(payment, "PaymentCreated"));
            });
            return payment;
        } catch (DataAccessException ex) {
            // Unique constraint race on idempotency_key: another request won, return its payment.
            return paymentRepository.findByIdempotencyKey(idempotencyKey).orElseThrow(() -> ex);
        }
    }

    public Payment findById(UUID id) {
        return paymentRepository.findById(id).orElseThrow(() -> new PaymentNotFoundException(id));
    }

    public Payment authorize(UUID id) {
        return transition(id, PaymentStatus.AUTHORIZED, "PaymentAuthorized");
    }

    public Payment capture(UUID id) {
        return transition(id, PaymentStatus.CAPTURED, "PaymentCaptured");
    }

    public Payment settle(UUID id) {
        return transition(id, PaymentStatus.SETTLED, "PaymentSettled");
    }

    public Payment cancel(UUID id) {
        return transition(id, PaymentStatus.CANCELLED, "PaymentCancelled");
    }

    public Payment fail(UUID id) {
        return transition(id, PaymentStatus.FAILED, "PaymentFailed");
    }

    public Payment refund(UUID id, Long amountMinorUnits) {
        return transaction.execute(tx -> {
            var payment = lock(id);
            PaymentStateMachine.assertCanRefund(payment.status());

            long refundAmount = amountMinorUnits != null
                    ? amountMinorUnits
                    : payment.amountMinorUnits() - payment.refundedAmountMinorUnits();
            long remaining = payment.amountMinorUnits() - payment.refundedAmountMinorUnits();

            // Compared with the remainder so that a huge amount cannot overflow the sum.
            if (refundAmount <= 0 || refundAmount > remaining) {
                logger.warn("Rejected refund of {} for payment {} (already refunded {} of {})",
                        refundAmount, payment.id(), payment.refundedAmountMinorUnits(), payment.amountMinorUnits());
                throw new InvalidRefundAmountException("Refund amount is invalid for this payment");
            }

            long totalRefunded = payment.refundedAmountMinorUnits() + refundAmount;
            var newStatus = totalRefunded == payment.amountMinorUnits() ? PaymentStatus.REFUNDED : payment.status();
            var updated = payment.withRefund(totalRefunded, newStatus);

            paymentRepository.update(updated);
            outboxRepository.insert(eventFor(updated, "PaymentRefunded"));
            return updated;
        });
    }

    private Payment transition(UUID id, PaymentStatus to, String eventType) {
        return transaction.execute(tx -> {
            var payment = lock(id);
            PaymentStateMachine.assertTransition(payment.status(), to);
            var updated = payment.withStatus(to);

            paymentRepository.update(updated);
            outboxRepository.insert(eventFor(updated, eventType));
            return updated;
        });
    }

    private Payment lock(UUID id) {
        return paymentRepository.findByIdForUpdate(id).orElseThrow(() -> new PaymentNotFoundException(id));
    }

    private OutboxEvent eventFor(Payment payment, String eventType) {
        return OutboxEvent.of("Payment", payment.id(), eventType,
                objectMapper.writeValueAsString(PaymentResponse.from(payment)));
    }
}
