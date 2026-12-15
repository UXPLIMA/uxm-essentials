package com.uxplima.uxmessentials.presence.adapter.inbound.command;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import com.uxplima.uxmessentials.shared.adapter.outbound.lookup.VisibleNetwork;
import com.uxplima.uxmessentials.shared.domain.OnlinePlayer;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
final class VisibleNameMatch {

    private static final PlainTextComponentSerializer PLAIN = PlainTextComponentSerializer.plainText();

    sealed interface Found {}

    record Here(Player player) implements Found {}

    record Elsewhere(OnlinePlayer online) implements Found {}

    private VisibleNameMatch() {}

    static @Nullable Found find(CommandSender sender, String query, VisibleNetwork network) {
        Objects.requireNonNull(network, "network");
        Player viewer = sender instanceof Player player ? player : null;
        List<Player> visible = new ArrayList<>();
        for (Player target : Bukkit.getOnlinePlayers()) {
            if (viewer == null || viewer.canSee(target)) {
                visible.add(target);
            }
        }
        for (Player target : visible) {
            if (target.getName().equals(query)) {
                return new Here(target);
            }
        }
        Optional<OnlinePlayer> elsewhere = network.findElsewhere(query, sender);
        if (elsewhere.isPresent() && elsewhere.get().player().name().equals(query)) {
            return new Elsewhere(elsewhere.get());
        }
        String lower = query.toLowerCase(Locale.ROOT);
        for (Player target : visible) {
            if (target.getName().toLowerCase(Locale.ROOT).equals(lower)) {
                return new Here(target);
            }
        }
        if (elsewhere.isPresent()) {
            return new Elsewhere(elsewhere.get());
        }
        for (Player target : visible) {
            if (PLAIN.serialize(target.displayName()).toLowerCase(Locale.ROOT).equals(lower)) {
                return new Here(target);
            }
        }
        return null;
    }
}
