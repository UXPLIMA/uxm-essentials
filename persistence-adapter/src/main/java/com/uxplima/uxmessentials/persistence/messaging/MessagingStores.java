package com.uxplima.uxmessentials.persistence.messaging;

import java.util.Objects;

import com.uxplima.uxmessentials.messaging.application.port.IgnoreStore;
import com.uxplima.uxmessentials.messaging.application.port.MailRepository;
import com.uxplima.uxmessentials.messaging.application.port.ReplyPartnerStore;
import com.uxplima.uxmessentials.messaging.application.port.SpyTargetStore;
import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class MessagingStores {

    private MessagingStores() {}

    public static MailRepository mail(Persistence persistence) {
        Objects.requireNonNull(persistence, "persistence");
        return new JooqMailRepository(persistence.dsl());
    }

    public static IgnoreStore ignores(Persistence persistence) {
        return cachedIgnores(persistence);
    }

    public static CachedIgnoreStore cachedIgnores(Persistence persistence) {
        Objects.requireNonNull(persistence, "persistence");
        return new CachedIgnoreStore(new JooqIgnoreStore(persistence.dsl()));
    }

    public static SpyTargetStore spyTargets(Persistence persistence) {
        Objects.requireNonNull(persistence, "persistence");
        return new JooqSpyTargetStore(persistence.dsl());
    }

    public static ReplyPartnerStore replyPartners(Persistence persistence) {
        Objects.requireNonNull(persistence, "persistence");
        return new JooqReplyPartnerStore(persistence.dsl());
    }
}
