package tz.co.kobatrust.loan.infrastructure.messaging;

import reactor.core.publisher.Mono;
import tz.co.kobatrust.loan.domain.event.DomainEvent;

/**
 * Interface for publishing domain events.
 */
public interface EventPublisher {
    /**
     * Publishes a domain event.
     *
     * @param event the domain event to publish
     * @return a Mono representing the async operation
     */
    Mono<Void> publish(DomainEvent event);
}
