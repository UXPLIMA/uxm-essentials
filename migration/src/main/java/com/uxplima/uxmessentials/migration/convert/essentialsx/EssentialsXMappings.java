package com.uxplima.uxmessentials.migration.convert.essentialsx;

import java.util.List;

import com.uxplima.uxmessentials.migration.MappingRow;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class EssentialsXMappings {

    private static final List<MappingRow> ROWS = List.of(
            new MappingRow("homes.<name>", "Home", "homes", "UserdataMapper", "(uuid, homeName)"),
            new MappingRow("money", "Wallet", "economy", "UserdataMapper", "uuid"),
            new MappingRow("mail", "Mailbox", "messaging", "UserdataMapper", "uuid"),
            new MappingRow("warps/<name>", "Warp", "warps", "WarpMapper", "warpName"),
            new MappingRow("kits.yml entry", "KitDefinition", "kits", "KitMapper", "kitName"),
            new MappingRow("jailed + jail", "ModerationProfile", "moderation", "JailMuteMapper", "uuid"),
            new MappingRow("muted + muteTimeout", "ModerationProfile", "moderation", "JailMuteMapper", "uuid"));

    private EssentialsXMappings() {}

    public static List<MappingRow> rows() {
        return ROWS;
    }
}
