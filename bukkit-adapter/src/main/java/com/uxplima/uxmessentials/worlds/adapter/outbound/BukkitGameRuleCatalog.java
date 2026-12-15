package com.uxplima.uxmessentials.worlds.adapter.outbound;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import org.bukkit.GameRule;

import com.uxplima.uxmessentials.worlds.application.port.GameRuleCatalog;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class BukkitGameRuleCatalog implements GameRuleCatalog {

    @Override
    @SuppressWarnings({"deprecation", "removal"})
    public Optional<GameRuleType> typeOf(String name) {
        return Arrays.stream(GameRule.values())
                .filter(rule -> rule.getName().equals(name))
                .findFirst()
                .map(rule -> rule.getType() == Integer.class ? GameRuleType.INTEGER : GameRuleType.BOOLEAN);
    }

    @Override
    @SuppressWarnings({"deprecation", "removal"})
    public List<String> names() {
        return Arrays.stream(GameRule.values()).map(GameRule::getName).sorted().toList();
    }
}
