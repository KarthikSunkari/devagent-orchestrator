package dev.devagent.events;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;

@Configuration
public class AuditPublisherConfiguration {
    @Bean
    @ConditionalOnProperty(name = "devagent.kafka.enabled", havingValue = "true")
    AuditEventPublisher kafkaAuditPublisher(KafkaTemplate<String, Object> kafkaTemplate) {
        return event -> kafkaTemplate.send("devagent.audit", event.runId().toString(), event);
    }

    @Bean
    @ConditionalOnProperty(name = "devagent.kafka.enabled", havingValue = "false", matchIfMissing = true)
    AuditEventPublisher loggingAuditPublisher() {
        Logger log = LoggerFactory.getLogger("devagent.audit");
        return event -> log.info("audit_event={}", event);
    }
}

