package tz.co.kobatrust.reconciliation.infrastructure.messaging;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.reconciliation.domain.event.DomainEvent;

@Component
@ConditionalOnMissingBean(EventPublisher.class)
public class NoOpEventPublisher implements EventPublisher {
    @Override
    public Mono<Void> publish(DomainEvent event) {
        return Mono.empty();
    }
}
