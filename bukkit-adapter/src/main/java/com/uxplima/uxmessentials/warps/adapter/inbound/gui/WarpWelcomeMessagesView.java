package com.uxplima.uxmessentials.warps.adapter.inbound.gui;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;

import org.bukkit.Material;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.shared.adapter.inbound.gui.MenuText;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.EngineLog;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.warps.application.port.WarpRepository;
import com.uxplima.uxmessentials.warps.domain.WarpsMessageKey;
import com.uxplima.uxmessentials.warps.domain.WelcomeMessage;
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
public final class WarpWelcomeMessagesView {

    public static final String SPEC_ID = "warp-welcome";

    private static final String SPEC_RESOURCE = "modules/warps/gui/warp-welcome.conf";

    public static final String ENTRY_SPEC_ID = "warp-welcome-entry";

    private static final String ENTRY_SPEC_RESOURCE = "modules/warps/gui/warp-welcome-entry.conf";
    private static final int ROWS = 3;

    private static final int ENTRY_LIMIT = 18;

    private final Menus menus;
    private final Scheduler scheduler;
    private final TextInput textInput;
    private final WarpEditorView editorView;
    private final EditableWarpLoader loader;

    private WarpWelcomeMessagesView(
            Menus menus,
            Scheduler scheduler,
            TextInput textInput,
            WarpEditorView editorView,
            EditableWarpLoader loader) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.textInput = Objects.requireNonNull(textInput, "textInput");
        this.editorView = Objects.requireNonNull(editorView, "editorView");
        this.loader = Objects.requireNonNull(loader, "loader");
    }

    public static WarpWelcomeMessagesView create(
            Menus menus,
            Scheduler scheduler,
            TextInput textInput,
            WarpRepository repository,
            WarpEditorView editorView) {
        EditableWarpLoader loader = new EditableWarpLoader(repository, editorView);
        return new WarpWelcomeMessagesView(menus, scheduler, textInput, editorView, loader);
    }

    public void register(MenuBindings bindings, Path dataFolder, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(log, "log");
        bindings.list("warps:welcome", ctx -> subject(ctx).entries());
        MenuText.text(
                bindings,
                "warp_welcome_material",
                ctx -> materialFor(shown(ctx).message().type()).name());
        MenuText.text(
                bindings,
                "warp_welcome_index",
                ctx -> Integer.toString(shown(ctx).index() + 1));
        MenuText.markup(
                bindings, "warp_welcome_text", ctx -> shown(ctx).message().message());
        MenuText.text(bindings, "warp_welcome_type", ctx -> shown(ctx).message().type());
        bindings.action("warps:welcome-edit", this::openEntry);
        bindings.action("warps:welcome-remove", this::removeEntry);
        bindings.action("warps:welcome-cycle", this::cycleEntry);
        bindings.action("warps:welcome-add", this::add);
        bindings.action("warps:welcome-clear", this::clear);
        bindings.action("warps:welcome-back", this::back);
        bindings.action("warps:welcome-entry-text", this::panelText);
        bindings.action("warps:welcome-entry-cycle", this::panelCycle);
        bindings.action("warps:welcome-entry-remove", this::panelRemove);
        bindings.action("warps:welcome-entry-back", this::panelBack);
        menus.registerSpec(SPEC_ID, MenuSpecs.loadOrBundled(SPEC_RESOURCE, dataFolder, ROWS, EngineLog.of(log)));
        menus.registerSpec(
                ENTRY_SPEC_ID, MenuSpecs.loadOrBundled(ENTRY_SPEC_RESOURCE, dataFolder, ROWS, EngineLog.of(log)));
    }

    public void open(Player player, PlayerRef viewer, String warpName, @Nullable PlayerRef warpOwner) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(warpName, "warpName");
        scheduler.onEntity(viewer, () -> {
            EditableWarp warp = loader.load(warpName, warpOwner);
            if (warp == null) {
                player.closeInventory();
                return;
            }
            menus.open(player, SPEC_ID, snapshot(warpName, warpOwner, warp.welcomeMessages()));
        });
    }

    private static WelcomeList snapshot(String warpName, @Nullable PlayerRef warpOwner, List<WelcomeMessage> messages) {
        List<IndexedWelcome> entries = new ArrayList<>();
        for (int i = 0; i < Math.min(messages.size(), ENTRY_LIMIT); i++) {
            entries.add(new IndexedWelcome(i, messages.get(i)));
        }
        return new WelcomeList(warpName, warpOwner, List.copyOf(entries));
    }

    private void openEntry(MenuActionContext ctx) {
        openPanel(ctx.player(), BukkitRefs.toRef(ctx.viewer()), new WelcomeEntry(subject(ctx), entry(ctx)));
    }

    private void openPanel(Player player, PlayerRef viewer, WelcomeEntry panel) {
        scheduler.onEntity(viewer, () -> menus.open(player, ENTRY_SPEC_ID, panel));
    }

    private void removeEntry(MenuActionContext ctx) {
        saveThenOpen(ctx, subject(ctx), removing(entry(ctx)));
    }

    private void cycleEntry(MenuActionContext ctx) {
        saveThenOpen(ctx, subject(ctx), cycling(entry(ctx), new AtomicReference<>()));
    }

    private void panelText(MenuActionContext ctx) {
        WelcomeEntry panel = ctx.subject(WelcomeEntry.class);
        Player player = ctx.player();
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        player.closeInventory();
        textInput.prompt(
                player,
                InputRequest.of("warp.welcome", WarpsMessageKey.WARP_EDITOR_WELCOME_PROMPT.key()),
                input -> {
                    AtomicReference<@Nullable IndexedWelcome> saved = new AtomicReference<>();
                    saveThenPanel(player, viewer, panel.list(), rewriting(panel.entry(), input, saved), saved);
                },
                () -> openPanel(player, viewer, panel));
    }

    private void panelCycle(MenuActionContext ctx) {
        WelcomeEntry panel = ctx.subject(WelcomeEntry.class);
        AtomicReference<@Nullable IndexedWelcome> saved = new AtomicReference<>();
        saveThenPanel(ctx.player(), BukkitRefs.toRef(ctx.viewer()), panel.list(), cycling(panel.entry(), saved), saved);
    }

    private void panelRemove(MenuActionContext ctx) {
        WelcomeEntry panel = ctx.subject(WelcomeEntry.class);
        saveThenOpen(ctx, panel.list(), removing(panel.entry()));
    }

    private void panelBack(MenuActionContext ctx) {
        WelcomeList list = ctx.subject(WelcomeEntry.class).list();
        open(ctx.player(), BukkitRefs.toRef(ctx.viewer()), list.warpName(), list.warpOwner());
    }

    void applyEdit(Player player, PlayerRef viewer, WelcomeList list, IndexedWelcome target, String input) {
        saveThenOpen(player, viewer, list, rewriting(target, input, new AtomicReference<>()));
    }

    private static Function<List<WelcomeMessage>, @Nullable List<WelcomeMessage>> removing(IndexedWelcome target) {
        return messages -> {
            int at = locate(messages, target);
            if (at < 0) {
                return null;
            }
            messages.remove(at);
            return messages;
        };
    }

    private static Function<List<WelcomeMessage>, @Nullable List<WelcomeMessage>> rewriting(
            IndexedWelcome target, String text, AtomicReference<@Nullable IndexedWelcome> saved) {
        return messages -> {
            int at = locate(messages, target);
            if (at < 0) {
                return null;
            }
            WelcomeMessage changed = new WelcomeMessage(text, messages.get(at).type());
            messages.set(at, changed);
            saved.set(new IndexedWelcome(at, changed));
            return messages;
        };
    }

    private static Function<List<WelcomeMessage>, @Nullable List<WelcomeMessage>> cycling(
            IndexedWelcome target, AtomicReference<@Nullable IndexedWelcome> saved) {
        return messages -> {
            int at = locate(messages, target);
            if (at < 0) {
                return null;
            }
            WelcomeMessage existing = messages.get(at);
            WelcomeMessage changed = new WelcomeMessage(existing.message(), nextType(existing.type()));
            messages.set(at, changed);
            saved.set(new IndexedWelcome(at, changed));
            return messages;
        };
    }

    private void saveThenPanel(
            Player player,
            PlayerRef viewer,
            WelcomeList list,
            Function<List<WelcomeMessage>, @Nullable List<WelcomeMessage>> edit,
            AtomicReference<@Nullable IndexedWelcome> saved) {
        save(player, viewer, list, edit, () -> {
            IndexedWelcome now = saved.get();
            if (now == null) {
                open(player, viewer, list.warpName(), list.warpOwner());
            } else {
                openPanel(player, viewer, new WelcomeEntry(list, now));
            }
        });
    }

    private static int locate(List<WelcomeMessage> messages, IndexedWelcome target) {
        int at = target.index();
        if (at >= 0 && at < messages.size() && messages.get(at).equals(target.message())) {
            return at;
        }
        return messages.indexOf(target.message());
    }

    private void add(MenuActionContext ctx) {
        WelcomeList list = subject(ctx);
        Player player = ctx.player();
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        player.closeInventory();
        textInput.prompt(
                player,
                InputRequest.of("warp.welcome", WarpsMessageKey.WARP_EDITOR_WELCOME_PROMPT.key()),
                input -> applyAdd(player, viewer, list, input),
                () -> open(player, viewer, list.warpName(), list.warpOwner()));
    }

    void applyAdd(Player player, PlayerRef viewer, WelcomeList list, String input) {
        saveThenOpen(player, viewer, list, messages -> {
            messages.add(new WelcomeMessage(input, "CHAT"));
            return messages;
        });
    }

    private void clear(MenuActionContext ctx) {
        saveThenOpen(ctx, subject(ctx), messages -> new ArrayList<>());
    }

    private void back(MenuActionContext ctx) {
        WelcomeList list = subject(ctx);
        editorView.open(ctx.player(), BukkitRefs.toRef(ctx.viewer()), list.warpName(), list.warpOwner());
    }

    private void saveThenOpen(
            MenuActionContext ctx,
            WelcomeList list,
            Function<List<WelcomeMessage>, @Nullable List<WelcomeMessage>> edit) {
        saveThenOpen(ctx.player(), BukkitRefs.toRef(ctx.viewer()), list, edit);
    }

    private void saveThenOpen(
            Player player,
            PlayerRef viewer,
            WelcomeList list,
            Function<List<WelcomeMessage>, @Nullable List<WelcomeMessage>> edit) {
        save(player, viewer, list, edit, () -> open(player, viewer, list.warpName(), list.warpOwner()));
    }

    private void save(
            Player player,
            PlayerRef viewer,
            WelcomeList list,
            Function<List<WelcomeMessage>, @Nullable List<WelcomeMessage>> edit,
            Runnable then) {
        editorView.edit(
                list.warpName(),
                list.warpOwner(),
                player,
                viewer,
                warp -> {
                    List<WelcomeMessage> next = edit.apply(new ArrayList<>(warp.welcomeMessages()));
                    if (next != null) {
                        warp.setWelcomeMessages(next);
                    }
                },
                then);
    }

    private static Material materialFor(String type) {
        return switch (type.toUpperCase(Locale.ROOT)) {
            case "CHAT" -> Material.PAPER;
            case "ACTION_BAR" -> Material.REPEATER;
            case "TITLE" -> Material.GOLDEN_HELMET;
            case "SUBTITLE" -> Material.IRON_HELMET;
            case "BOSS_BAR" -> Material.DRAGON_EGG;
            default -> Material.WRITABLE_BOOK;
        };
    }

    private static String nextType(String type) {
        return switch (type.toUpperCase(Locale.ROOT)) {
            case "CHAT" -> "ACTION_BAR";
            case "ACTION_BAR" -> "TITLE";
            case "TITLE" -> "SUBTITLE";
            case "SUBTITLE" -> "BOSS_BAR";
            default -> "CHAT";
        };
    }

    private WelcomeList subject(MenuContext ctx) {
        return ctx.subject(WelcomeList.class);
    }

    private WelcomeList subject(MenuActionContext ctx) {
        return ctx.subject(WelcomeList.class);
    }

    private IndexedWelcome entry(MenuActionContext ctx) {
        return ctx.entry(IndexedWelcome.class);
    }

    private IndexedWelcome shown(MenuContext ctx) {
        if (ctx.entry().orElse(null) instanceof IndexedWelcome row) {
            return row;
        }
        return ctx.subject(WelcomeEntry.class).entry();
    }

    public record WelcomeList(String warpName, @Nullable PlayerRef warpOwner, List<IndexedWelcome> entries) {

        public WelcomeList {
            Objects.requireNonNull(warpName, "warpName");
            entries = List.copyOf(Objects.requireNonNull(entries, "entries"));
        }
    }

    public record IndexedWelcome(int index, WelcomeMessage message) {

        public IndexedWelcome {
            Objects.requireNonNull(message, "message");
        }
    }

    public record WelcomeEntry(WelcomeList list, IndexedWelcome entry) {

        public WelcomeEntry {
            Objects.requireNonNull(list, "list");
            Objects.requireNonNull(entry, "entry");
        }
    }
}
