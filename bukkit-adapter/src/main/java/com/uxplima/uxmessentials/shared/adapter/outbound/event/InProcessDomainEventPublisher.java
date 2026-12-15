package com.uxplima.uxmessentials.shared.adapter.outbound.event;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

import com.uxplima.uxmessentials.shared.application.port.DomainEventPublisher;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.domain.DomainEvent;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class InProcessDomainEventPublisher implements DomainEventPublisher {

    private final Logger log;
    private final List<Consumer<DomainEvent>> subscribers = new CopyOnWriteArrayList<>();

    public InProcessDomainEventPublisher(Logger log) {
        this.log = Objects.requireNonNull(log, "log");
    }

    public void subscribe(Consumer<DomainEvent> subscriber) {
        subscribers.add(Objects.requireNonNull(subscriber, "subscriber"));
    }

    public void unsubscribe(Consumer<DomainEvent> subscriber) {
        subscribers.remove(Objects.requireNonNull(subscriber, "subscriber"));
    }

    @Override
    public void publish(DomainEvent event) {
        Objects.requireNonNull(event, "event");
        for (Consumer<DomainEvent> subscriber : subscribers) {
            dispatch(subscriber, event);
        }
    }

    private void dispatch(Consumer<DomainEvent> subscriber, DomainEvent event) {
        try {
            subscriber.accept(event);
        } catch (RuntimeException failure) {
            log.error("domain-event subscriber failed for " + event.getClass().getSimpleName(), failure);
        }
    }
}
