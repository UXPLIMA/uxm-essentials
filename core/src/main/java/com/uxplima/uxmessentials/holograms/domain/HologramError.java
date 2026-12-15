package com.uxplima.uxmessentials.holograms.domain;

public enum HologramError {
    NOT_FOUND(HologramsMessageKey.HOLOGRAM_NOT_FOUND),

    NAME_TAKEN(HologramsMessageKey.HOLOGRAM_NAME_TAKEN),

    LINE_INDEX_OUT_OF_RANGE(HologramsMessageKey.HOLOGRAM_LINE_INDEX_INVALID),

    WOULD_BE_EMPTY(HologramsMessageKey.HOLOGRAM_MIN_ONE_LINE),

    NOT_TEXT_HOLOGRAM(HologramsMessageKey.HOLOGRAM_PAGE_NOT_TEXT),

    NOT_MULTI_PAGE(HologramsMessageKey.HOLOGRAM_PAGE_NOT_MULTIPAGE),

    PAGE_INDEX_OUT_OF_RANGE(HologramsMessageKey.HOLOGRAM_PAGE_INDEX_INVALID),

    ACTION_INDEX_OUT_OF_RANGE(HologramsMessageKey.HOLOGRAM_ACTION_INDEX_INVALID),

    INVALID_SCOPE(HologramsMessageKey.HOLOGRAM_SCOPE_INVALID);

    private final HologramsMessageKey messageKey;

    HologramError(HologramsMessageKey messageKey) {
        this.messageKey = messageKey;
    }

    public HologramsMessageKey messageKey() {
        return messageKey;
    }
}
