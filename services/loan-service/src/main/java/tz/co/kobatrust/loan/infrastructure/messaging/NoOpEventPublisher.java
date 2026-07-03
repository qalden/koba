package tz.co.kobatrust.loan.infrastructure.messaging;

import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.loan.domain.event.DomainEvent;

/**
 * No-operation implementation of EventPublisher.
 * Used for scenarios where event publishing is not required.
 */
@Component
public final class NoOpEventPublisher implements EventPublisher {
    /**
     * Publishes a domain event by returning an empty Mono.
     *
     * @param event the domain event to publish
     * @return an empty Mono
     */
    @Override
    public Mono<Void> publish(final DomainEvent event) {
        return Mono.empty();
    }
}
