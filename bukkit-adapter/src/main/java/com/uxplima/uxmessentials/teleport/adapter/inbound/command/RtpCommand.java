package com.uxplima.uxmessentials.teleport.adapter.inbound.command;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import org.bukkit.entity.Player;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.lookup.OnlineByName;
import com.uxplima.uxmessentials.shared.application.permission.TeleportPermissions;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.WorldRef;
import com.uxplima.uxmessentials.teleport.adapter.TeleportServices;
import com.uxplima.uxmessentials.teleport.adapter.inbound.gui.RtpMenu;
import com.uxplima.uxmessentials.teleport.domain.TeleportMessageKey;
import com.uxplima.uxmlib.command.Args;
import com.uxplima.uxmlib.command.Gate;
import com.uxplima.uxmlib.command.Sender;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class RtpCommand extends TeleportCommandSupport implements CommandRegistration {

    private static final String PERMISSION = TeleportPermissions.RTP_USE;
    static final String BIOME_PERMISSION = TeleportPermissions.RTP_BIOME;
    static final String OTHERS_PERMISSION = TeleportPermissions.RTP_OTHERS;
    static final String GUI_PERMISSION = TeleportPermissions.RTP_GUI;

    private final RtpMenu menu;

    private final boolean openGuiOnBare;

    public RtpCommand(TeleportServices services, Messages messages, RtpMenu menu, boolean openGuiOnBare) {
        super(services, messages);
        this.menu = Objects.requireNonNull(menu, "menu");
        this.openGuiOnBare = openGuiOnBare;
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        return Commands.literal("rtp")
                .requires(Gate.permission(PERMISSION))
                .executes(this::runBare)
                .then(Commands.literal("gui")
                        .requires(Gate.permission(GUI_PERMISSION))
                        .executes(this::openGui))
                .then(Commands.literal("biome")
                        .requires(Gate.permission(BIOME_PERMISSION))
                        .then(Commands.argument("biome", Args.token())
                                .suggests(this::suggestBiomes)
                                .executes(this::runBiome)))
                .then(Commands.argument("target", Args.token())
                        .suggests(this::suggestTargets)
                        .executes(this::runTarget))
                .build();
    }

    @Override
    public String description() {
        return "Randomly teleport within the world.";
    }

    @Override
    public List<String> aliases() {
        return List.of("wild");
    }

    private int runBare(CommandContext<CommandSourceStack> ctx) {
        Player sender = player(ctx);
        if (sender == null) {
            return 0;
        }
        bare(sender);
        return Command.SINGLE_SUCCESS;
    }

    void bare(Player sender) {
        if (openGuiOnBare) {
            menu.open(sender);
        } else {
            rtpHere(sender);
        }
    }

    private void rtpHere(Player sender) {
        PlayerRef who = ref(sender);
        WorldRef world = BukkitRefs.toRef(sender.getWorld());
        services.notifier().send(who, TeleportMessageKey.RTP_SEARCHING);
        services.resolveRtp().background(who, world);
    }

    private int openGui(CommandContext<CommandSourceStack> ctx) {
        Player sender = player(ctx);
        if (sender == null) {
            return 0;
        }
        menu.open(sender);
        return Command.SINGLE_SUCCESS;
    }

    private int runTarget(CommandContext<CommandSourceStack> ctx) {
        Player sender = player(ctx);
        if (sender == null) {
            return 0;
        }
        route(sender, ctx.getArgument("target", String.class));
        return Command.SINGLE_SUCCESS;
    }

    void route(Player sender, String raw) {
        PlayerRef who = ref(sender);
        Player targetPlayer = OnlineByName.player(services.players(), raw);
        if (targetPlayer != null && sender.hasPermission(OTHERS_PERMISSION)) {
            PlayerRef target = ref(targetPlayer);
            services.notifier().send(target, TeleportMessageKey.RTP_SEARCHING);
            services.resolveRtp().background(target, BukkitRefs.toRef(targetPlayer.getWorld()));
            return;
        }
        Optional<WorldRef> world = services.worlds().findByName(raw);
        if (world.isPresent()) {
            services.notifier().send(who, TeleportMessageKey.RTP_SEARCHING);
            services.resolveRtp().background(who, world.get());
            return;
        }
        services.notifier().send(who, TeleportMessageKey.RTP_UNKNOWN_TARGET, Map.of("target", raw));
    }

    private int runBiome(CommandContext<CommandSourceStack> ctx) {
        Player sender = player(ctx);
        if (sender == null) {
            return 0;
        }
        PlayerRef who = ref(sender);
        WorldRef world = BukkitRefs.toRef(sender.getWorld());
        String biome = ctx.getArgument("biome", String.class);
        services.resolveBiomeRtp().targeted(who, world, biome);
        return Command.SINGLE_SUCCESS;
    }

    private CompletableFuture<Suggestions> suggestBiomes(
            CommandContext<CommandSourceStack> ctx, SuggestionsBuilder builder) {
        String prefix = builder.getRemaining().toLowerCase(Locale.ROOT);
        for (String key : services.biomeCatalog().keys()) {
            if (key.startsWith(prefix)) {
                builder.suggest(key);
            }
        }
        return builder.buildFuture();
    }

    private CompletableFuture<Suggestions> suggestTargets(
            CommandContext<CommandSourceStack> ctx, SuggestionsBuilder builder) {
        String prefix = builder.getRemaining().toLowerCase(Locale.ROOT);
        for (Player online : Sender.audience(ctx.getSource()).getServer().getOnlinePlayers()) {
            if (online.getName().toLowerCase(Locale.ROOT).startsWith(prefix)) {
                builder.suggest(online.getName());
            }
        }
        for (org.bukkit.World world :
                Sender.audience(ctx.getSource()).getServer().getWorlds()) {
            if (world.getName().toLowerCase(Locale.ROOT).startsWith(prefix)) {
                builder.suggest(world.getName());
            }
        }
        return builder.buildFuture();
    }
}
