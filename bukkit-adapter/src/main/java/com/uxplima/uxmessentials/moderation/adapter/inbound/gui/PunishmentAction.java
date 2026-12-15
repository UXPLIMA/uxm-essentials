package com.uxplima.uxmessentials.moderation.adapter.inbound.gui;

import java.util.Optional;

import com.uxplima.uxmessentials.moderation.domain.ModerationMessageKey;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public enum PunishmentAction {
    BAN(
            ModerationMessageKey.MOD_GUI_PICK_BAN_TITLE,
            ModerationMessageKey.MOD_GUI_CONFIRM_BAN_TITLE,
            ModerationMessageKey.MOD_GUI_CONFIRM_BAN,
            ModerationMessageKey.MOD_GUI_CONFIRM_BAN_LORE,
            Optional.of(ModerationMessageKey.MOD_GUI_CONFIRM_BAN_SILENT),
            Optional.of(ModerationMessageKey.MOD_GUI_CONFIRM_BAN_SILENT_LORE),
            Optional.empty()),
    MUTE(
            ModerationMessageKey.MOD_GUI_PICK_MUTE_TITLE,
            ModerationMessageKey.MOD_GUI_CONFIRM_MUTE_TITLE,
            ModerationMessageKey.MOD_GUI_CONFIRM_MUTE,
            ModerationMessageKey.MOD_GUI_CONFIRM_MUTE_LORE,
            Optional.of(ModerationMessageKey.MOD_GUI_CONFIRM_MUTE_SILENT),
            Optional.of(ModerationMessageKey.MOD_GUI_CONFIRM_MUTE_SILENT_LORE),
            Optional.empty()),
    TEMPBAN(
            ModerationMessageKey.MOD_GUI_PICK_TEMPBAN_TITLE,
            ModerationMessageKey.MOD_GUI_CONFIRM_TEMPBAN_TITLE,
            ModerationMessageKey.MOD_GUI_CONFIRM_TEMPBAN,
            ModerationMessageKey.MOD_GUI_CONFIRM_TEMPBAN_LORE,
            Optional.of(ModerationMessageKey.MOD_GUI_CONFIRM_TEMPBAN_SILENT),
            Optional.of(ModerationMessageKey.MOD_GUI_CONFIRM_TEMPBAN_SILENT_LORE),
            Optional.of(ModerationMessageKey.MOD_GUI_DURATION_TEMPBAN_TITLE)),
    TEMPMUTE(
            ModerationMessageKey.MOD_GUI_PICK_TEMPMUTE_TITLE,
            ModerationMessageKey.MOD_GUI_CONFIRM_TEMPMUTE_TITLE,
            ModerationMessageKey.MOD_GUI_CONFIRM_TEMPMUTE,
            ModerationMessageKey.MOD_GUI_CONFIRM_TEMPMUTE_LORE,
            Optional.of(ModerationMessageKey.MOD_GUI_CONFIRM_TEMPMUTE_SILENT),
            Optional.of(ModerationMessageKey.MOD_GUI_CONFIRM_TEMPMUTE_SILENT_LORE),
            Optional.of(ModerationMessageKey.MOD_GUI_DURATION_TEMPMUTE_TITLE)),
    WARN(
            ModerationMessageKey.MOD_GUI_PICK_WARN_TITLE,
            ModerationMessageKey.MOD_GUI_CONFIRM_WARN_TITLE,
            ModerationMessageKey.MOD_GUI_CONFIRM_WARN,
            ModerationMessageKey.MOD_GUI_CONFIRM_WARN_LORE,
            Optional.of(ModerationMessageKey.MOD_GUI_CONFIRM_WARN_SILENT),
            Optional.of(ModerationMessageKey.MOD_GUI_CONFIRM_WARN_SILENT_LORE),
            Optional.empty()),
    BANIP(
            ModerationMessageKey.MOD_GUI_PICK_BANIP_TITLE,
            ModerationMessageKey.MOD_GUI_CONFIRM_BANIP_TITLE,
            ModerationMessageKey.MOD_GUI_CONFIRM_BANIP,
            ModerationMessageKey.MOD_GUI_CONFIRM_BANIP_LORE,
            Optional.empty(),
            Optional.empty(),
            Optional.empty());

    private final ModerationMessageKey pickerTitle;
    private final ModerationMessageKey confirmTitle;
    private final ModerationMessageKey applyLabel;
    private final ModerationMessageKey applyLore;
    private final Optional<ModerationMessageKey> silentLabel;
    private final Optional<ModerationMessageKey> silentLore;
    private final Optional<ModerationMessageKey> durationTitle;

    PunishmentAction(
            ModerationMessageKey pickerTitle,
            ModerationMessageKey confirmTitle,
            ModerationMessageKey applyLabel,
            ModerationMessageKey applyLore,
            Optional<ModerationMessageKey> silentLabel,
            Optional<ModerationMessageKey> silentLore,
            Optional<ModerationMessageKey> durationTitle) {
        this.pickerTitle = pickerTitle;
        this.confirmTitle = confirmTitle;
        this.applyLabel = applyLabel;
        this.applyLore = applyLore;
        this.silentLabel = silentLabel;
        this.silentLore = silentLore;
        this.durationTitle = durationTitle;
    }

    public ModerationMessageKey pickerTitle() {
        return pickerTitle;
    }

    public ModerationMessageKey confirmTitle() {
        return confirmTitle;
    }

    public ModerationMessageKey applyLabel() {
        return applyLabel;
    }

    public ModerationMessageKey applyLore() {
        return applyLore;
    }

    public Optional<ModerationMessageKey> silentLabel() {
        return silentLabel;
    }

    public Optional<ModerationMessageKey> silentLore() {
        return silentLore;
    }

    public boolean silentSupported() {
        return silentLabel.isPresent();
    }

    public boolean timed() {
        return durationTitle.isPresent();
    }

    public Optional<ModerationMessageKey> durationTitle() {
        return durationTitle;
    }

    @FunctionalInterface
    public interface Executor {

        void execute(PlayerRef actor, PlayerRef target, Optional<String> reason, boolean silent);
    }
}
