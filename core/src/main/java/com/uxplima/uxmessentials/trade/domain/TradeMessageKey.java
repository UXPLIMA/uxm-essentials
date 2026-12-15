package com.uxplima.uxmessentials.trade.domain;

import com.uxplima.uxmessentials.shared.domain.message.MessageKey;

public enum TradeMessageKey implements MessageKey {
    TRADE_REQUEST_SENT("trade.request-sent"),
    TRADE_REQUEST_RECEIVED("trade.request-received"),
    TRADE_REQUEST_EXPIRED("trade.request-expired"),
    TRADE_NO_REQUEST("trade.no-request"),
    TRADE_ACCEPTED("trade.accepted"),
    TRADE_DENIED("trade.denied"),

    TRADE_CANCELLED("trade.cancelled"),
    TRADE_COMPLETED("trade.completed"),

    TRADE_WINDOW_TITLE("trade.window.title"),
    TRADE_WINDOW_CONFIRM("trade.window.confirm"),
    TRADE_WINDOW_CONFIRM_LORE("trade.window.confirm-lore"),
    TRADE_WINDOW_CONFIRMED("trade.window.confirmed"),
    TRADE_WINDOW_CONFIRMED_LORE("trade.window.confirmed-lore"),
    TRADE_WINDOW_PARTNER_WAITING("trade.window.partner-waiting"),
    TRADE_WINDOW_PARTNER_CONFIRMED("trade.window.partner-confirmed"),

    TRADE_WINDOW_MONEY("trade.window.money"),
    TRADE_WINDOW_MONEY_AMOUNT("trade.window.money-amount"),
    TRADE_WINDOW_MONEY_CYCLE("trade.window.money-cycle"),
    TRADE_WINDOW_PARTNER_MONEY("trade.window.partner-money"),

    TRADE_WINDOW_EXPERIENCE("trade.window.experience"),
    TRADE_WINDOW_EXPERIENCE_AMOUNT("trade.window.experience-amount"),
    TRADE_WINDOW_PARTNER_EXPERIENCE("trade.window.partner-experience"),

    TRADE_MONEY_PROMPT("trade.money-prompt"),
    TRADE_MONEY_INVALID("trade.money-invalid"),
    TRADE_INSUFFICIENT_FUNDS("trade.insufficient-funds"),

    TRADE_EXPERIENCE_PROMPT("trade.experience-prompt"),
    TRADE_EXPERIENCE_INVALID("trade.experience-invalid"),

    TRADE_ALREADY_TRADING("trade.already-trading"),
    TRADE_TARGET_BUSY("trade.target-busy"),
    TRADE_CANNOT_TRADE_SELF("trade.cannot-trade-self"),
    TRADE_BLOCKED("trade.blocked"),
    TRADE_TOO_FAR("trade.too-far"),
    TRADE_ON_COOLDOWN("trade.on-cooldown"),
    TRADE_ITEM_BLACKLISTED("trade.item-blacklisted"),
    TRADE_CROSS_SERVER_DISABLED("trade.cross-server-disabled"),

    TRADE_CROSS_SERVER_REQUEST_SENT("trade.cross-server-request-sent"),
    TRADE_CROSS_SERVER_INCOMING("trade.cross-server-incoming"),
    TRADE_CROSS_SERVER_NOT_FOUND("trade.cross-server-not-found"),
    TRADE_CROSS_SERVER_DENIED("trade.cross-server-denied"),
    TRADE_CROSS_SERVER_CALLED_OFF("trade.cross-server-called-off"),
    TRADE_CROSS_SERVER_TIMEOUT("trade.cross-server-timeout"),
    TRADE_CROSS_SERVER_ACCEPTED_BUSY("trade.cross-server-accepted-busy"),
    TRADE_CROSS_SERVER_ESCROWED("trade.cross-server-escrowed"),
    TRADE_CROSS_SERVER_COMPLETED("trade.cross-server-completed"),

    TRADE_RETURNS_DELIVERED("trade.returns-delivered"),
    TRADE_RETURNS_KEPT("trade.returns-kept"),

    TRADE_USAGE("trade.usage"),

    TRADE_HUB_TILE("trade.hub-tile"),
    TRADE_PICK_TITLE("trade.pick-title");

    private final String key;

    TradeMessageKey(String key) {
        this.key = key;
    }

    @Override
    public String key() {
        return key;
    }
}
