package tz.co.kobatrust.ledger.infrastructure.messaging;

import reactor.core.publisher.Mono;
import tz.co.kobatrust.ledger.domain.event.DomainEvent;

public class NoOpEventPublisher implements EventPublisher {
    @Override
    public Mono<Void> publish(DomainEvent event) {
        return Mono.empty();
    }
}
