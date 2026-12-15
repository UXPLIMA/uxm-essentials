package com.uxplima.uxmessentials.economy.adapter.inbound.command;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.uxmessentials.economy.adapter.EconomyServices;
import com.uxplima.uxmessentials.economy.domain.Currency;
import com.uxplima.uxmessentials.economy.domain.CurrencyId;
import com.uxplima.uxmessentials.economy.domain.EconomyMessageKey;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandFeedback;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.application.permission.EconomyPermissions;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmlib.command.Gate;
import com.uxplima.uxmlib.command.Sender;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class BaltopCommand extends EconomyCommandSupport implements CommandRegistration {

    private static final String PERMISSION = EconomyPermissions.ECONOMY_BALTOP;

    public BaltopCommand(EconomyServices services, Messages messages) {
        super(services, messages);
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        return Commands.literal("baltop")
                .requires(Gate.permission(PERMISSION))
                .executes(this::runDefault)
                .then(Commands.literal("refresh")
                        .requires(Gate.permission(EconomyPermissions.ECONOMY_ADMIN))
                        .executes(this::runRefresh))
                .then(Commands.argument("page", IntegerArgumentType.integer(1)).executes(this::runDefaultPage))
                .then(currencyArgument()
                        .executes(this::runCurrency)
                        .then(Commands.argument("page", IntegerArgumentType.integer(1))
                                .executes(this::runCurrencyPage)))
                .build();
    }

    @Override
    public List<String> aliases() {
        return List.of("balancetop");
    }

    @Override
    public String description() {
        return "View the top balances.";
    }

    private int runRefresh(CommandContext<CommandSourceStack> ctx) {
        offTick(() -> {
            services.baltopSnapshots().refreshAll();
            feedback.send(Sender.audience(ctx.getSource()), EconomyMessageKey.BALTOP_REFRESHED, Map.of());
        });
        return Command.SINGLE_SUCCESS;
    }

    private int runDefault(CommandContext<CommandSourceStack> ctx) {
        return show(ctx, defaultCurrency(), 1);
    }

    private int runDefaultPage(CommandContext<CommandSourceStack> ctx) {
        return show(ctx, defaultCurrency(), ctx.getArgument("page", Integer.class));
    }

    private int runCurrency(CommandContext<CommandSourceStack> ctx) {
        return showResolved(ctx, 1);
    }

    private int runCurrencyPage(CommandContext<CommandSourceStack> ctx) {
        return showResolved(ctx, ctx.getArgument("page", Integer.class));
    }

    @SuppressWarnings("unused")
    private int showResolved(CommandContext<CommandSourceStack> ctx, int page) {
        CommandSender sender = Sender.audience(ctx.getSource());
        Optional<Currency> currency =
                services.currencies().find(CurrencyId.of(ctx.getArgument("currency", String.class)));
        if (currency.isEmpty()) {
            rejectUnknownCurrency(CommandFeedback.refOf(sender));
            return Command.SINGLE_SUCCESS;
        }
        return show(ctx, currency.get(), page);
    }

    private int show(CommandContext<CommandSourceStack> ctx, Currency currency, int page) {
        if (!(Sender.audience(ctx.getSource()) instanceof Player sender)) {
            PlayerRef console = CommandFeedback.refOf(Sender.audience(ctx.getSource()));
            offTick(() -> services.balTop().show(console, currency, page));
            return Command.SINGLE_SUCCESS;
        }
        services.baltopView().open(sender, currency);
        return Command.SINGLE_SUCCESS;
    }
}
