package com.mpp.payment;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.Optional;
import java.util.UUID;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class PaymentRepository {

    private final JdbcClient jdbc;

    public PaymentRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public void insert(Payment payment) {
        jdbc.sql("""
                INSERT INTO payments (id, idempotency_key, amount_minor_units, currency, status,
                                      refunded_amount_minor_units, created_at)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """)
                .params(payment.id(), payment.idempotencyKey(), payment.amountMinorUnits(),
                        payment.currency(), payment.status().name(), payment.refundedAmountMinorUnits(),
                        Timestamp.from(payment.createdAt()))
                .update();
    }

    public Optional<Payment> findById(UUID id) {
        return jdbc.sql("SELECT * FROM payments WHERE id = ?").param(id).query(this::map).optional();
    }

    /** Locks the row until the surrounding transaction ends. */
    public Optional<Payment> findByIdForUpdate(UUID id) {
        return jdbc.sql("SELECT * FROM payments WHERE id = ? FOR UPDATE").param(id).query(this::map).optional();
    }

    public Optional<Payment> findByIdempotencyKey(String key) {
        return jdbc.sql("SELECT * FROM payments WHERE idempotency_key = ?").param(key).query(this::map).optional();
    }

    public void update(Payment payment) {
        jdbc.sql("UPDATE payments SET status = ?, refunded_amount_minor_units = ? WHERE id = ?")
                .params(payment.status().name(), payment.refundedAmountMinorUnits(), payment.id())
                .update();
    }

    private Payment map(ResultSet rs, int rowNum) throws SQLException {
        return new Payment(
                rs.getObject("id", UUID.class),
                rs.getString("idempotency_key"),
                rs.getLong("amount_minor_units"),
                rs.getString("currency"),
                PaymentStatus.valueOf(rs.getString("status")),
                rs.getLong("refunded_amount_minor_units"),
                rs.getTimestamp("created_at").toInstant());
    }
}
