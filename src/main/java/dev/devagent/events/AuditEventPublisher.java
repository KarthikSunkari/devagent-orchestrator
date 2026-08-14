package dev.devagent.events;

import java.time.Instant;
import java.util.UUID;

public interface AuditEventPublisher {
    void publish(AuditEvent event);

    record AuditEvent(UUID runId, String type, String actor, Instant occurredAt) {
        public static AuditEvent now(UUID runId, String type, String actor) {
            return new AuditEvent(runId, type, actor, Instant.now());
        }
    }
}

