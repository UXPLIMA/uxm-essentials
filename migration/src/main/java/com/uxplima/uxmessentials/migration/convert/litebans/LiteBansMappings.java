package com.uxplima.uxmessentials.migration.convert.litebans;

import java.util.List;

import com.uxplima.uxmessentials.migration.MappingRow;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class LiteBansMappings {

    private static final List<MappingRow> ROWS = List.of(
            new MappingRow("litebans_bans (ipban=0)", "TempbanState", "moderation", "LiteBansBanMapper", "uuid"),
            new MappingRow("litebans_bans (ipban=1)", "IpBan", "moderation", "LiteBansBanMapper", "ip"),
            new MappingRow("litebans_mutes", "ModerationProfile", "moderation", "LiteBansMuteMapper", "uuid"),
            new MappingRow("litebans_warnings", "Warn", "moderation", "LiteBansWarnMapper", "(uuid, issuedAt)"));

    private LiteBansMappings() {}

    public static List<MappingRow> rows() {
        return ROWS;
    }
}
