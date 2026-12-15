package com.uxplima.uxmessentials.messaging.adapter;

import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

import com.uxplima.uxmessentials.messaging.adapter.inbound.command.MessagingCommands;
import com.uxplima.uxmessentials.messaging.adapter.inbound.gui.MessagingGuiViews;
import com.uxplima.uxmessentials.messaging.adapter.inbound.listener.UnreadMailListener;
import com.uxplima.uxmessentials.messaging.adapter.outbound.BukkitMessageDelivery;
import com.uxplima.uxmessentials.messaging.adapter.outbound.BukkitStaffAudience;
import com.uxplima.uxmessentials.messaging.adapter.outbound.BusMessagingNetwork;
import com.uxplima.uxmessentials.messaging.adapter.outbound.MailExpirySweep;
import com.uxplima.uxmessentials.messaging.adapter.outbound.api.MessagingApiWrites;
import com.uxplima.uxmessentials.messaging.application.ClearMail;
import com.uxplima.uxmessentials.messaging.application.HelpOp;
import com.uxplima.uxmessentials.messaging.application.Ignore;
import com.uxplima.uxmessentials.messaging.application.ListIgnores;
import com.uxplima.uxmessentials.messaging.application.MessagingSwitches;
import com.uxplima.uxmessentials.messaging.application.MsgToggle;
import com.uxplima.uxmessentials.messaging.application.ReadMail;
import com.uxplima.uxmessentials.messaging.application.RelayPrivateMessage;
import com.uxplima.uxmessentials.messaging.application.Reply;
import com.uxplima.uxmessentials.messaging.application.ReplyToggle;
import com.uxplima.uxmessentials.messaging.application.SendMail;
import com.uxplima.uxmessentials.messaging.application.SendMailToAll;
import com.uxplima.uxmessentials.messaging.application.SendMessage;
import com.uxplima.uxmessentials.messaging.application.SharedConversations;
import com.uxplima.uxmessentials.messaging.application.SharedSocialSpy;
import com.uxplima.uxmessentials.messaging.application.SocialSpy;
import com.uxplima.uxmessentials.messaging.application.Unignore;
import com.uxplima.uxmessentials.messaging.application.UnreadMailNotice;
import com.uxplima.uxmessentials.messaging.application.port.AfkStatus;
import com.uxplima.uxmessentials.messaging.application.port.IgnoreStore;
import com.uxplima.uxmessentials.messaging.application.port.MailRepository;
import com.uxplima.uxmessentials.messaging.application.port.MessageDelivery;
import com.uxplima.uxmessentials.messaging.application.port.MessageToggleStore;
import com.uxplima.uxmessentials.messaging.application.port.MutePolicy;
import com.uxplima.uxmessentials.messaging.application.port.ReplyRoutingStore;
import com.uxplima.uxmessentials.messaging.application.port.VanishVisibility;
import com.uxplima.uxmessentials.persistence.messaging.CachedIgnoreStore;
import com.uxplima.uxmessentials.persistence.messaging.MessagingStores;
import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import com.uxplima.uxmessentials.persistence.settings.SettingsStores;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiLayouts;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiText;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.HubTrail;
import com.uxplima.uxmessentials.shared.adapter.inbound.settings.HeldSettingsListener;
import com.uxplima.uxmessentials.shared.adapter.inbound.settings.LegacySwitches;
import com.uxplima.uxmessentials.shared.adapter.outbound.bus.Bus;
import com.uxplima.uxmessentials.shared.adapter.outbound.bus.IgnoreSync;
import com.uxplima.uxmessentials.shared.adapter.outbound.bus.PlayerSettingsSync;
import com.uxplima.uxmessentials.shared.adapter.outbound.chat.UxmChatStepBack;
import com.uxplima.uxmessentials.shared.adapter.outbound.papi.StoresMessagingPlaceholders;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.module.KernelPorts;
import com.uxplima.uxmessentials.shared.application.module.ModuleContext;
import com.uxplima.uxmessentials.shared.application.port.NetworkPresence;
import com.uxplima.uxmessentials.shared.application.settings.HeldSettings;
import com.uxplima.uxmessentials.shared.application.settings.PlayerSwitches;
import com.uxplima.uxmessentials.shared.application.settings.SettingsSessions;
import com.uxplima.uxmessentials.shared.domain.OnlinePlayer;
import com.uxplima.uxmlib.gui.input.TextInput;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.scheduler.PaperScheduler;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class MessagingWiring {

    private MessagingWiring() {}

    public static Wired wire(
            Plugin plugin,
            ModuleContext ctx,
            Persistence persistence,
            Optional<MutePolicy> mute,
            VanishVisibility vanish,
            Bus bus,
            NetworkPresence presence,
            GuiText guiText,
            GuiLayouts guiLayouts,
            TextInput textInput,
            Menus menus,
            MenuBindings menuBindings,
            HubTrail hubTrail) {
        Objects.requireNonNull(plugin, "plugin");
        Objects.requireNonNull(ctx, "ctx");
        Objects.requireNonNull(persistence, "persistence");
        Objects.requireNonNull(mute, "mute");
        Objects.requireNonNull(vanish, "vanish");
        Objects.requireNonNull(bus, "bus");
        Objects.requireNonNull(presence, "presence");
        Objects.requireNonNull(guiText, "guiText");
        Objects.requireNonNull(guiLayouts, "guiLayouts");
        Objects.requireNonNull(textInput, "textInput");
        Objects.requireNonNull(hubTrail, "hubTrail");
        Objects.requireNonNull(menus, "menus");
        Objects.requireNonNull(menuBindings, "menuBindings");
        KernelPorts kernel = ctx.kernel();
        MessagingSettings settings = new MessagingSettings(ctx.config());
        AtomicBoolean running = new AtomicBoolean(true);
        Stores stores = stores(kernel, persistence, bus);
        MutableMutePolicy mutePolicy = new MutableMutePolicy();
        mute.ifPresent(mutePolicy::bind);
        MutableAfkStatus afkStatus = new MutableAfkStatus();
        BusMessagingNetwork network = new BusMessagingNetwork(bus.publisher(), kernel.log());
        UxmChatStepBack chat = new UxmChatStepBack(plugin.getServer());
        MessagingServices services = assemble(
                kernel, settings, stores, mutePolicy, afkStatus, vanish, network, presence, chat, Clock.systemUTC());
        HeldSettingsListener heldSettings = new HeldSettingsListener(
                new SettingsSessions(stores.held(), kernel.scheduler()), kernel.playerLookup());
        heldSettings.adoptOnline(plugin.getServer().getOnlinePlayers());
        List<Listener> listeners = List.of(
                heldSettings,
                new LegacySwitches(
                        plugin,
                        stores.switches(),
                        Map.of(
                                "msg-toggle-off", MessagingSwitches.MESSAGES,
                                "reply-toggle-off", MessagingSwitches.REPLIES)),
                new UnreadMailListener(
                        new UnreadMailNotice(
                                stores.mail(),
                                new BukkitMessageDelivery(kernel.messages(), kernel.messageSink()),
                                kernel.log(),
                                presence),
                        kernel.scheduler()));
        network.bind(services.relay(), services.helpOp(), services.sendMail());
        bus.registry().register(network::onFrame);
        MailExpirySweep sweep = new MailExpirySweep(
                kernel.scheduler(),
                stores.mail(),
                settings.sweepInterval(),
                settings.mailRetention(),
                running::get,
                kernel.log(),
                Clock.systemUTC());
        MessagingGuiViews views = MessagingGuiViews.create(
                guiText,
                new PaperScheduler(plugin),
                kernel.messages(),
                kernel.permissions(),
                services,
                stores.toggles(),
                stores.socialSpy(),
                stores.ignores(),
                stores.mail(),
                kernel.playerLookup(),
                textInput,
                guiLayouts,
                menus,
                menuBindings,
                plugin.getDataFolder().toPath(),
                kernel.log(),
                hubTrail);
        PrivateMessageRoute route = new PrivateMessageRoute(services, kernel.messages(), kernel.messageSink());
        List<CommandRegistration> commands = MessagingCommands.all(
                services,
                kernel.messages(),
                kernel.messageSink(),
                views,
                () -> presence.online().stream()
                        .filter(online -> !online.server().equals(presence.localServer()))
                        .map(OnlinePlayer::player)
                        .toList(),
                route);
        return new Wired(
                commands,
                listeners,
                sweep,
                stores,
                mutePolicy,
                afkStatus,
                running,
                views,
                MessagingApiWrites.of(services),
                route);
    }

    private static MessagingServices assemble(
            KernelPorts kernel,
            MessagingSettings settings,
            Stores stores,
            MutePolicy mute,
            AfkStatus afk,
            VanishVisibility vanish,
            BusMessagingNetwork network,
            NetworkPresence presence,
            UxmChatStepBack chat,
            Clock clock) {
        Notifier notifier = new Notifier(kernel.messages(), kernel.messageSink());
        MessageDelivery delivery = new BukkitMessageDelivery(kernel.messages(), kernel.messageSink());
        SendMail sendMail = new SendMail(
                stores.mail(), stores.ignores(), delivery, network, mute, notifier, kernel.events(), clock);
        SendMessage sendMessage = new SendMessage(
                delivery,
                stores.ignores(),
                stores.conversations(),
                stores.toggles(),
                stores.socialSpy(),
                network,
                mute,
                afk,
                sendMail,
                settings.offlineToMail(),
                notifier,
                kernel.events(),
                clock);
        RelayPrivateMessage relay = new RelayPrivateMessage(
                sendMessage,
                stores.replyRouting(),
                vanish,
                presence,
                network,
                notifier,
                kernel.scheduler(),
                () -> chat.covers(UxmChatStepBack.PRIVATE_MESSAGES));
        return new MessagingServices(
                sendMessage,
                relay,
                new Reply(
                        sendMessage,
                        stores.conversations(),
                        kernel.playerLookup(),
                        vanish,
                        stores.replyRouting(),
                        notifier,
                        settings.replyTtl(),
                        clock,
                        relay,
                        kernel.scheduler()),
                sendMail,
                new SendMailToAll(stores.mail(), clock),
                new ReadMail(stores.mail(), delivery, notifier),
                new ClearMail(stores.mail(), notifier),
                new MsgToggle(stores.toggles(), notifier),
                new ReplyToggle(stores.replyRouting(), notifier),
                new Ignore(stores.ignores(), notifier),
                new Unignore(stores.ignores(), notifier),
                new ListIgnores(stores.ignores(), notifier),
                new SocialSpy(stores.socialSpy(), notifier),
                new HelpOp(
                        new BukkitStaffAudience(),
                        delivery,
                        mute,
                        notifier,
                        kernel.events(),
                        clock,
                        network,
                        presence,
                        kernel.scheduler()),
                kernel.playerLookup(),
                vanish,
                kernel.scheduler());
    }

    private static Stores stores(KernelPorts kernel, Persistence persistence, Bus bus) {
        CachedIgnoreStore cachedIgnores = MessagingStores.cachedIgnores(persistence);
        bus.registry().register(IgnoreSync.listener(cachedIgnores));
        bus.registry().registerPlayerCacheDrop(cachedIgnores::invalidateAll);
        IgnoreStore ignores = IgnoreSync.store(cachedIgnores, bus.publisher());
        Consumer<UUID> announce = PlayerSettingsSync.announcer(bus.publisher());
        PlayerSwitches switches = new PlayerSwitches(
                MessagingSwitches.NAMES,
                SettingsStores.switches(persistence),
                Clock.systemUTC(),
                kernel.scheduler(),
                kernel.log(),
                announce);
        MessagingSwitches named = new MessagingSwitches(switches);
        SharedSocialSpy socialSpy = new SharedSocialSpy(
                switches,
                MessagingStores.spyTargets(persistence),
                kernel.playerLookup(),
                kernel.permissions(),
                kernel.scheduler(),
                kernel.log(),
                announce);
        SharedConversations conversations = new SharedConversations(
                MessagingStores.replyPartners(persistence), kernel.scheduler(), kernel.log(), announce);
        HeldSettings held = HeldSettings.of(switches, socialSpy, conversations);
        PlayerSettingsSync.register(bus.registry(), held);
        return new Stores(
                MessagingStores.mail(persistence),
                ignores,
                conversations,
                named.messages(),
                named.replies(),
                socialSpy,
                switches,
                held);
    }

    public record Stores(
            MailRepository mail,
            IgnoreStore ignores,
            SharedConversations conversations,
            MessageToggleStore toggles,
            ReplyRoutingStore replyRouting,
            SharedSocialSpy socialSpy,
            PlayerSwitches switches,
            HeldSettings held) {}

    public record Wired(
            List<CommandRegistration> commands,
            List<Listener> listeners,
            MailExpirySweep expirySweep,
            Stores stores,
            MutableMutePolicy mutePolicy,
            MutableAfkStatus afkStatus,
            AtomicBoolean running,
            MessagingGuiViews guiViews,
            MessagingApiWrites apiWrites,
            PrivateMessageRoute privateMessages) {

        public Wired {
            commands = List.copyOf(commands);
            listeners = List.copyOf(listeners);
            Objects.requireNonNull(expirySweep, "expirySweep");
            Objects.requireNonNull(stores, "stores");
            Objects.requireNonNull(mutePolicy, "mutePolicy");
            Objects.requireNonNull(afkStatus, "afkStatus");
            Objects.requireNonNull(running, "running");
            Objects.requireNonNull(guiViews, "guiViews");
            Objects.requireNonNull(apiWrites, "apiWrites");
            Objects.requireNonNull(privateMessages, "privateMessages");
        }

        public void startBackgroundWork() {
            expirySweep.start();
        }

        public StoresMessagingPlaceholders placeholders() {
            return new StoresMessagingPlaceholders(
                    stores.mail(), stores.conversations(), stores.toggles(), stores.socialSpy(), stores.ignores());
        }

        public void stop() {
            running.set(false);
        }
    }
}
