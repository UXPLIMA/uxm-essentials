package com.uxplima.uxmessentials.moderation.adapter.inbound.gui;

import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiConsumer;

import org.bukkit.Material;
import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;

import com.uxplima.uxmessentials.moderation.domain.ModerationMessageKey;
import com.uxplima.uxmessentials.moderation.domain.SanctionDuration;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.DescribedSetting;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiText;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmlib.menu.EntityEditorLayout;
import com.uxplima.uxmlib.menu.EntityEditorView;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.property.EditableProperty;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PunishmentDetailView {

    private final GuiText guiText;
    private final Scheduler scheduler;
    private final PunishmentRevoker revoker;
    private final Clock clock;
    private final EntityEditorView<ActivePunishment> editor;

    public PunishmentDetailView(
            Menus menus,
            GuiText guiText,
            Scheduler scheduler,
            PunishmentRevoker revoker,
            Clock clock,
            EntityEditorLayout layout,
            BiConsumer<Player, PlayerRef> onBack,
            BiConsumer<Player, ActivePunishment> onHistory) {
        Objects.requireNonNull(menus, "menus");
        this.guiText = Objects.requireNonNull(guiText, "guiText");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.revoker = Objects.requireNonNull(revoker, "revoker");
        this.clock = Objects.requireNonNull(clock, "clock");
        Objects.requireNonNull(layout, "layout");
        Objects.requireNonNull(onBack, "onBack");
        Objects.requireNonNull(onHistory, "onHistory");
        this.editor = EntityEditorView.<ActivePunishment>builder()
                .menus(menus)
                .guiText(guiText)
                .layout(layout)
                .title((viewer, p) -> guiText.text(
                        viewer, ModerationMessageKey.MOD_GUI_DETAIL_TITLE.key(), Map.of("player", p.targetName())))
                .valueLore("")
                .backName(ModerationMessageKey.MOD_GUI_DETAIL_BACK.key())
                .properties(punishment -> DescribedSetting.all(guiText, properties(punishment, onHistory)))
                .onBack(player -> onBack.accept(player, BukkitRefs.toRef(player)))
                .onDelete(
                        ModerationMessageKey.MOD_GUI_DETAIL_REVOKE.key(),
                        ModerationMessageKey.MOD_GUI_DETAIL_REVOKE_CONFIRM.key(),
                        this::revoke)
                .deleteLore(ModerationMessageKey.MOD_GUI_DETAIL_REVOKE_LORE.key())
                .build();
    }

    public void open(Player player, PlayerRef viewer, ActivePunishment punishment) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(punishment, "punishment");
        editor.open(player, punishment);
    }

    public EntityEditorView<ActivePunishment> grid() {
        return editor;
    }

    private List<EditableProperty> properties(
            ActivePunishment punishment, BiConsumer<Player, ActivePunishment> onHistory) {
        return List.of(
                new LabelProperty(
                        ModerationMessageKey.MOD_GUI_DETAIL_TARGET,
                        Material.PLAYER_HEAD,
                        viewer -> punishment.targetName()),
                new LabelProperty(
                        ModerationMessageKey.MOD_GUI_DETAIL_TYPE,
                        Material.PAPER,
                        viewer -> plain(viewer, punishment.kind().label())),
                new LabelProperty(
                        ModerationMessageKey.MOD_GUI_DETAIL_ISSUER,
                        Material.WRITABLE_BOOK,
                        viewer -> punishment.issuer().name()),
                new LabelProperty(
                        ModerationMessageKey.MOD_GUI_DETAIL_REASON,
                        Material.BOOK,
                        viewer -> reason(viewer, punishment)),
                new LabelProperty(
                        ModerationMessageKey.MOD_GUI_DETAIL_REMAINING,
                        Material.CLOCK,
                        viewer -> remaining(viewer, punishment)),
                new ModerationActionProperty(
                        ModerationMessageKey.MOD_GUI_DETAIL_HISTORY,
                        Material.BOOKSHELF,
                        viewer -> "",
                        (player, reopen) -> onHistory.accept(player, punishment)));
    }

    private void revoke(Player player, ActivePunishment punishment) {
        PlayerRef actor = com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs.toRef(player);
        PlayerRef target = new PlayerRef(punishment.target(), punishment.targetName());
        scheduler.async(() -> revoker.revoke(actor, target, punishment.kind()));
    }

    private String reason(PlayerRef viewer, ActivePunishment punishment) {
        return punishment
                .reason()
                .filter(r -> !r.isBlank())
                .orElseGet(() -> plain(viewer, ModerationMessageKey.MOD_GUI_VALUE_NONE));
    }

    private String remaining(PlayerRef viewer, ActivePunishment punishment) {
        if (punishment.isPermanent()) {
            return plain(viewer, ModerationMessageKey.MOD_GUI_VALUE_PERMANENT);
        }
        Duration left = punishment
                .until()
                .map(until -> Duration.between(clock.instant(), until))
                .or(punishment::remaining)
                .orElse(Duration.ZERO);
        return SanctionDuration.readable(left.isNegative() ? Duration.ZERO : left);
    }

    private String plain(PlayerRef viewer, ModerationMessageKey key) {
        Component rendered = guiText.text(viewer, key);
        return net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText()
                .serialize(rendered);
    }
}
