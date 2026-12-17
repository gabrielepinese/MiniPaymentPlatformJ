package com.mpp.outbox;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.header.internals.RecordHeader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class OutboxPublisher {

    private static final Logger logger = LoggerFactory.getLogger(OutboxPublisher.class);

    private final OutboxRepository outboxRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final String topic;
    private final int batchSize;

    public OutboxPublisher(OutboxRepository outboxRepository,
                           KafkaTemplate<String, String> kafkaTemplate,
                           @Value("${app.outbox.topic}") String topic,
                           @Value("${app.outbox.batch-size}") int batchSize) {
        this.outboxRepository = outboxRepository;
        this.kafkaTemplate = kafkaTemplate;
        this.topic = topic;
        this.batchSize = batchSize;
    }

    @Scheduled(fixedDelayString = "${app.outbox.poll-interval-ms}")
    public void publishPending() {
        for (var event : outboxRepository.findUnpublished(batchSize)) {
            try {
                var record = new ProducerRecord<>(topic, event.aggregateId().toString(), event.payload());
                record.headers().add(new RecordHeader("eventType",
                        event.eventType().getBytes(StandardCharsets.UTF_8)));
                kafkaTemplate.send(record).get(5, TimeUnit.SECONDS);
                outboxRepository.markPublished(event.id());
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                return;
            } catch (Exception ex) {
                logger.error("Failed to publish outbox event {} ({}), will retry next poll",
                        event.id(), event.eventType(), ex);
            }
        }
    }
}
