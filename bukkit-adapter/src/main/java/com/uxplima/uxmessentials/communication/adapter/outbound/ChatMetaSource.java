package com.uxplima.uxmessentials.communication.adapter.outbound;

import java.util.UUID;

import org.jspecify.annotations.NullMarked;

@NullMarked
public interface ChatMetaSource {

    ChatMeta metaFor(UUID who);

    static ChatMetaSource empty() {
        return who -> ChatMeta.empty();
    }
}
