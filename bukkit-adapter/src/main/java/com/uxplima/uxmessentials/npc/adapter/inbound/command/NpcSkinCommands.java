package com.uxplima.uxmessentials.npc.adapter.inbound.command;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.uxplima.uxmessentials.npc.adapter.NpcServices;
import com.uxplima.uxmessentials.npc.adapter.outbound.BukkitNpcSkins;
import com.uxplima.uxmessentials.npc.domain.NpcMessageKey;
import com.uxplima.uxmessentials.npc.domain.NpcSkin;
import com.uxplima.uxmessentials.shared.adapter.outbound.lookup.OnlineByName;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.domain.NameMatch;
import com.uxplima.uxmlib.command.Sender;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
final class NpcSkinCommands extends NpcCommandSupport {

    private static final String PLAYER_PREFIX = "player:";
    private static final String NAME_PREFIX = "name:";
    private static final String URL_PREFIX = "url:";
    private static final String TEXTURE_PREFIX = "texture:";
    private static final String NONE_KEYWORD = "@none";
    private static final List<String> SKIN_PREFIXES =
            List.of(NAME_PREFIX, URL_PREFIX, PLAYER_PREFIX, TEXTURE_PREFIX, NONE_KEYWORD);

    private final NpcSkinByName skinByName;
    private final PlayerLookup players;

    NpcSkinCommands(
            NpcServices services,
            java.util.function.Supplier<? extends java.util.Collection<String>> npcNames,
            NpcSkinByName skinByName,
            Messages messages,
            PlayerLookup players) {
        super(services, npcNames, messages);
        this.skinByName = Objects.requireNonNull(skinByName, "skinByName");
        this.players = Objects.requireNonNull(players, "players");
    }

    LiteralArgumentBuilder<CommandSourceStack> node() {
        return Commands.literal("skin")
                .executes(ctx -> usage(ctx, "npc skin", "<name> <spec>", "Set NPC skin"))
                .then(nameArgument()
                        .executes(ctx -> usage(ctx, "npc skin", "<name> <spec>", "Set NPC skin"))
                        .then(Commands.argument("value", StringArgumentType.greedyString())
                                .suggests(this::suggestSkinPrefixes)
                                .executes(this::skin)));
    }

    private int skin(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        com.uxplima.uxmessentials.shared.domain.PlayerRef actor = actor(ctx);
        String spec = value(ctx);
        if (spec.strip().equalsIgnoreCase(NONE_KEYWORD) || spec.strip().equalsIgnoreCase("none")) {
            services.skin().clearSkin(actor, nameArg(ctx));
            return Command.SINGLE_SUCCESS;
        }
        if (spec.regionMatches(true, 0, NAME_PREFIX, 0, NAME_PREFIX.length())) {
            skinByName.apply(
                    actor, nameArg(ctx), spec.substring(NAME_PREFIX.length()).strip());
            return Command.SINGLE_SUCCESS;
        }
        if (spec.regionMatches(true, 0, URL_PREFIX, 0, URL_PREFIX.length())) {
            skinByName.applyFromUrl(
                    actor, nameArg(ctx), spec.substring(URL_PREFIX.length()).strip());
            return Command.SINGLE_SUCCESS;
        }
        NpcSkin skin = resolveSkin(sender, spec);
        if (skin == null) {
            return 0;
        }
        services.skin().setSkin(actor, nameArg(ctx), skin);
        return Command.SINGLE_SUCCESS;
    }

    private CompletableFuture<Suggestions> suggestSkinPrefixes(
            CommandContext<CommandSourceStack> ctx, SuggestionsBuilder builder) {
        return suggest(builder, SKIN_PREFIXES);
    }

    private @Nullable NpcSkin resolveSkin(CommandSender sender, String spec) {
        if (spec.regionMatches(true, 0, PLAYER_PREFIX, 0, PLAYER_PREFIX.length())) {
            return skinFromPlayer(sender, spec.substring(PLAYER_PREFIX.length()).strip());
        }
        String raw = spec.regionMatches(true, 0, TEXTURE_PREFIX, 0, TEXTURE_PREFIX.length())
                ? spec.substring(TEXTURE_PREFIX.length())
                : spec;
        return skinFromTexture(sender, raw.strip());
    }

    private @Nullable NpcSkin skinFromPlayer(CommandSender sender, String targetName) {
        NameMatch match = players.matchOnlineByName(targetName);
        Player target = OnlineByName.player(match);
        if (target == null) {
            feedback.send(sender, match.miss(NpcMessageKey.NPC_SKIN_PLAYER_OFFLINE, Map.of("player", targetName)));
            return null;
        }
        Optional<NpcSkin> skin = BukkitNpcSkins.of(target);
        if (skin.isEmpty()) {
            feedback.send(sender, NpcMessageKey.NPC_SKIN_UNAVAILABLE, Map.of("player", targetName));
        }
        return skin.orElse(null);
    }

    private @Nullable NpcSkin skinFromTexture(CommandSender sender, String raw) {
        int separator = raw.indexOf(':');
        String texture = separator < 0 ? raw : raw.substring(0, separator);
        String signature = separator < 0 ? null : raw.substring(separator + 1);
        if (texture.isBlank()) {
            feedback.send(sender, NpcMessageKey.NPC_SKIN_INVALID_TEXTURE, Map.of("player", raw));
            return null;
        }
        String resolvedSignature = (signature == null || signature.isBlank()) ? null : signature;
        if (resolvedSignature == null) {
            feedback.send(sender, NpcMessageKey.NPC_SKIN_UNSIGNED, Map.of());
        }
        return new NpcSkin(texture, resolvedSignature);
    }
}
