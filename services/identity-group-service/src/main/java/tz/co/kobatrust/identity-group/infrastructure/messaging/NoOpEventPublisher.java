package tz.co.kobatrust.identity_group.infrastructure.messaging;

import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.identity_group.domain.event.DomainEvent;

@Component
@Primary
public class NoOpEventPublisher implements EventPublisher {
    @Override
    public Mono<Void> publish(DomainEvent event) {
        // No-op: events are not published for now
        // In production, this would integrate with Kafka
        return Mono.empty();
    }
}
