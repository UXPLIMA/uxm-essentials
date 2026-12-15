package com.uxplima.uxmessentials.itemworld.adapter.inbound.command;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

import org.bukkit.Bukkit;
import org.bukkit.Keyed;
import org.bukkit.Material;
import org.bukkit.Registry;
import org.bukkit.TreeType;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;

import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.uxplima.uxmessentials.itemworld.adapter.ItemworldServices;
import com.uxplima.uxmessentials.itemworld.adapter.outbound.OfflineContainers;
import com.uxplima.uxmessentials.itemworld.domain.ItemworldMessageKey;
import com.uxplima.uxmessentials.itemworld.domain.SubFeatureGroup;
import com.uxplima.uxmessentials.playerstate.adapter.outbound.playerdata.ContainerLayout;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandSuggestions;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandUsage;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.permission.CatalogPermissionCheck;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import com.uxplima.uxmessentials.shared.domain.message.SharedMessageKey;
import com.uxplima.uxmlib.command.Args;
import com.uxplima.uxmlib.command.Sender;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
abstract class ItemworldCommandSupport {

    final ItemworldServices services;
    private final String literal;
    private final SubFeatureGroup group;
    private final String description;

    ItemworldCommandSupport(ItemworldServices services, String literal, SubFeatureGroup group, String description) {
        this.services = Objects.requireNonNull(services, "services");
        this.literal = Objects.requireNonNull(literal, "literal");
        this.group = Objects.requireNonNull(group, "group");
        this.description = Objects.requireNonNull(description, "description");
    }

    final String literal() {
        return literal;
    }

    final String describe() {
        return description;
    }

    final boolean enabled(CommandContext<CommandSourceStack> ctx) {
        if (services.config().commandEnabled(group, literal)) {
            return true;
        }
        reply(ctx, ItemworldMessageKey.COMMAND_DISABLED, Map.of("command", literal));
        return false;
    }

    final @Nullable Player player(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        if (sender instanceof Player player) {
            return player;
        }
        reply(ctx, SharedMessageKey.COMMAND_PLAYERS_ONLY, Map.of());
        return null;
    }

    final Optional<ItemStack> heldItem(CommandContext<CommandSourceStack> ctx, Player player) {
        ItemStack hand = player.getInventory().getItemInMainHand();
        if (hand.getType().isAir()) {
            reply(ctx, ItemworldMessageKey.NO_ITEM_IN_HAND, Map.of());
            return Optional.empty();
        }
        return Optional.of(hand);
    }

    final void copyContainer(
            CommandContext<CommandSourceStack> ctx,
            Player self,
            String name,
            ContainerLayout layout,
            Function<Player, Inventory> container,
            MessageKey done) {
        services.targets().resolveHere(ctx.getSource(), name, ItemworldMessageKey.UNKNOWN_TARGET, subject -> {
            Map<String, String> args = Map.of("player", subject.name());
            Player target = Bukkit.getPlayer(subject.uuid());
            if (target != null) {
                services.kernel().scheduler().onEntity(ref(target), () -> {
                    @Nullable ItemStack[] contents = Arrays.stream(container.apply(target).getContents())
                            .map(stack -> stack == null ? null : stack.clone())
                            .toArray(ItemStack[]::new);
                    paste(ctx, self, contents, container, done, args);
                });
                return;
            }
            services.kernel().scheduler().async(() -> {
                OfflineContainers.Read read = services.offline().read(subject.uuid(), layout);
                Optional<MessageKey> problem = read.outcome().problem();
                if (problem.isPresent()) {
                    reply(ctx, problem.get(), args);
                    return;
                }
                paste(ctx, self, read.items(), container, done, args);
            });
        });
    }

    private void paste(
            CommandContext<CommandSourceStack> ctx,
            Player self,
            @Nullable ItemStack[] contents,
            Function<Player, Inventory> container,
            MessageKey done,
            Map<String, String> args) {
        services.kernel().scheduler().onEntity(ref(self), () -> {
            container.apply(self).setContents(contents);
            reply(ctx, done, args);
        });
    }

    static PlayerRef ref(Player player) {
        return BukkitRefs.toRef(player);
    }

    final PlayerRef actor(CommandContext<CommandSourceStack> ctx) {
        return viewer(ctx);
    }

    final boolean allowsType(
            CommandContext<CommandSourceStack> ctx, Player player, UnaryOperator<String> family, String type) {
        return allowsType(ctx, (CommandSender) player, family, type);
    }

    final boolean allowsType(
            CommandContext<CommandSourceStack> ctx, CommandSender sender, UnaryOperator<String> family, String type) {
        String node = family.apply(type.toLowerCase(Locale.ROOT));
        boolean allowed = sender instanceof Player player
                ? services.kernel().permissions().has(ref(player), node)
                : CatalogPermissionCheck.has(sender, node);
        if (allowed) {
            return true;
        }
        reply(ctx, SharedMessageKey.COMMAND_NO_PERMISSION);
        return false;
    }

    final void reply(CommandContext<CommandSourceStack> ctx, MessageKey key) {
        reply(ctx, key, Map.of());
    }

    final void reply(CommandContext<CommandSourceStack> ctx, MessageKey key, Map<String, String> placeholders) {
        PlayerRef viewer = viewer(ctx);
        services.kernel()
                .messageSink()
                .deliver(viewer, services.kernel().messages().resolve(viewer, key, placeholders));
    }

    final void notify(PlayerRef viewer, MessageKey key, Map<String, String> placeholders) {
        services.kernel()
                .messageSink()
                .deliver(viewer, services.kernel().messages().resolve(viewer, key, placeholders));
    }

    final int usage(CommandContext<CommandSourceStack> ctx, String command, String usage, String description) {
        CommandUsage.send(services.kernel().messages(), Sender.audience(ctx.getSource()), command, usage, description);
        return 0;
    }

    private PlayerRef viewer(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        return sender instanceof Player player ? BukkitRefs.toRef(player) : PlayerRef.system(sender.getName());
    }

    static RequiredArgumentBuilder<CommandSourceStack, String> itemArgument() {
        return Commands.argument("item", Args.token())
                .suggests(keyedSuggestions(() -> Registry.MATERIAL, Material::isItem));
    }

    static RequiredArgumentBuilder<CommandSourceStack, String> mobTypeArgument() {
        return Commands.argument("type", Args.token())
                .suggests(keyedSuggestions(
                        () -> Registry.ENTITY_TYPE,
                        type -> type != EntityType.UNKNOWN && type != EntityType.PLAYER && type.isSpawnable()));
    }

    static RequiredArgumentBuilder<CommandSourceStack, String> itemFlagArgument() {
        return Commands.argument("flag", Args.token()).suggests(enumNames(ItemFlag.values()));
    }

    static RequiredArgumentBuilder<CommandSourceStack, String> treeTypeArgument() {
        return Commands.argument("type", Args.token()).suggests(enumNames(TreeType.values()));
    }

    static RequiredArgumentBuilder<CommandSourceStack, String> attributeArgument() {
        return Commands.argument("attribute", Args.token())
                .suggests(keyedSuggestions(
                        () -> RegistryAccess.registryAccess().getRegistry(RegistryKey.ATTRIBUTE), attribute -> true));
    }

    static RequiredArgumentBuilder<CommandSourceStack, String> slotGroupArgument() {
        return Commands.argument("slot", Args.token())
                .suggests(CommandSuggestions.fromStrings(() -> SLOT_GROUP_TOKENS));
    }

    private static final List<String> SLOT_GROUP_TOKENS =
            List.of("any", "mainhand", "offhand", "hand", "feet", "legs", "chest", "head", "armor", "body");

    private static SuggestionProvider<CommandSourceStack> enumNames(Enum<?>[] values) {
        return (ctx, builder) -> {
            String prefix = builder.getRemaining().toLowerCase(Locale.ROOT);
            for (Enum<?> value : values) {
                String name = value.name().toLowerCase(Locale.ROOT);
                if (prefix.isEmpty() || name.startsWith(prefix)) {
                    builder.suggest(name);
                }
            }
            return builder.buildFuture();
        };
    }

    static RequiredArgumentBuilder<CommandSourceStack, String> effectArgument() {
        return Commands.argument("effect", Args.token())
                .suggests(keyedSuggestions(() -> Registry.EFFECT, effect -> true));
    }

    static RequiredArgumentBuilder<CommandSourceStack, String> enchantArgument() {
        return Commands.argument("enchant", Args.token())
                .suggests(keyedSuggestions(
                        () -> RegistryAccess.registryAccess().getRegistry(RegistryKey.ENCHANTMENT), enchant -> true));
    }

    private static <T extends Keyed> SuggestionProvider<CommandSourceStack> keyedSuggestions(
            Supplier<? extends Iterable<T>> registry, Predicate<? super T> accept) {
        return (ctx, builder) -> {
            String prefix = builder.getRemaining().toLowerCase(Locale.ROOT);
            for (T entry : registry.get()) {
                if (!accept.test(entry)) {
                    continue;
                }
                String suggestion = suggestionFor(entry);
                if (prefix.isEmpty() || suggestion.startsWith(prefix)) {
                    builder.suggest(suggestion);
                }
            }
            return builder.buildFuture();
        };
    }

    private static String suggestionFor(Keyed entry) {
        var key = entry.getKey();
        return "minecraft".equals(key.getNamespace()) ? key.getKey() : key.toString();
    }
}
