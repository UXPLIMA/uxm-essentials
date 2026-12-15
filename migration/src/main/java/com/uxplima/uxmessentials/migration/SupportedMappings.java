package com.uxplima.uxmessentials.migration;

import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.migration.convert.SourceId;
import com.uxplima.uxmessentials.migration.convert.athelion.AthelionPlayerWarpsMappings;
import com.uxplima.uxmessentials.migration.convert.ax.AxPlayerWarpsMappings;
import com.uxplima.uxmessentials.migration.convert.decentholograms.DecentHologramsMappings;
import com.uxplima.uxmessentials.migration.convert.essentialsx.EssentialsXMappings;
import com.uxplima.uxmessentials.migration.convert.fancyholograms.FancyHologramsMappings;
import com.uxplima.uxmessentials.migration.convert.litebans.LiteBansMappings;
import com.uxplima.uxmessentials.migration.convert.live.LiveSourceMappings;
import com.uxplima.uxmessentials.migration.convert.multiverse.MultiverseMappings;
import com.uxplima.uxmessentials.migration.convert.olzie.OlziePlayerWarpsMappings;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class SupportedMappings {

    private static final Map<SourceId, List<MappingRow>> BY_SOURCE = Map.ofEntries(
            Map.entry(SourceId.of("essentialsx"), EssentialsXMappings.rows()),
            Map.entry(SourceId.of("vault"), LiveSourceMappings.vaultRows()),
            Map.entry(SourceId.of("playerpoints"), LiveSourceMappings.playerPointsRows()),
            Map.entry(SourceId.of("litebans"), LiteBansMappings.rows()),
            Map.entry(SourceId.of("decentholograms"), DecentHologramsMappings.rows()),
            Map.entry(SourceId.of("fancyholograms"), FancyHologramsMappings.rows()),
            Map.entry(SourceId.of("axplayerwarps"), AxPlayerWarpsMappings.rows()),
            Map.entry(SourceId.of("athelionplayerwarps"), AthelionPlayerWarpsMappings.rows()),
            Map.entry(SourceId.of("olzieplayerwarps"), OlziePlayerWarpsMappings.rows()),
            Map.entry(SourceId.of("multiverse"), MultiverseMappings.rows()));

    private SupportedMappings() {}

    public static java.util.Set<SourceId> builtSources() {
        return BY_SOURCE.keySet();
    }

    public static List<MappingRow> rows(SourceId source) {
        Objects.requireNonNull(source, "source");
        return BY_SOURCE.getOrDefault(source, List.of());
    }
}
