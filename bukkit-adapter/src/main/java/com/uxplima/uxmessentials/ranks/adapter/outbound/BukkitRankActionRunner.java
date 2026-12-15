package com.uxplima.uxmessentials.ranks.adapter.outbound;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.Server;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.ranks.application.port.RankActionRunner;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.ClickActionValueCheck;
import com.uxplima.uxmessentials.shared.adapter.outbound.action.ClickActionRunner;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.action.ClickAction;
import com.uxplima.uxmessentials.shared.domain.action.ClickActionType;
import com.uxplima.uxmessentials.shared.domain.action.ClickTrigger;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class BukkitRankActionRunner implements RankActionRunner {

    private static final String UUID_TOKEN = "{uuid}";

    private final Server server;
    private final ClickActionRunner runner;
    private final Logger log;

    public BukkitRankActionRunner(Server server, ClickActionRunner runner, Logger log) {
        this.server = Objects.requireNonNull(server, "server");
        this.runner = Objects.requireNonNull(runner, "runner");
        this.log = Objects.requireNonNull(log, "log");
    }

    @Override
    public boolean run(PlayerRef who, List<String> actionLines) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(actionLines, "actionLines");
        Player player = server.getPlayer(who.uuid());
        if (player == null) {
            return false;
        }
        List<ClickAction> actions = parse(actionLines, who.uuid().toString());
        if (!actions.isEmpty()) {
            runner.run(player, actions, true);
        }
        return true;
    }

    private List<ClickAction> parse(List<String> actionLines, String uuid) {
        List<ClickAction> actions = new ArrayList<>(actionLines.size());
        for (String line : actionLines) {
            parseLine(line.replace(UUID_TOKEN, uuid)).ifPresent(actions::add);
        }
        return actions;
    }

    private Optional<ClickAction> parseLine(String line) {
        String[] parts = line.strip().split("\\s+", 2);
        if (parts.length < 2) {
            log.warn("event=rank_action_skipped reason=no_value line={}", line);
            return Optional.empty();
        }
        Optional<ClickActionType> type = ClickActionValueCheck.parseType(parts[0]);
        if (type.isEmpty()) {
            log.warn("event=rank_action_skipped reason=unknown_type line={}", line);
            return Optional.empty();
        }
        return Optional.of(new ClickAction(ClickTrigger.ANY, type.get(), parts[1]));
    }
}
