package com.uxplima.uxmessentials.economy.adapter.inbound.command;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

import org.bukkit.Material;
import org.bukkit.Registry;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.uxplima.uxmessentials.economy.adapter.EconomyServices;
import com.uxplima.uxmessentials.economy.application.TargetLookup;
import com.uxplima.uxmessentials.economy.domain.AmountParseError;
import com.uxplima.uxmessentials.economy.domain.AmountParser;
import com.uxplima.uxmessentials.economy.domain.Currency;
import com.uxplima.uxmessentials.economy.domain.CurrencyId;
import com.uxplima.uxmessentials.economy.domain.EconomyMessageKey;
import com.uxplima.uxmessentials.economy.domain.Money;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandFeedback;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandSuggestions;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.permission.CatalogPermissionCheck;
import com.uxplima.uxmessentials.shared.application.permission.EconomyPermissions;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.NameMatch;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import com.uxplima.uxmessentials.shared.domain.message.SharedMessageKey;
import com.uxplima.uxmlib.command.Args;
import com.uxplima.uxmlib.command.Sender;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
abstract class EconomyCommandSupport {

    static final MessageKey PLAYERS_ONLY = SharedMessageKey.COMMAND_PLAYERS_ONLY;

    final EconomyServices services;
    final CommandFeedback feedback;

    EconomyCommandSupport(EconomyServices services, Messages messages) {
        this.services = Objects.requireNonNull(services, "services");
        this.feedback = new CommandFeedback(Objects.requireNonNull(messages, "messages"));
    }

    final @Nullable Player player(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        if (sender instanceof Player player) {
            return player;
        }
        sendConsole(sender, PLAYERS_ONLY);
        return null;
    }

    final int usage(CommandContext<CommandSourceStack> ctx, String command, String usage, String description) {
        feedback.usage(Sender.audience(ctx.getSource()), command, usage, description);
        return 0;
    }

    final PlayerRef actor(CommandContext<CommandSourceStack> ctx) {
        return CommandFeedback.refOf(Sender.audience(ctx.getSource()));
    }

    final Optional<Currency> currency(CommandContext<CommandSourceStack> ctx) {
        if (!hasArgument(ctx)) {
            return Optional.of(services.currencies().defaultCurrency());
        }
        String raw = ctx.getArgument("currency", String.class);
        return services.currencies().find(CurrencyId.of(raw));
    }

    final Currency defaultCurrency() {
        return services.currencies().defaultCurrency();
    }

    final RequiredArgumentBuilder<CommandSourceStack, String> currencyArgument() {
        return Commands.argument("currency", Args.token()).suggests(CommandSuggestions.fromStrings(this::currencyIds));
    }

    private List<String> currencyIds() {
        return services.currencies().ids().stream()
                .map(CurrencyId::value)
                .sorted()
                .collect(Collectors.toList());
    }

    final RequiredArgumentBuilder<CommandSourceStack, String> itemArgument() {
        return Commands.argument("item", Args.token())
                .suggests(CommandSuggestions.fromStrings(EconomyCommandSupport::itemMaterialNames));
    }

    private static List<String> itemMaterialNames() {
        return Registry.MATERIAL.stream()
                .filter(Material::isItem)
                .map(material -> material.key().value())
                .sorted()
                .collect(Collectors.toList());
    }

    final Optional<Money> amount(String raw, Currency currency, PlayerRef viewer) {
        Result<Money, AmountParseError> parsed = AmountParser.parse(raw, currency);
        if (parsed.isErr()) {
            services.notifier().send(viewer, parsed.errorOrThrow().messageKey());
            return Optional.empty();
        }
        return Optional.of(parsed.orElseThrow());
    }

    static PlayerRef ref(Player player) {
        return BukkitRefs.toRef(player);
    }

    final void offTick(Runnable task) {
        services.scheduler().async(task);
    }

    final void sendConsole(CommandSender sender, MessageKey key) {
        feedback.send(sender, key, Map.of());
    }

    final void rejectUnknownCurrency(PlayerRef viewer) {
        String valid = services.currencies().ids().stream()
                .map(CurrencyId::value)
                .sorted()
                .reduce((a, b) -> a + ", " + b)
                .orElse("");
        services.notifier().send(viewer, EconomyMessageKey.CURRENCY_UNKNOWN, Map.of("currencies", valid));
    }

    final NameMatch lookUp(PlayerRef viewer, String name, MessageKey failed) {
        return new TargetLookup(services.players(), services.notifier()).find(viewer, name, failed);
    }

    final void rejectUnknownTarget(PlayerRef viewer, String name, NameMatch match) {
        services.notifier().send(viewer, match.miss(EconomyMessageKey.PAY_TARGET_UNKNOWN, Map.of("player", name)));
    }

    final boolean currencyPermitted(Player sender, Currency currency) {
        if (!currency.permissionRequired()
                || CatalogPermissionCheck.has(
                        sender, EconomyPermissions.currency(currency.id().value()))) {
            return true;
        }
        services.notifier().send(ref(sender), EconomyMessageKey.CURRENCY_NO_PERMISSION, Map.of());
        return false;
    }

    private boolean hasArgument(CommandContext<CommandSourceStack> ctx) {
        try {
            ctx.getArgument("currency", String.class);
            return true;
        } catch (IllegalArgumentException absent) {
            return false;
        }
    }
}
