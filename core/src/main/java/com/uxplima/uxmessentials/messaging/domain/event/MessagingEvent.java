package com.uxplima.uxmessentials.messaging.domain.event;

import com.uxplima.uxmessentials.shared.domain.DomainEvent;

public sealed interface MessagingEvent extends DomainEvent permits PrivateMessageSent, MailDelivered, HelpOpRaised {}
