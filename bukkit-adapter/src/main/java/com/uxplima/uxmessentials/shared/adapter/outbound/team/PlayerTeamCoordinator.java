package com.uxplima.uxmessentials.shared.adapter.outbound.team;

import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

import net.kyori.adventure.text.format.NamedTextColor;

import com.uxplima.uxmessentials.playerstate.domain.GlowColor;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class PlayerTeamCoordinator {

    public static final String TEAM_NAME = "uxm-namehide";

    private static final String PREFIX = "uxm-";

    private static final String HIDDEN_COLOUR_PREFIX = TEAM_NAME + "-";

    private static final String COLOUR_PREFIX = "uxm-glow-";

    private static final Map<GlowColor, NamedTextColor> COLOURS = Map.ofEntries(
            Map.entry(GlowColor.BLACK, NamedTextColor.BLACK),
            Map.entry(GlowColor.DARK_BLUE, NamedTextColor.DARK_BLUE),
            Map.entry(GlowColor.DARK_GREEN, NamedTextColor.DARK_GREEN),
            Map.entry(GlowColor.DARK_AQUA, NamedTextColor.DARK_AQUA),
            Map.entry(GlowColor.DARK_RED, NamedTextColor.DARK_RED),
            Map.entry(GlowColor.DARK_PURPLE, NamedTextColor.DARK_PURPLE),
            Map.entry(GlowColor.GOLD, NamedTextColor.GOLD),
            Map.entry(GlowColor.GRAY, NamedTextColor.GRAY),
            Map.entry(GlowColor.DARK_GRAY, NamedTextColor.DARK_GRAY),
            Map.entry(GlowColor.BLUE, NamedTextColor.BLUE),
            Map.entry(GlowColor.GREEN, NamedTextColor.GREEN),
            Map.entry(GlowColor.AQUA, NamedTextColor.AQUA),
            Map.entry(GlowColor.RED, NamedTextColor.RED),
            Map.entry(GlowColor.LIGHT_PURPLE, NamedTextColor.LIGHT_PURPLE),
            Map.entry(GlowColor.YELLOW, NamedTextColor.YELLOW),
            Map.entry(GlowColor.WHITE, NamedTextColor.WHITE));

    private final Set<UUID> hidden = ConcurrentHashMap.newKeySet();

    private final Map<UUID, GlowColor> colours = new ConcurrentHashMap<>();

    public void hide(Player player) {
        Objects.requireNonNull(player, "player");
        hidden.add(player.getUniqueId());
        reapply(player, player.getScoreboard());
    }

    public void show(Player player) {
        Objects.requireNonNull(player, "player");
        hidden.remove(player.getUniqueId());
        reapply(player, player.getScoreboard());
    }

    public void colour(Player player, GlowColor colour) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(colour, "colour");
        if (colour == GlowColor.DEFAULT) {
            colours.remove(player.getUniqueId());
        } else {
            colours.put(player.getUniqueId(), colour);
        }
        reapply(player, player.getScoreboard());
    }

    public GlowColor colourOf(UUID uuid) {
        Objects.requireNonNull(uuid, "uuid");
        return colours.getOrDefault(uuid, GlowColor.DEFAULT);
    }

    public void reapply(Player player, Scoreboard board) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(board, "board");
        String entry = player.getName();
        @Nullable String wanted = teamNameFor(player.getUniqueId());
        for (Team team : board.getTeams()) {
            if (team.getName().startsWith(PREFIX) && !team.getName().equals(wanted) && team.hasEntry(entry)) {
                team.removeEntry(entry);
            }
        }
        if (wanted == null) {
            return;
        }
        Team team = teamOn(board, wanted, hidden.contains(player.getUniqueId()), colourOf(player.getUniqueId()));
        if (!team.hasEntry(entry)) {
            team.addEntry(entry);
        }
    }

    public void clear(UUID uuid) {
        Objects.requireNonNull(uuid, "uuid");
        hidden.remove(uuid);
        colours.remove(uuid);
    }

    public void clear(Player player) {
        Objects.requireNonNull(player, "player");
        clear(player.getUniqueId());
        String entry = player.getName();
        for (Team team : player.getScoreboard().getTeams()) {
            if (team.getName().startsWith(PREFIX) && team.hasEntry(entry)) {
                team.removeEntry(entry);
            }
        }
    }

    public boolean isHidden(UUID uuid) {
        return hidden.contains(uuid);
    }

    private @Nullable String teamNameFor(UUID uuid) {
        boolean isHidden = hidden.contains(uuid);
        GlowColor colour = colourOf(uuid);
        if (colour == GlowColor.DEFAULT) {
            return isHidden ? TEAM_NAME : null;
        }
        return (isHidden ? HIDDEN_COLOUR_PREFIX : COLOUR_PREFIX) + colour.id();
    }

    private static Team teamOn(Scoreboard board, String name, boolean hidesNames, GlowColor colour) {
        Team existing = board.getTeam(name);
        Team team = existing != null ? existing : board.registerNewTeam(name);
        team.setOption(
                Team.Option.NAME_TAG_VISIBILITY, hidesNames ? Team.OptionStatus.NEVER : Team.OptionStatus.ALWAYS);
        team.color(COLOURS.get(colour));
        return team;
    }
}
