package com.uxplima.uxmessentials.warps.adapter.inbound.gui;

import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.Material;
import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;

import com.uxplima.uxmessentials.playerwarps.application.port.PlayerWarpRepository;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpName;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.MenuText;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.EngineLog;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.StyledText;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import com.uxplima.uxmessentials.warps.application.UseWarp;
import com.uxplima.uxmessentials.warps.application.port.WarpRepository;
import com.uxplima.uxmessentials.warps.domain.Warp;
import com.uxplima.uxmessentials.warps.domain.WarpName;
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
public final class WarpEditorView {

    public static final String SPEC_ID = "warp-editor";

    private static final String SPEC_RESOURCE = "modules/warps/gui/warp-editor.conf";
    private static final int ROWS = 3;

    private static final Material DEFAULT_ICON = Material.ENDER_PEARL;

    private final Menus menus;
    private final Messages messages;
    private final Scheduler scheduler;
    private final SerialWarpEdits edits;
    private final WarpRepository warpRepository;
    private final TextInput textInput;
    private final UseWarp useWarp;
    private final PlayerWarpRepositoryHandle playerWarpRepositoryHandle;
    private final PlayerWarpGoToHandle playerWarpGoTo;
    private final EditableWarpLoader loader;

    private @Nullable WarpCategorySelectorMenu categorySelector;

    private @Nullable WarpWelcomeMessagesView welcomeMessagesView;
    private @Nullable WarpSoundMenu soundMenu;
    private @Nullable WarpSoundSelectorView soundSelectorView;
    private @Nullable WarpParticleSelectorView particleSelectorView;

    public WarpEditorView(
            Menus menus,
            Messages messages,
            Scheduler scheduler,
            WarpRepository warpRepository,
            TextInput textInput,
            UseWarp useWarp,
            PlayerWarpRepositoryHandle playerWarpRepositoryHandle,
            PlayerWarpGoToHandle playerWarpGoTo) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.warpRepository = Objects.requireNonNull(warpRepository, "warpRepository");
        this.textInput = Objects.requireNonNull(textInput, "textInput");
        this.useWarp = Objects.requireNonNull(useWarp, "useWarp");
        this.playerWarpRepositoryHandle =
                Objects.requireNonNull(playerWarpRepositoryHandle, "playerWarpRepositoryHandle");
        this.playerWarpGoTo = Objects.requireNonNull(playerWarpGoTo, "playerWarpGoTo");
        this.loader = new EditableWarpLoader(warpRepository, this);
        this.edits = new SerialWarpEdits(this.scheduler);
    }

    public @Nullable PlayerWarpRepository playerWarpRepository() {
        return playerWarpRepositoryHandle.get();
    }

    public void bind(
            WarpCategorySelectorMenu categorySelector,
            WarpWelcomeMessagesView welcomeMessagesView,
            WarpSoundMenu soundMenu,
            WarpSoundSelectorView soundSelectorView,
            WarpParticleSelectorView particleSelectorView) {
        this.categorySelector = Objects.requireNonNull(categorySelector, "categorySelector");
        this.welcomeMessagesView = Objects.requireNonNull(welcomeMessagesView, "welcomeMessagesView");
        this.soundMenu = Objects.requireNonNull(soundMenu, "soundMenu");
        this.soundSelectorView = Objects.requireNonNull(soundSelectorView, "soundSelectorView");
        this.particleSelectorView = Objects.requireNonNull(particleSelectorView, "particleSelectorView");
    }

    public void register(MenuBindings bindings, Path dataFolder, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(log, "log");
        registerPlaceholders(bindings);
        bindings.condition(
                "warps:editor-server-warp", (ctx, args) -> subject(ctx).owner() == null);
        registerActions(bindings);
        menus.registerSpec(SPEC_ID, MenuSpecs.loadOrBundled(SPEC_RESOURCE, dataFolder, ROWS, EngineLog.of(log)));
    }

    private void registerPlaceholders(MenuBindings bindings) {
        MenuText.text(bindings, "warp_edit_name", ctx -> subject(ctx).warpName());
        MenuText.text(
                bindings,
                "warp_edit_icon_material",
                ctx -> iconMaterial(subject(ctx)).name());
        MenuText.text(
                bindings,
                "warp_edit_icon",
                ctx -> iconMaterial(subject(ctx)).name().toLowerCase(Locale.ROOT));
        MenuText.markup(
                bindings,
                "warp_edit_lock",
                ctx -> lockState(
                        BukkitRefs.toRef(ctx.viewer()), subject(ctx).display().isLocked()));
        MenuText.markup(
                bindings,
                "warp_edit_password",
                ctx -> orNone(ctx, subject(ctx).display().password()));
        MenuText.markup(bindings, "warp_edit_welcome", this::welcomeText);
        MenuText.markup(bindings, "warp_edit_welcome_type", this::welcomeType);
        MenuText.markup(
                bindings,
                "warp_edit_sound_departure",
                ctx -> orNone(ctx, subject(ctx).display().departureSound()));
        MenuText.markup(
                bindings,
                "warp_edit_sound_arrival",
                ctx -> orNone(ctx, subject(ctx).display().arrivalSound()));
        MenuText.markup(
                bindings,
                "warp_edit_particle_departure",
                ctx -> orNone(ctx, subject(ctx).display().departureParticle()));
        MenuText.markup(
                bindings,
                "warp_edit_particle_arrival",
                ctx -> orNone(ctx, subject(ctx).display().arrivalParticle()));
        MenuText.markup(
                bindings,
                "warp_edit_warmup",
                ctx -> seconds(ctx, subject(ctx).display().warmupOverrideSeconds()));
        MenuText.markup(
                bindings,
                "warp_edit_cooldown",
                ctx -> seconds(ctx, subject(ctx).display().cooldownOverrideSeconds()));
        MenuText.markup(bindings, "warp_edit_category", this::categoryName);
        MenuText.text(
                bindings,
                "warp_edit_world",
                ctx -> subject(ctx).display().location().world().name());
        MenuText.text(
                bindings,
                "warp_edit_x",
                ctx -> Integer.toString(subject(ctx).display().location().blockX()));
        MenuText.text(
                bindings,
                "warp_edit_y",
                ctx -> Integer.toString(subject(ctx).display().location().blockY()));
        MenuText.text(
                bindings,
                "warp_edit_z",
                ctx -> Integer.toString(subject(ctx).display().location().blockZ()));
    }

    private void registerActions(MenuBindings bindings) {
        bindings.action("warps:editor-teleport", this::teleport);
        bindings.action("warps:editor-icon-set", this::setIcon);
        bindings.action("warps:editor-icon-clear", this::clearIcon);
        bindings.action("warps:editor-category", this::openCategory);
        bindings.action("warps:editor-lock", this::toggleLock);
        bindings.action("warps:editor-password-set", this::promptPassword);
        bindings.action("warps:editor-password-clear", this::clearPassword);
        bindings.action("warps:editor-welcome", this::openWelcome);
        bindings.action("warps:editor-sounds-departure", ctx -> openSounds(ctx, true));
        bindings.action("warps:editor-sounds-arrival", ctx -> openSounds(ctx, false));
        bindings.action("warps:editor-sounds-clear", this::clearSounds);
        bindings.action("warps:editor-particles-departure", ctx -> openParticles(ctx, true));
        bindings.action("warps:editor-particles-arrival", ctx -> openParticles(ctx, false));
        bindings.action("warps:editor-particles-clear", this::clearParticles);
        bindings.action("warps:editor-warmup-set", ctx -> promptDuration(ctx, true));
        bindings.action("warps:editor-warmup-clear", ctx -> clearDuration(ctx, true));
        bindings.action("warps:editor-cooldown-set", ctx -> promptDuration(ctx, false));
        bindings.action("warps:editor-cooldown-clear", ctx -> clearDuration(ctx, false));
        bindings.action("warps:editor-close", ctx -> ctx.player().closeInventory());
    }

    public void open(Player player, PlayerRef viewer, String warpName, @Nullable PlayerRef warpOwner) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(warpName, "warpName");
        scheduler.onEntity(viewer, () -> {
            WarpDisplay display = snapshot(warpName, warpOwner);
            if (display == null) {
                player.closeInventory();
                return;
            }
            menus.open(player, SPEC_ID, new WarpEditTarget(warpName, warpOwner, display));
        });
    }

    private @Nullable WarpDisplay snapshot(String warpName, @Nullable PlayerRef warpOwner) {
        if (warpOwner != null) {
            PlayerWarpRepository repo = playerWarpRepositoryHandle.get();
            if (repo == null) {
                return null;
            }
            return repo.findByName(PlayerWarpName.of(warpName))
                    .filter(warp -> warp.owner().uuid().equals(warpOwner.uuid()))
                    .map(WarpDisplay::of)
                    .orElse(null);
        }
        return warpRepository.find(WarpName.of(warpName)).map(WarpDisplay::of).orElse(null);
    }

    private void teleport(MenuActionContext ctx) {
        Player player = ctx.player();
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        WarpEditTarget target = subject(ctx);
        player.closeInventory();
        if (target.owner() == null) {
            useWarp.use(viewer, WarpName.of(target.warpName()));
        } else {
            playerWarpGoTo.teleport(viewer, target.owner(), target.warpName());
        }
    }

    private void setIcon(MenuActionContext ctx) {
        Player player = ctx.player();
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        WarpEditTarget target = subject(ctx);
        Material hand = player.getInventory().getItemInMainHand().getType();
        if (hand.isAir()) {
            player.sendMessage(text(viewer, WarpsMessageKey.WARP_EDITOR_ICON_ERROR_HAND));
            reopen(ctx, target);
            return;
        }
        mutateThenReopen(ctx, target, warp -> warp.setIconMaterial(Optional.of(hand.name())));
    }

    private void clearIcon(MenuActionContext ctx) {
        WarpEditTarget target = subject(ctx);
        mutateThenReopen(ctx, target, warp -> warp.setIconMaterial(Optional.empty()));
    }

    private void openCategory(MenuActionContext ctx) {
        WarpEditTarget target = subject(ctx);
        if (categorySelector != null && target.owner() == null) {
            categorySelector.open(ctx.player(), BukkitRefs.toRef(ctx.viewer()), target.warpName());
        }
    }

    private void toggleLock(MenuActionContext ctx) {
        WarpEditTarget target = subject(ctx);
        mutateThenReopen(ctx, target, warp -> warp.setLocked(!warp.isLocked()));
    }

    private void promptPassword(MenuActionContext ctx) {
        WarpEditTarget target = subject(ctx);
        InputRequest request = InputRequest.of("warp.password", WarpsMessageKey.WARP_EDITOR_PASSWORD_PROMPT.key())
                .asSecret();
        prompt(ctx, request, target, input -> {
            mutateThenReopen(ctx, target, warp -> warp.setPassword(Optional.of(input)));
        });
    }

    private void clearPassword(MenuActionContext ctx) {
        WarpEditTarget target = subject(ctx);
        mutateThenReopen(ctx, target, warp -> warp.setPassword(Optional.empty()));
    }

    private void openWelcome(MenuActionContext ctx) {
        WarpEditTarget target = subject(ctx);
        if (welcomeMessagesView != null) {
            welcomeMessagesView.open(ctx.player(), BukkitRefs.toRef(ctx.viewer()), target.warpName(), target.owner());
        }
    }

    private void openSounds(MenuActionContext ctx, boolean departure) {
        WarpEditTarget target = subject(ctx);
        if (target.owner() == null) {
            if (soundMenu != null) {
                soundMenu.open(ctx.viewer(), new WarpSoundEdit(WarpName.of(target.warpName()), departure));
            }
        } else if (soundSelectorView != null) {
            soundSelectorView.open(
                    ctx.player(), BukkitRefs.toRef(ctx.viewer()), target.warpName(), target.owner(), departure);
        }
    }

    private void clearSounds(MenuActionContext ctx) {
        WarpEditTarget target = subject(ctx);
        mutateThenReopen(ctx, target, EditableWarp::clearSounds);
    }

    private void openParticles(MenuActionContext ctx, boolean departure) {
        WarpEditTarget target = subject(ctx);
        if (particleSelectorView != null) {
            particleSelectorView.open(
                    ctx.player(), BukkitRefs.toRef(ctx.viewer()), target.warpName(), target.owner(), departure);
        }
    }

    private void clearParticles(MenuActionContext ctx) {
        WarpEditTarget target = subject(ctx);
        mutateThenReopen(ctx, target, EditableWarp::clearParticles);
    }

    private void promptDuration(MenuActionContext ctx, boolean warmup) {
        WarpEditTarget target = subject(ctx);
        MessageKey promptKey =
                warmup ? WarpsMessageKey.WARP_EDITOR_WARMUP_PROMPT : WarpsMessageKey.WARP_EDITOR_COOLDOWN_PROMPT;
        String key = warmup ? "warp.warmup" : "warp.cooldown";
        prompt(ctx, key, promptKey, target, input -> applyDuration(ctx, target, warmup, input));
    }

    void applyDuration(MenuActionContext ctx, WarpEditTarget target, boolean warmup, String input) {
        double parsed;
        try {
            parsed = Double.parseDouble(input.trim());
        } catch (NumberFormatException notANumber) {
            ctx.player().sendMessage(text(BukkitRefs.toRef(ctx.viewer()), WarpsMessageKey.WARP_EDITOR_INVALID_NUMBER));
            reopen(ctx, target);
            return;
        }
        Optional<Double> seconds = Optional.of(parsed);
        mutateThenReopen(ctx, target, warp -> setDuration(warp, warmup, seconds));
    }

    private void clearDuration(MenuActionContext ctx, boolean warmup) {
        WarpEditTarget target = subject(ctx);
        mutateThenReopen(ctx, target, warp -> setDuration(warp, warmup, Optional.empty()));
    }

    private static void setDuration(EditableWarp warp, boolean warmup, Optional<Double> seconds) {
        if (warmup) {
            warp.setWarmupOverride(seconds);
        } else {
            warp.setCooldownOverride(seconds);
        }
    }

    private void prompt(
            MenuActionContext ctx,
            String inputKey,
            MessageKey promptKey,
            WarpEditTarget target,
            java.util.function.Consumer<String> action) {
        prompt(ctx, InputRequest.of(inputKey, promptKey.key()), target, action);
    }

    private void prompt(
            MenuActionContext ctx,
            InputRequest request,
            WarpEditTarget target,
            java.util.function.Consumer<String> action) {
        Player player = ctx.player();
        player.closeInventory();
        textInput.prompt(player, request, action, () -> reopen(ctx, target));
    }

    private void mutateThenReopen(
            MenuActionContext ctx, WarpEditTarget target, java.util.function.Consumer<EditableWarp> change) {
        Player player = ctx.player();
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        edit(
                target.warpName(),
                target.owner(),
                player,
                viewer,
                change,
                () -> open(player, viewer, target.warpName(), target.owner()));
    }

    void edit(
            String warpName,
            @Nullable PlayerRef warpOwner,
            Player player,
            PlayerRef viewer,
            java.util.function.Consumer<EditableWarp> change,
            Runnable then) {
        queue(
                warpName,
                warpOwner,
                player,
                viewer,
                () -> {
                    EditableWarp warp = loader.load(warpName, warpOwner);
                    if (warp != null) {
                        change.accept(warp);
                    }
                },
                then);
    }

    void editServerWarp(
            String warpName,
            Player player,
            PlayerRef viewer,
            java.util.function.UnaryOperator<Warp> change,
            Runnable then) {
        queue(
                warpName,
                null,
                player,
                viewer,
                () -> warpRepository
                        .find(WarpName.of(warpName))
                        .ifPresent(warp -> warpRepository.save(change.apply(warp))),
                then);
    }

    private void queue(
            String warpName,
            @Nullable PlayerRef warpOwner,
            Player player,
            PlayerRef viewer,
            Runnable save,
            Runnable then) {
        String key = (warpOwner == null ? "server" : warpOwner.uuid().toString()) + ":"
                + warpName.toLowerCase(java.util.Locale.ROOT);
        edits.run(key, () -> {
            try {
                save.run();
            } catch (RuntimeException failure) {
                scheduler.onEntity(
                        viewer, () -> player.sendMessage(text(viewer, WarpsMessageKey.WARP_EDITOR_SAVE_FAILED)));
                throw failure;
            } finally {
                then.run();
            }
        });
    }

    private void reopen(MenuActionContext ctx, WarpEditTarget target) {
        open(ctx.player(), BukkitRefs.toRef(ctx.viewer()), target.warpName(), target.owner());
    }

    private static Material iconMaterial(WarpEditTarget target) {
        Optional<Material> override = target.display()
                .iconMaterial()
                .map(Material::matchMaterial)
                .filter(material -> material != Material.AIR);
        return override.orElse(DEFAULT_ICON);
    }

    private String welcomeText(MenuContext ctx) {
        List<WelcomeMessage> messages = subject(ctx).display().welcomeMessages();
        return messages.isEmpty()
                ? none(BukkitRefs.toRef(ctx.viewer()))
                : messages.get(0).message();
    }

    private String welcomeType(MenuContext ctx) {
        List<WelcomeMessage> messages = subject(ctx).display().welcomeMessages();
        return messages.isEmpty()
                ? none(BukkitRefs.toRef(ctx.viewer()))
                : messages.get(0).type();
    }

    private String categoryName(MenuContext ctx) {
        WarpEditTarget target = subject(ctx);
        if (target.owner() != null) {
            return none(BukkitRefs.toRef(ctx.viewer()));
        }
        return warpRepository
                .find(WarpName.of(target.warpName()))
                .flatMap(warp -> warp.categoryId())
                .orElseGet(() -> none(BukkitRefs.toRef(ctx.viewer())));
    }

    private String seconds(MenuContext ctx, Optional<Double> value) {
        return value.map(d -> d + "s").orElseGet(() -> none(BukkitRefs.toRef(ctx.viewer())));
    }

    private String orNone(MenuContext ctx, Optional<String> value) {
        return value.map(StyledText::escape).orElseGet(() -> none(BukkitRefs.toRef(ctx.viewer())));
    }

    private String none(PlayerRef viewer) {
        return messages.resolve(viewer, WarpsMessageKey.WARP_EDITOR_VALUE_NONE, Map.of());
    }

    private String lockState(PlayerRef viewer, boolean locked) {
        WarpsMessageKey key =
                locked ? WarpsMessageKey.WARP_EDITOR_VALUE_LOCKED : WarpsMessageKey.WARP_EDITOR_VALUE_UNLOCKED;
        return messages.resolve(viewer, key, Map.of());
    }

    private Component text(PlayerRef viewer, MessageKey key) {
        return StyledText.render(messages.resolve(viewer, key, Map.of()));
    }

    private WarpEditTarget subject(MenuContext ctx) {
        return ctx.subject(WarpEditTarget.class);
    }

    private WarpEditTarget subject(MenuActionContext ctx) {
        return ctx.subject(WarpEditTarget.class);
    }
}
