package com.uxplima.uxmessentials.itemworld.domain;

public enum ItemWorldError {
    UNKNOWN_ITEM(ItemworldMessageKey.UNKNOWN_ITEM),

    AMOUNT_OUT_OF_RANGE(ItemworldMessageKey.AMOUNT_OUT_OF_RANGE),

    UNKNOWN_ENCHANT(ItemworldMessageKey.ENCHANT_UNKNOWN),

    BAD_TIME(ItemworldMessageKey.BAD_TIME),

    BAD_WEATHER(ItemworldMessageKey.BAD_WEATHER),

    UNKNOWN_MOB(ItemworldMessageKey.SPAWNMOB_UNKNOWN),

    UNKNOWN_TARGET(ItemworldMessageKey.UNKNOWN_TARGET),

    NO_ITEM_IN_HAND(ItemworldMessageKey.NO_ITEM_IN_HAND),

    COMMAND_DISABLED(ItemworldMessageKey.COMMAND_DISABLED);

    private final ItemworldMessageKey messageKey;

    ItemWorldError(ItemworldMessageKey messageKey) {
        this.messageKey = messageKey;
    }

    public ItemworldMessageKey messageKey() {
        return messageKey;
    }
}
