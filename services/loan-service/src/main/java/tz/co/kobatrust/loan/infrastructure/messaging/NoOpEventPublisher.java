package tz.co.kobatrust.loan.infrastructure.messaging;

import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.loan.domain.event.DomainEvent;

@Component
public class NoOpEventPublisher implements EventPublisher {
    @Override
    public Mono<Void> publish(DomainEvent event) {
        return Mono.empty();
    }
}
