package tz.co.kobatrust.identity_group.infrastructure.messaging;

import reactor.core.publisher.Mono;
import tz.co.kobatrust.identity_group.domain.event.DomainEvent;

public interface EventPublisher {
    Mono<Void> publish(DomainEvent event);
}
