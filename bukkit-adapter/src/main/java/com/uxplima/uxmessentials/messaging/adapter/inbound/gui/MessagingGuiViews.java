package com.uxplima.uxmessentials.messaging.adapter.inbound.gui;

import java.nio.file.Path;
import java.util.Objects;

import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.messaging.adapter.MessagingServices;
import com.uxplima.uxmessentials.messaging.application.port.IgnoreStore;
import com.uxplima.uxmessentials.messaging.application.port.MailRepository;
import com.uxplima.uxmessentials.messaging.application.port.MessageToggleStore;
import com.uxplima.uxmessentials.messaging.application.port.SocialSpyStore;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiLayouts;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiText;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.HubTrail;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Permissions;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmlib.gui.input.TextInput;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.scheduler.Scheduler;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class MessagingGuiViews {

    private final MessagingSettingsView settingsView;
    private final IgnoreListMenu ignoreMenu;
    private final MailboxMenu mailboxMenu;

    private MessagingGuiViews(MessagingSettingsView settingsView, IgnoreListMenu ignoreMenu, MailboxMenu mailboxMenu) {
        this.settingsView = settingsView;
        this.ignoreMenu = ignoreMenu;
        this.mailboxMenu = mailboxMenu;
    }

    public static MessagingGuiViews create(
            GuiText guiText,
            Scheduler scheduler,
            Messages messages,
            Permissions permissions,
            MessagingServices services,
            MessageToggleStore toggles,
            SocialSpyStore socialSpy,
            IgnoreStore ignores,
            MailRepository mail,
            PlayerLookup players,
            TextInput textInput,
            GuiLayouts layouts,
            Menus menus,
            MenuBindings menuBindings,
            Path dataFolder,
            Logger log,
            HubTrail hubTrail) {
        Objects.requireNonNull(guiText, "guiText");
        Objects.requireNonNull(scheduler, "scheduler");
        Objects.requireNonNull(messages, "messages");
        Objects.requireNonNull(permissions, "permissions");
        Objects.requireNonNull(services, "services");
        Objects.requireNonNull(toggles, "toggles");
        Objects.requireNonNull(socialSpy, "socialSpy");
        Objects.requireNonNull(ignores, "ignores");
        Objects.requireNonNull(mail, "mail");
        Objects.requireNonNull(players, "players");
        Objects.requireNonNull(textInput, "textInput");
        Objects.requireNonNull(layouts, "layouts");
        Objects.requireNonNull(menus, "menus");
        Objects.requireNonNull(menuBindings, "menuBindings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(log, "log");
        Objects.requireNonNull(hubTrail, "hubTrail");

        MessagingSettingsView settingsView = new MessagingSettingsView(
                guiText, scheduler, layouts, messages, toggles, socialSpy, permissions, menus, hubTrail);

        IgnoreListMenu ignoreMenu = new IgnoreListMenu(
                menus, scheduler, ignores, services.ignore(), services.unignore(), players, textInput);
        ignoreMenu.register(menuBindings, dataFolder, log);

        MailboxMenu mailboxMenu = new MailboxMenu(menus, guiText, scheduler, mail, services.clearMail());
        mailboxMenu.register(menuBindings, dataFolder, log);

        return new MessagingGuiViews(settingsView, ignoreMenu, mailboxMenu);
    }

    public void openSettings(Player player, PlayerRef viewer) {
        settingsView.open(player, viewer);
    }

    public void openIgnore(Player player, PlayerRef viewer) {
        ignoreMenu.open(player);
    }

    public void openMailbox(Player player, PlayerRef viewer) {
        mailboxMenu.open(player);
    }

    public MessagingSettingsView settingsView() {
        return settingsView;
    }

    public IgnoreListMenu ignoreMenu() {
        return ignoreMenu;
    }

    public MailboxMenu mailboxMenu() {
        return mailboxMenu;
    }
}
