package tz.co.kobatrust.loan.infrastructure.messaging;

import reactor.core.publisher.Mono;
import tz.co.kobatrust.loan.domain.event.DomainEvent;

public interface EventPublisher {
    Mono<Void> publish(DomainEvent event);
}
