package com.uxplima.uxmessentials.npc.domain;

public enum NpcError {
    NOT_FOUND(NpcMessageKey.NPC_NOT_FOUND),

    NAME_TAKEN(NpcMessageKey.NPC_NAME_TAKEN),

    LIMIT_REACHED(NpcMessageKey.NPC_LIMIT_REACHED),

    ACTION_INDEX_INVALID(NpcMessageKey.NPC_ACTION_INDEX_INVALID),

    SKIN_ONLY_PLAYER(NpcMessageKey.NPC_SKIN_ONLY_PLAYER),

    INVALID_SCOPE(NpcMessageKey.NPC_SCOPE_INVALID);

    private final NpcMessageKey messageKey;

    NpcError(NpcMessageKey messageKey) {
        this.messageKey = messageKey;
    }

    public NpcMessageKey messageKey() {
        return messageKey;
    }
}
