package com.uxplima.uxmessentials.migration.convert.litebans.parse;

import java.util.Objects;
import java.util.regex.Pattern;

import org.jspecify.annotations.NullMarked;

@NullMarked
public final class LiteBansTables {

    private static final Pattern SAFE_PREFIX = Pattern.compile("[a-z0-9_]+");

    private final String bans;
    private final String mutes;
    private final String warnings;
    private final String history;

    public LiteBansTables(String tablePrefix) {
        Objects.requireNonNull(tablePrefix, "tablePrefix");
        String prefix = tablePrefix.strip();
        if (prefix.isEmpty() || !SAFE_PREFIX.matcher(prefix).matches()) {
            throw new IllegalArgumentException(
                    "litebans table prefix must match [a-z0-9_]+ (a table name cannot be a bind parameter): "
                            + tablePrefix);
        }
        this.bans = prefix + "bans";
        this.mutes = prefix + "mutes";
        this.warnings = prefix + "warnings";
        this.history = prefix + "history";
    }

    public String selectBans() {
        return select(bans);
    }

    public String selectMutes() {
        return select(mutes);
    }

    public String selectWarnings() {
        return "SELECT uuid, ip, reason, banned_by_uuid, banned_by_name, time, until, "
                + "ipban, ipban_wildcard, active, warned FROM " + warnings;
    }

    public String selectHistory() {
        return "SELECT uuid, name, date FROM " + history;
    }

    private static String select(String table) {
        return "SELECT uuid, ip, reason, banned_by_uuid, banned_by_name, time, until, "
                + "ipban, ipban_wildcard, active FROM " + table;
    }
}
