package com.uxplima.uxmessentials.shared.adapter.inbound.gui;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;

import org.bukkit.Material;
import org.bukkit.Server;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.EngineLog;
import com.uxplima.uxmessentials.shared.adapter.outbound.lookup.VisibleNetwork;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.MessageSink;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.NameMatch;
import com.uxplima.uxmessentials.shared.domain.OnlinePlayer;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.GuiMessageKey;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import com.uxplima.uxmessentials.shared.domain.message.MessageLine;
import com.uxplima.uxmlib.gui.input.InputRequest;
import com.uxplima.uxmlib.gui.input.TextInput;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.menu.spec.MenuSpecs;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class PlayerPickerView {

    public static final String SPEC_ID = "player-picker";

    private static final String SPEC_RESOURCE = "modules/management/gui/player-picker.conf";
    private static final String INPUT_KEY = "picker.player-name";

    private final Menus menus;
    private final Scheduler scheduler;
    private final TextInput textInput;
    private final Server server;
    private final Messages messages;
    private final MessageSink sink;
    private final VisibleNetwork network;

    public PlayerPickerView(
            Menus menus,
            Scheduler scheduler,
            TextInput textInput,
            Server server,
            Messages messages,
            MessageSink sink,
            VisibleNetwork network) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.textInput = Objects.requireNonNull(textInput, "textInput");
        this.server = Objects.requireNonNull(server, "server");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.sink = Objects.requireNonNull(sink, "sink");
        this.network = Objects.requireNonNull(network, "network");
    }

    public void register(MenuBindings bindings, Path dataFolder, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(log, "log");
        bindings.list("picker:players", ctx -> ctx.subject(Session.class).roster());
        MenuText.text(
                bindings, "picker_title_key", ctx -> requestOf(ctx).title().key());
        MenuText.text(
                bindings, "picker_head_icon", ctx -> "skull:" + candidateOf(ctx).uuid());
        MenuText.markup(
                bindings,
                "picker_head_name",
                ctx -> text(
                        ctx,
                        GuiMessageKey.PLAYER_PICKER_HEAD_NAME,
                        Map.of("player", candidateOf(ctx).name())));
        MenuText.markup(
                bindings, "picker_head_lore", ctx -> text(ctx, GuiMessageKey.PLAYER_PICKER_HEAD_LORE, Map.of()));
        registerFooter(bindings, "one", 0);
        registerFooter(bindings, "two", 1);
        bindings.action("picker:pick", ctx -> requestOf(ctx).onPick().accept(ctx.entry(PlayerRef.class)));
        bindings.condition("picker:has-hub-back", (ctx, args) -> requestOf(ctx).hubBack() != null);
        bindings.action("picker:hub-back", ctx -> {
            Consumer<Player> back = requestOf(ctx).hubBack();
            if (back != null) {
                back.accept(ctx.player());
            }
        });
        bindings.action(
                "picker:offline", ctx -> promptOffline(ctx.player(), BukkitRefs.toRef(ctx.viewer()), requestOf(ctx)));
        menus.registerSpec(SPEC_ID, MenuSpecs.loadOrBundled(SPEC_RESOURCE, dataFolder, 6, EngineLog.of(log)));
    }

    private void registerFooter(MenuBindings bindings, String name, int index) {
        bindings.condition(
                "picker:has-footer-" + name, (ctx, args) -> footer(ctx, index).isPresent());
        MenuText.text(
                bindings,
                "picker_footer_" + name + "_icon",
                ctx -> footer(ctx, index).map(button -> button.icon().name()).orElse(Material.AIR.name()));
        MenuText.markup(
                bindings,
                "picker_footer_" + name + "_name",
                ctx -> footer(ctx, index)
                        .map(button -> text(ctx, button.label(), Map.of()))
                        .orElse(""));
        MenuText.markup(
                bindings,
                "picker_footer_" + name + "_lore",
                ctx -> footer(ctx, index)
                        .map(button -> text(ctx, button.lore(), Map.of()))
                        .orElse(""));
        bindings.action(
                "picker:footer-" + name,
                ctx -> footer(ctx, index).ifPresent(button -> button.onClick().accept(ctx.player())));
    }

    public void open(Player viewer, PlayerRef viewerRef, Request request) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(viewerRef, "viewerRef");
        Objects.requireNonNull(request, "request");
        scheduler.onGlobal(() -> {
            List<PlayerRef> roster = new ArrayList<>(server.getOnlinePlayers().stream()
                    .filter(viewer::canSee)
                    .map(BukkitRefs::toRef)
                    .toList());
            for (OnlinePlayer elsewhere : network.elsewhere(viewer)) {
                roster.add(elsewhere.player());
            }
            menus.open(viewer, SPEC_ID, new Session(request, List.copyOf(roster)));
        });
    }

    private void promptOffline(Player viewer, PlayerRef viewerRef, Request request) {
        textInput.prompt(
                viewer,
                InputRequest.of(INPUT_KEY, GuiMessageKey.PLAYER_PICKER_CUSTOM_PROMPT.key()),
                text -> resolveTyped(viewer, viewerRef, request, text),
                () -> open(viewer, viewerRef, request));
    }

    void resolveTyped(Player viewer, PlayerRef viewerRef, Request request, String input) {
        String name = input.strip();
        scheduler.async(() -> {
            NameMatch match = request.offlineResolver().apply(name);
            Optional<PlayerRef> resolved = match.player();
            scheduler.onEntity(viewerRef, () -> {
                if (resolved.isEmpty()) {
                    MessageLine miss = match.miss(request.unknownPlayerKey(), Map.of("player", name));
                    sink.deliver(viewerRef, messages.resolve(viewerRef, miss.key(), miss.args()));
                    open(viewer, viewerRef, request);
                    return;
                }
                request.onPick().accept(resolved.get());
            });
        });
    }

    private String text(MenuContext ctx, MessageKey key, Map<String, String> placeholders) {
        return messages.resolve(BukkitRefs.toRef(ctx.viewer()), key, placeholders);
    }

    private static PlayerRef candidateOf(MenuContext ctx) {
        return ctx.entry(PlayerRef.class);
    }

    private static Request requestOf(MenuContext ctx) {
        return ctx.subject(Session.class).request();
    }

    private static Request requestOf(MenuActionContext ctx) {
        return ctx.subject(Session.class).request();
    }

    private static Optional<FooterButton> footer(MenuContext ctx, int index) {
        return footer(requestOf(ctx), index);
    }

    private static Optional<FooterButton> footer(MenuActionContext ctx, int index) {
        return footer(requestOf(ctx), index);
    }

    private static Optional<FooterButton> footer(Request request, int index) {
        List<FooterButton> footers = request.footerButtons();
        return index < footers.size() ? Optional.of(footers.get(index)) : Optional.empty();
    }

    public record Session(Request request, List<PlayerRef> roster) {

        public Session {
            Objects.requireNonNull(request, "request");
            roster = List.copyOf(Objects.requireNonNull(roster, "roster"));
        }
    }

    public record Request(
            MessageKey title,
            Consumer<PlayerRef> onPick,
            Function<String, NameMatch> offlineResolver,
            MessageKey unknownPlayerKey,
            List<FooterButton> footerButtons,
            @Nullable Consumer<Player> hubBack) {

        public Request {
            Objects.requireNonNull(title, "title");
            Objects.requireNonNull(onPick, "onPick");
            Objects.requireNonNull(offlineResolver, "offlineResolver");
            Objects.requireNonNull(unknownPlayerKey, "unknownPlayerKey");
            footerButtons = List.copyOf(Objects.requireNonNull(footerButtons, "footerButtons"));
        }

        public Request(
                MessageKey title,
                Consumer<PlayerRef> onPick,
                Function<String, NameMatch> offlineResolver,
                MessageKey unknownPlayerKey,
                List<FooterButton> footerButtons) {
            this(title, onPick, offlineResolver, unknownPlayerKey, footerButtons, null);
        }

        public Request(
                MessageKey title,
                Consumer<PlayerRef> onPick,
                Function<String, NameMatch> offlineResolver,
                MessageKey unknownPlayerKey) {
            this(title, onPick, offlineResolver, unknownPlayerKey, List.of());
        }

        public Request fromHub(Consumer<Player> back) {
            return new Request(
                    title,
                    onPick,
                    offlineResolver,
                    unknownPlayerKey,
                    footerButtons,
                    Objects.requireNonNull(back, "back"));
        }
    }

    public record FooterButton(MessageKey label, MessageKey lore, Material icon, Consumer<Player> onClick) {

        public FooterButton {
            Objects.requireNonNull(label, "label");
            Objects.requireNonNull(lore, "lore");
            Objects.requireNonNull(icon, "icon");
            Objects.requireNonNull(onClick, "onClick");
        }
    }
}
