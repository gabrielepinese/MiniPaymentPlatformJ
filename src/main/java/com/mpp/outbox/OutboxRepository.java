package com.mpp.outbox;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class OutboxRepository {

    private final JdbcClient jdbc;

    public OutboxRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    // Must be called inside the same transaction that writes the business row,
    // so both inserts commit or roll back together.
    public void insert(OutboxEvent event) {
        jdbc.sql("""
                INSERT INTO outbox_events (id, aggregate_type, aggregate_id, event_type, payload, created_at)
                VALUES (?, ?, ?, ?, ?, ?)
                """)
                .params(event.id(), event.aggregateType(), event.aggregateId(), event.eventType(),
                        event.payload(), Timestamp.from(event.createdAt()))
                .update();
    }

    public List<OutboxEvent> findUnpublished(int limit) {
        return jdbc.sql("SELECT * FROM outbox_events WHERE published_at IS NULL ORDER BY created_at LIMIT ?")
                .param(limit)
                .query((rs, rowNum) -> new OutboxEvent(
                        rs.getObject("id", UUID.class),
                        rs.getString("aggregate_type"),
                        rs.getObject("aggregate_id", UUID.class),
                        rs.getString("event_type"),
                        rs.getString("payload"),
                        rs.getTimestamp("created_at").toInstant()))
                .list();
    }

    public void markPublished(UUID id) {
        jdbc.sql("UPDATE outbox_events SET published_at = ? WHERE id = ?")
                .params(Timestamp.from(Instant.now()), id)
                .update();
    }
}
