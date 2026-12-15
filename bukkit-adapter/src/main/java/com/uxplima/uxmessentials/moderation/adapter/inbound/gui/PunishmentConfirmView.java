package com.uxplima.uxmessentials.moderation.adapter.inbound.gui;

import java.nio.file.Path;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.moderation.domain.ModerationMessageKey;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.MenuText;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.EngineLog;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmlib.gui.input.InputRequest;
import com.uxplima.uxmlib.gui.input.TextInput;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.menu.spec.MenuSpecs;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PunishmentConfirmView {

    public static final String SPEC_ID = "moderation-punishment-confirm";

    private static final String SPEC_RESOURCE = "modules/moderation/gui/moderation-punishment-confirm.conf";
    private static final int ROWS = 3;
    private static final String REASON_KEY = "moderation.reason";

    private final Menus menus;
    private final Scheduler scheduler;
    private final TextInput textInput;

    public PunishmentConfirmView(Menus menus, Scheduler scheduler, TextInput textInput) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.textInput = Objects.requireNonNull(textInput, "textInput");
    }

    public void register(MenuBindings bindings, Path dataFolder, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(log, "log");
        MenuText.text(
                bindings,
                "mod_confirm_title_key",
                ctx -> subject(ctx).action().confirmTitle().key());
        MenuText.text(
                bindings, "mod_confirm_player", ctx -> subject(ctx).target().name());
        MenuText.text(
                bindings,
                "mod_confirm_apply_label_key",
                ctx -> subject(ctx).action().applyLabel().key());
        MenuText.text(
                bindings,
                "mod_confirm_apply_lore_key",
                ctx -> subject(ctx).action().applyLore().key());
        MenuText.text(
                bindings,
                "mod_confirm_silent_label_key",
                ctx -> silentLabelKey(subject(ctx).action()));
        MenuText.text(
                bindings,
                "mod_confirm_silent_lore_key",
                ctx -> silentLoreKey(subject(ctx).action()));
        MenuText.text(
                bindings, "mod_confirm_reason", ctx -> subject(ctx).reason().orElse(""));
        MenuText.text(bindings, "mod_confirm_reason_lore_key", ctx -> reasonLoreKey(subject(ctx)));
        bindings.condition(
                "moderation:confirm-silent-offered",
                (ctx, args) -> subject(ctx).action().silentSupported());
        bindings.action("moderation:punish-apply", ctx -> confirm(ctx, false));
        bindings.action("moderation:punish-apply-silent", ctx -> confirm(ctx, true));
        bindings.action("moderation:set-reason", this::promptReason);
        bindings.action(
                "moderation:punish-back",
                ctx -> ctx.subject(Confirm.class).onBack().run());
        menus.registerSpec(SPEC_ID, MenuSpecs.loadOrBundled(SPEC_RESOURCE, dataFolder, ROWS, EngineLog.of(log)));
    }

    public void open(
            Player viewer,
            PlayerRef target,
            PunishmentAction action,
            PunishmentAction.Executor executor,
            Runnable onBack) {
        open(viewer, target, action, executor, onBack, Optional.empty());
    }

    private void open(
            Player actor,
            PlayerRef target,
            PunishmentAction action,
            PunishmentAction.Executor executor,
            Runnable onBack,
            Optional<String> reason) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(action, "action");
        Objects.requireNonNull(executor, "executor");
        Objects.requireNonNull(onBack, "onBack");
        Objects.requireNonNull(reason, "reason");
        menus.open(actor, SPEC_ID, new Confirm(action, target, executor, reason, onBack));
    }

    void confirm(MenuActionContext ctx, boolean silent) {
        Player viewer = ctx.player();
        PlayerRef actor = BukkitRefs.toRef(viewer);
        Confirm subject = ctx.subject(Confirm.class);
        scheduler.onEntity(actor, () -> {
            viewer.closeInventory();
            subject.executor().execute(actor, subject.target(), subject.reason(), silent);
        });
    }

    private void promptReason(MenuActionContext ctx) {
        Player viewer = ctx.player();
        Confirm subject = ctx.subject(Confirm.class);
        InputRequest request = InputRequest.of(REASON_KEY, ModerationMessageKey.MOD_GUI_CONFIRM_REASON_PROMPT.key());
        textInput.prompt(
                viewer,
                request,
                text -> applyReason(viewer, subject, reasonOf(text)),
                () -> applyReason(viewer, subject, subject.reason()));
    }

    void applyReason(Player actor, Confirm subject, Optional<String> reason) {
        open(actor, subject.target(), subject.action(), subject.executor(), subject.onBack(), reason);
    }

    private static Optional<String> reasonOf(String text) {
        return text.isBlank() ? Optional.empty() : Optional.of(text.strip());
    }

    private static String silentLabelKey(PunishmentAction action) {
        return action.silentLabel().orElse(action.applyLabel()).key();
    }

    private static String silentLoreKey(PunishmentAction action) {
        return action.silentLore().orElse(action.applyLore()).key();
    }

    private static String reasonLoreKey(Confirm subject) {
        return subject.reason().isPresent()
                ? ModerationMessageKey.MOD_GUI_CONFIRM_REASON_SET_LORE.key()
                : ModerationMessageKey.MOD_GUI_CONFIRM_REASON_NONE_LORE.key();
    }

    private Confirm subject(MenuContext ctx) {
        return ctx.subject(Confirm.class);
    }

    public record Confirm(
            PunishmentAction action,
            PlayerRef target,
            PunishmentAction.Executor executor,
            Optional<String> reason,
            Runnable onBack) {

        public Confirm {
            Objects.requireNonNull(action, "action");
            Objects.requireNonNull(target, "target");
            Objects.requireNonNull(executor, "executor");
            Objects.requireNonNull(reason, "reason");
            Objects.requireNonNull(onBack, "onBack");
        }
    }
}
