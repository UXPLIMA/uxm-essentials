package com.uxplima.uxmessentials.vote.domain;

import com.uxplima.uxmessentials.shared.domain.message.MessageKey;

public enum VoteMessageKey implements MessageKey {
    VOTE_THANKS("vote.thanks"),

    VOTE_LINKS_HEADER("vote.links.header"),
    VOTE_LINKS_ENTRY("vote.links.entry"),
    VOTE_LINKS_EMPTY("vote.links.empty"),

    VOTEPARTY_STATUS("voteparty.status"),
    VOTEPARTY_REACHED("voteparty.reached"),

    VOTE_TESTREWARD("vote.testreward"),

    VOTE_CLAIM_PAID("vote.claim.paid"),
    VOTE_CLAIM_EMPTY("vote.claim.empty"),

    VOTE_PLAYERS_ONLY("vote.players-only"),

    VOTE_TOTAL("vote.total"),

    VOTE_TOTAL_UNKNOWN("vote.total.unknown"),

    VOTE_STREAK("vote.streak"),

    VOTE_TOP_HEADER("vote.top.header"),
    VOTE_TOP_ENTRY("vote.top.entry"),
    VOTE_TOP_EMPTY("vote.top.empty"),

    VOTEPARTY_ANNOUNCE("voteparty.announce"),

    VOTEPARTY_FORCED("voteparty.forced"),

    VOTEPARTY_COUNT_SET("voteparty.count-set"),

    VOTE_ADMIN_GAVE("vote.admin.gave"),

    VOTE_ADMIN_RESET("vote.admin.reset"),

    VOTE_NEXT_HEADER("vote.next.header"),
    VOTE_NEXT_ENTRY("vote.next.entry"),
    VOTE_NEXT_AVAILABLE("vote.next.available"),
    VOTE_NEXT_NONE("vote.next.none"),

    VOTE_LAST_HEADER("vote.last.header"),
    VOTE_LAST_ENTRY("vote.last.entry"),
    VOTE_LAST_NEVER("vote.last.never"),

    VOTE_REMINDER("vote.reminder"),
    VOTE_REMIND_ENABLED("vote.remind.enabled"),
    VOTE_REMIND_DISABLED("vote.remind.disabled"),

    VOTE_BROADCASTS_SHOWN("vote.broadcasts.shown"),
    VOTE_BROADCASTS_HIDDEN("vote.broadcasts.hidden"),

    VOTE_GUI_TITLE("vote.gui.title"),
    VOTE_GUI_PREV("vote.gui.prev"),
    VOTE_GUI_NEXT("vote.gui.next"),
    VOTE_GUI_SITE_VOTABLE("vote.gui.site.votable"),
    VOTE_GUI_SITE_COOLDOWN("vote.gui.site.cooldown"),
    VOTE_GUI_CLICK("vote.gui.click");

    private final String key;

    VoteMessageKey(String key) {
        this.key = key;
    }

    @Override
    public String key() {
        return key;
    }
}
