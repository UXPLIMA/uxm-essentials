package com.uxplima.uxmessentials.communication.adapter.inbound.command;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.entity.Player;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.uxmessentials.communication.adapter.outbound.BukkitInfoSender;
import com.uxplima.uxmessentials.communication.application.InfoPageView;
import com.uxplima.uxmessentials.communication.application.InfoRegistry;
import com.uxplima.uxmessentials.communication.application.ShowInfoPage;
import com.uxplima.uxmessentials.communication.domain.CommunicationMessageKey;
import com.uxplima.uxmessentials.communication.domain.InfoPage;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CatalogGate;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.permission.SocialPermissions;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class InfoPageCommand extends CommunicationCommandSupport implements CommandRegistration {

    private final String command;
    private final InfoRegistry registry;
    private final BukkitInfoSender infoSender;
    private final Notifier notifier;

    public InfoPageCommand(
            String command, InfoRegistry registry, BukkitInfoSender infoSender, Notifier notifier, Messages messages) {
        super(messages);
        this.command = Objects.requireNonNull(command, "command");
        this.registry = Objects.requireNonNull(registry, "registry");
        this.infoSender = Objects.requireNonNull(infoSender, "infoSender");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        String permission = SocialPermissions.infoPage(command);
        return Commands.literal(command)
                .requires(CatalogGate.permission(permission))
                .executes(ctx -> show(ctx, 1))
                .then(Commands.argument("page", IntegerArgumentType.integer(1))
                        .executes(ctx -> show(ctx, ctx.getArgument("page", Integer.class))))
                .build();
    }

    @Override
    public boolean declared() {
        return false;
    }

    @Override
    public String description() {
        return "Show the " + command + " info page.";
    }

    private int show(CommandContext<CommandSourceStack> ctx, int requestedPage) {
        Player sender = player(ctx);
        if (sender == null) {
            return 0;
        }
        Optional<InfoPage> page = registry.find(command);
        if (page.isEmpty()) {
            notifier.send(ref(sender), CommunicationMessageKey.INFO_PAGE_MISSING, Map.of("page", command));
            return Command.SINGLE_SUCCESS;
        }
        render(ref(sender), ShowInfoPage.view(page.get(), requestedPage));
        return Command.SINGLE_SUCCESS;
    }

    private void render(PlayerRef viewer, InfoPageView view) {
        if (view.isPaginated()) {
            notifier.send(viewer, CommunicationMessageKey.INFO_PAGE_HEADER, headerPlaceholders(view));
        }
        infoSender.send(viewer, view.lines());
        if (view.isPaginated() && view.page() < view.pageCount()) {
            notifier.send(viewer, CommunicationMessageKey.INFO_PAGE_FOOTER, footerPlaceholders(view));
        }
    }

    private Map<String, String> headerPlaceholders(InfoPageView view) {
        return Map.of(
                "command", view.command(),
                "page", Integer.toString(view.page()),
                "pages", Integer.toString(view.pageCount()));
    }

    private Map<String, String> footerPlaceholders(InfoPageView view) {
        return Map.of("command", view.command(), "next", Integer.toString(view.page() + 1));
    }
}
