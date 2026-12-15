package com.uxplima.uxmessentials.velocity.commandcontrol;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.RootCommandNode;
import com.uxplima.uxmessentials.commandcontrol.domain.HidePolicy;
import com.uxplima.uxmessentials.commandcontrol.domain.PlayerFacts;
import com.uxplima.uxmessentials.commandcontrol.domain.RuleSet;

public final class ProxyCommandTreeFilter {

    private final RuleSet rules;
    private final HidePolicy hidePolicy;
    private final boolean tabCompletionEnabled;
    private final boolean blockNamespaceBypass;

    public ProxyCommandTreeFilter(
            RuleSet rules, HidePolicy hidePolicy, boolean tabCompletionEnabled, boolean blockNamespaceBypass) {
        this.rules = Objects.requireNonNull(rules, "rules");
        this.hidePolicy = Objects.requireNonNull(hidePolicy, "hidePolicy");
        this.tabCompletionEnabled = tabCompletionEnabled;
        this.blockNamespaceBypass = blockNamespaceBypass;
    }

    public void filter(RootCommandNode<?> root, PlayerFacts facts) {
        Objects.requireNonNull(root, "root");
        Objects.requireNonNull(facts, "facts");
        List<String> toRemove = new ArrayList<>();
        for (CommandNode<?> child : root.getChildren()) {
            String name = child.getName();
            if (name != null && shouldRemove(name, facts)) {
                toRemove.add(name);
            }
        }
        for (String name : toRemove) {
            root.removeChildByName(name);
        }
    }

    public boolean shouldRemove(String commandRoot, PlayerFacts facts) {
        Objects.requireNonNull(commandRoot, "commandRoot");
        Objects.requireNonNull(facts, "facts");
        if (hidePolicy.shouldHide(commandRoot, facts)) {
            return true;
        }
        if (!tabActive()) {
            return false;
        }
        return !rules.visible(commandRoot, facts, blockNamespaceBypass);
    }

    private boolean tabActive() {
        return tabCompletionEnabled && !rules.isInert();
    }
}
