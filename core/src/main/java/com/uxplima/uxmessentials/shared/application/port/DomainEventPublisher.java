package com.uxplima.uxmessentials.shared.application.port;

import com.uxplima.uxmessentials.shared.domain.DomainEvent;

public interface DomainEventPublisher {

    void publish(DomainEvent event);
}
