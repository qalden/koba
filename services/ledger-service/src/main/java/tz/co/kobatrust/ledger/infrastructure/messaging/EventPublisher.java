package tz.co.kobatrust.ledger.infrastructure.messaging;

import reactor.core.publisher.Mono;
import tz.co.kobatrust.ledger.domain.event.DomainEvent;

public interface EventPublisher {
    Mono<Void> publish(DomainEvent event);
}
