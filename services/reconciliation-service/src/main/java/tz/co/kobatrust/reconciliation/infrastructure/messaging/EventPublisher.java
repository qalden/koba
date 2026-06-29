package tz.co.kobatrust.reconciliation.infrastructure.messaging;

import reactor.core.publisher.Mono;
import tz.co.kobatrust.reconciliation.domain.event.DomainEvent;

public interface EventPublisher {
    Mono<Void> publish(DomainEvent event);
}
