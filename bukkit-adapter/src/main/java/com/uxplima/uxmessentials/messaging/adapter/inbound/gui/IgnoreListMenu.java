package com.uxplima.uxmessentials.messaging.adapter.inbound.gui;

import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.messaging.application.Ignore;
import com.uxplima.uxmessentials.messaging.application.Unignore;
import com.uxplima.uxmessentials.messaging.application.port.IgnoreStore;
import com.uxplima.uxmessentials.messaging.domain.IgnoreEntry;
import com.uxplima.uxmessentials.messaging.domain.MessagingMessageKey;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.MenuText;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.EngineLog;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmlib.gui.input.InputRequest;
import com.uxplima.uxmlib.gui.input.TextInput;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.menu.spec.MenuSpecs;
import com.uxplima.uxmlib.scheduler.Scheduler;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class IgnoreListMenu {

    public static final String SPEC_ID = "messaging-ignore";

    private static final String SPEC_RESOURCE = "modules/messaging/gui/messaging-ignore.conf";

    private static final String IGNORE_ADD_INPUT_KEY = "messaging.ignore-add";

    private final Menus menus;
    private final Scheduler scheduler;
    private final IgnoreStore ignores;
    private final Ignore ignoreUseCase;
    private final Unignore unignoreUseCase;
    private final PlayerLookup players;
    private final TextInput textInput;

    public IgnoreListMenu(
            Menus menus,
            Scheduler scheduler,
            IgnoreStore ignores,
            Ignore ignoreUseCase,
            Unignore unignoreUseCase,
            PlayerLookup players,
            TextInput textInput) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.ignores = Objects.requireNonNull(ignores, "ignores");
        this.ignoreUseCase = Objects.requireNonNull(ignoreUseCase, "ignoreUseCase");
        this.unignoreUseCase = Objects.requireNonNull(unignoreUseCase, "unignoreUseCase");
        this.players = Objects.requireNonNull(players, "players");
        this.textInput = Objects.requireNonNull(textInput, "textInput");
    }

    public void register(MenuBindings bindings, Path dataFolder, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(log, "log");
        bindings.list("messaging:ignores", this::ignored);
        bindings.condition(
                "messaging:ignores-empty", (ctx, args) -> ignored(ctx).isEmpty());
        MenuText.text(bindings, "ignore_target", this::target);
        bindings.action("messaging:unignore", this::unignore);
        bindings.action("messaging:ignore-add", this::promptAdd);
        menus.registerSpec(SPEC_ID, MenuSpecs.loadOrBundled(SPEC_RESOURCE, dataFolder, 6, EngineLog.of(log)));
    }

    public void open(Player viewer) {
        Objects.requireNonNull(viewer, "viewer");
        menus.open(viewer, SPEC_ID, null);
    }

    private List<IgnoreEntry> ignored(MenuContext ctx) {
        return ignores.load(BukkitRefs.toRef(ctx.viewer())).entries();
    }

    private String target(MenuContext ctx) {
        return ctx.entry(IgnoreEntry.class).ignored().name();
    }

    private void unignore(MenuActionContext ctx) {
        PlayerRef owner = BukkitRefs.toRef(ctx.viewer());
        IgnoreEntry entry = ctx.entry(IgnoreEntry.class);
        scheduler.async(() -> {
            unignoreUseCase.unignore(owner, entry.ignored());
            open(ctx.viewer());
        });
    }

    private void promptAdd(MenuActionContext ctx) {
        Player player = ctx.player();
        player.closeInventory();
        textInput.prompt(
                player,
                InputRequest.of(IGNORE_ADD_INPUT_KEY, MessagingMessageKey.GUI_IGNORE_ADD_PROMPT.key()),
                name -> addByName(ctx.viewer(), name),
                () -> open(ctx.viewer()));
    }

    public void addByName(Player owner, String name) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(name, "name");
        Optional<PlayerRef> target = players.findByName(name);
        scheduler.async(() -> {
            PlayerRef self = BukkitRefs.toRef(owner);
            target.ifPresentOrElse(ref -> ignoreUseCase.ignore(self, ref), () -> ignoreUseCase.unknown(self, name));
            open(owner);
        });
    }
}
