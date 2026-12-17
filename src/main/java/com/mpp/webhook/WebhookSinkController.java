package com.mpp.webhook;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// Stand-in for a merchant's webhook receiver, so the outbox -> Kafka -> webhook
// flow can be exercised end to end without a real external merchant system.
@RestController
@RequestMapping("/internal/webhook-sink")
public class WebhookSinkController {

    private static final Logger logger = LoggerFactory.getLogger(WebhookSinkController.class);

    @PostMapping
    public ResponseEntity<Void> receive(@RequestBody String payload) {
        logger.info("Webhook sink received: {}", payload);
        return ResponseEntity.ok().build();
    }
}
