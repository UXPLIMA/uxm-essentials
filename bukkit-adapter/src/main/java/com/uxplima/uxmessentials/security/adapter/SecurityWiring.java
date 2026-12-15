package com.uxplima.uxmessentials.security.adapter;

import java.nio.file.Path;
import java.time.Clock;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;

import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import com.uxplima.uxmessentials.persistence.security.TrustStores;
import com.uxplima.uxmessentials.persistence.security.TwoFactorRepositories;
import com.uxplima.uxmessentials.security.adapter.inbound.command.ClientInfoCommand;
import com.uxplima.uxmessentials.security.adapter.inbound.command.IpAltsCommand;
import com.uxplima.uxmessentials.security.adapter.inbound.command.PinCommand;
import com.uxplima.uxmessentials.security.adapter.inbound.command.SecurityCommand;
import com.uxplima.uxmessentials.security.adapter.inbound.command.TwoFactorCommand;
import com.uxplima.uxmessentials.security.adapter.inbound.gui.PinKeypadView;
import com.uxplima.uxmessentials.security.adapter.inbound.gui.PinKeypadWindowListener;
import com.uxplima.uxmessentials.security.adapter.inbound.listener.PinEntryChatGuard;
import com.uxplima.uxmessentials.security.adapter.inbound.listener.ReauthCommandListener;
import com.uxplima.uxmessentials.security.adapter.inbound.listener.SecurityGuardListener;
import com.uxplima.uxmessentials.security.adapter.inbound.listener.SecurityJoinListener;
import com.uxplima.uxmessentials.security.adapter.inbound.listener.VerificationFreezeListener;
import com.uxplima.uxmessentials.security.application.AttemptLimiter;
import com.uxplima.uxmessentials.security.application.BeginTotpEnrollment;
import com.uxplima.uxmessentials.security.application.ChangePin;
import com.uxplima.uxmessentials.security.application.ConfirmTotpEnrollment;
import com.uxplima.uxmessentials.security.application.DisableTotp;
import com.uxplima.uxmessentials.security.application.FindAlts;
import com.uxplima.uxmessentials.security.application.ForceReverification;
import com.uxplima.uxmessentials.security.application.PendingTotpEnrollments;
import com.uxplima.uxmessentials.security.application.RemovePin;
import com.uxplima.uxmessentials.security.application.ResetFactors;
import com.uxplima.uxmessentials.security.application.SecurityConfig;
import com.uxplima.uxmessentials.security.application.SessionCarry;
import com.uxplima.uxmessentials.security.application.SetPin;
import com.uxplima.uxmessentials.security.application.VerifyTwoFactor;
import com.uxplima.uxmessentials.security.application.port.LockoutBan;
import com.uxplima.uxmessentials.security.application.port.TrustStore;
import com.uxplima.uxmessentials.security.application.port.TwoFactorRepository;
import com.uxplima.uxmessentials.security.application.port.VerifiedSessions;
import com.uxplima.uxmessentials.security.domain.SecretGenerator;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.inbound.ip.IpHistoryRecorder;
import com.uxplima.uxmessentials.shared.adapter.outbound.action.ServerConnector;
import com.uxplima.uxmessentials.shared.adapter.outbound.bus.Bus;
import com.uxplima.uxmessentials.shared.adapter.outbound.bus.RemoteSyncListener;
import com.uxplima.uxmessentials.shared.adapter.outbound.bus.StaffActions;
import com.uxplima.uxmessentials.shared.application.RelayAddresses;
import com.uxplima.uxmessentials.shared.application.module.KernelPorts;
import com.uxplima.uxmessentials.shared.application.module.ModuleContext;
import com.uxplima.uxmessentials.shared.application.port.IpHistoryStore;
import com.uxplima.uxmessentials.shared.application.port.IpTokens;
import com.uxplima.uxmessentials.shared.application.port.NetworkPresence;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class SecurityWiring {

    private SecurityWiring() {}

    public static Wired wire(
            Plugin plugin,
            ModuleContext ctx,
            Persistence persistence,
            SecureEntryInput entryInput,
            Menus menus,
            MenuBindings menuBindings,
            LockoutBan lockoutBan,
            ServerConnector proxy,
            IpHistoryStore ipHistory,
            IpTokens ipTokens,
            IpHistoryRecorder recorder,
            RelayAddresses relays,
            Network network) {
        Objects.requireNonNull(plugin, "plugin");
        Objects.requireNonNull(ctx, "ctx");
        Objects.requireNonNull(persistence, "persistence");
        Objects.requireNonNull(entryInput, "entryInput");
        Objects.requireNonNull(menus, "menus");
        Objects.requireNonNull(menuBindings, "menuBindings");
        Objects.requireNonNull(lockoutBan, "lockoutBan");
        Objects.requireNonNull(proxy, "proxy");
        Objects.requireNonNull(ipHistory, "ipHistory");
        Objects.requireNonNull(ipTokens, "ipTokens");
        Objects.requireNonNull(recorder, "recorder");
        Objects.requireNonNull(relays, "relays");
        Objects.requireNonNull(network, "network");
        KernelPorts kernel = ctx.kernel();
        SecurityConfig config = SecurityConfig.from(ctx.config(), kernel.log());
        SecurityConfig.TwoFactorSettings twoFactor = config.twoFactor();
        Path keyFile = plugin.getDataFolder().toPath().resolve("modules/security/secret.key");
        TwoFactorRepository repository = TwoFactorRepositories.jooq(persistence, keyFile);
        PendingTotpEnrollments pending = new PendingTotpEnrollments();
        VerifiedSessions verifiedSessions = TrustStores.sessions(persistence);
        PlayerLane sessionLane = new PlayerLane(kernel.scheduler(), kernel.log());
        AttemptLimiter limiter = new AttemptLimiter(
                TrustStores.attempts(persistence),
                player -> sessionLane.run(
                        player, "security_session_revoke_failed", () -> verifiedSessions.revoke(player)),
                config.joinVerification().lockoutPolicy(),
                config.joinVerification().lockout());
        BeginTotpEnrollment begin = new BeginTotpEnrollment(new SecretGenerator(), pending, twoFactor.issuer());
        ConfirmTotpEnrollment confirm = new ConfirmTotpEnrollment(repository, pending, twoFactor.codeWindow());
        DisableTotp disable = new DisableTotp(repository, limiter, twoFactor.codeWindow());
        SetPin setPin = new SetPin(repository, twoFactor.pinPolicy());
        ChangePin changePin = new ChangePin(repository, limiter, twoFactor.pinPolicy());
        RemovePin removePin = new RemovePin(repository, limiter);
        Clock clock = Clock.systemUTC();

        ClientBrandRegistry brands = new ClientBrandRegistry();
        StaffActions staffActions = new StaffActions(network.bus().publisher());
        SecurityStaffNotifier staffNotifier = new SecurityStaffNotifier(
                plugin.getServer(),
                kernel.scheduler(),
                kernel.messages(),
                kernel.messageSink(),
                kernel.log(),
                staffActions);
        network.bus().registry().register(staffNotifier.listener());
        IpGuardController ipGuardController = new IpGuardController(
                ipHistory,
                config.ipGuard(),
                kernel.playerLookup(),
                staffNotifier,
                kernel.scheduler(),
                kernel.messages());
        recorder.observe(ipGuardController);
        ClientGuard clientGuard =
                new ClientGuard(brands, config.clientId(), staffNotifier, kernel.scheduler(), kernel.messages());
        FindAlts findAlts = new FindAlts(ipHistory);

        TrustStore trustStore = TrustStores.jooq(persistence);
        VerificationSessions sessions = new VerificationSessions();
        ReauthState reauthState = new ReauthState();
        ReauthSessions reauthSessions = new ReauthSessions();
        PinEnrolmentSessions enrolmentSessions = new PinEnrolmentSessions();
        VerificationFeedback feedback =
                new VerificationFeedback(config.feedback(), kernel.scheduler(), kernel.messages(), kernel.log());
        PinKeypadView keypad = new PinKeypadView(
                menus,
                new TextInputPinPrompt(entryInput),
                sessions::isPending,
                id -> sessions.isPending(id) || reauthSessions.isPending(id),
                kernel.messages(),
                feedback,
                kernel.scheduler(),
                kernel.log());
        FreezeGameMode freezeGameMode =
                new FreezeGameMode(plugin, config.joinVerification().spectator());
        FreezeTeleports ownTeleports = new FreezeTeleports();
        FreezeHoldingArea holdingArea = new FreezeHoldingArea(
                () -> FreezeHoldingArea.parse(config.joinVerification().holdingArea(), kernel.log())
                        .orElse(null),
                ownTeleports,
                kernel.log());
        VerifyTwoFactor verify = new VerifyTwoFactor(repository, twoFactor.codeWindow());
        ProofChecks checks = new ProofChecks(verify, limiter, kernel.log(), clock);
        TextInputTotpPrompt totpPrompt = new TextInputTotpPrompt(entryInput);
        AtomicReference<VerificationController> verification = new AtomicReference<>();
        PinEnrolmentController enrolment = new PinEnrolmentController(
                setPin,
                twoFactor.pinPolicy(),
                enrolmentSessions,
                sessions,
                keypad,
                feedback,
                freezeGameMode,
                kernel.scheduler(),
                kernel.messages(),
                kernel.messageSink(),
                ref -> {
                    VerificationController built = verification.get();
                    if (built != null) {
                        built.forceReverify(ref);
                    }
                });
        SessionCarry carry = new SessionCarry(
                verifiedSessions,
                network.enabled() ? config.joinVerification().switchGrace() : java.time.Duration.ZERO);
        String serverId = network.bus().publisher().serverId();
        ProxyArrivals arrivals = new ProxyArrivals(
                kernel.scheduler(),
                network.bus().registry().receipts(),
                serverId,
                network.proxyAnswering(),
                carry,
                kernel.log(),
                clock);
        network.bus().registry().register(arrivals);
        java.time.Instant started = clock.instant();
        if (carry.enabled()) {
            kernel.scheduler().async(() -> releaseAtStart(kernel, carry, serverId, started, 1));
        }
        VerificationController controller = new VerificationController(
                repository,
                checks,
                trustStore,
                sessions,
                limiter,
                reauthState,
                config.joinVerification(),
                keypad,
                totpPrompt,
                freezeGameMode,
                feedback,
                lockoutBan,
                enrolment,
                kernel.permissions(),
                holdingArea,
                proxy,
                ipTokens,
                relays,
                kernel.events(),
                carry,
                arrivals,
                serverId,
                network.presence(),
                sessionLane,
                kernel.scheduler(),
                kernel.messages(),
                kernel.messageSink(),
                kernel.log(),
                clock);
        verification.set(controller);
        ForceReverification forceReverification = new ForceReverification(repository, trustStore, verifiedSessions);
        ResetFactors resetFactors = new ResetFactors(repository, trustStore, verifiedSessions);
        NetworkVerification networkVerification =
                new NetworkVerification(controller, kernel.playerLookup(), network.presence(), staffActions);
        for (RemoteSyncListener listener : networkVerification.listeners()) {
            network.bus().registry().register(listener);
        }
        NetworkClientBrands clientBrands =
                new NetworkClientBrands(brands, network.presence(), staffActions, kernel.scheduler());
        for (RemoteSyncListener listener : clientBrands.listeners()) {
            network.bus().registry().register(listener);
        }

        List<CommandRegistration> commands = List.of(
                new TwoFactorCommand(
                        begin,
                        confirm,
                        disable,
                        repository,
                        twoFactor,
                        clock,
                        kernel.scheduler(),
                        kernel.messages(),
                        kernel.messageSink()),
                new PinCommand(
                        setPin,
                        changePin,
                        removePin,
                        repository,
                        twoFactor,
                        (player, viewer) -> controller.forceReverify(viewer),
                        clock,
                        kernel.scheduler(),
                        kernel.messages(),
                        kernel.messageSink()),
                new SecurityCommand(
                        repository,
                        forceReverification,
                        resetFactors,
                        networkVerification,
                        carry,
                        kernel.playerLookup(),
                        kernel.log(),
                        kernel.scheduler(),
                        kernel.messages(),
                        kernel.messageSink()),
                new IpAltsCommand(
                        findAlts, kernel.playerLookup(), kernel.scheduler(), kernel.messages(), kernel.messageSink()),
                new ClientInfoCommand(
                        clientBrands,
                        kernel.playerLookup(),
                        kernel.scheduler(),
                        kernel.messages(),
                        kernel.messageSink()));

        SecurityConfig.OpProtection opProtection = config.opProtection();
        ReauthController reauthController = new ReauthController(
                repository,
                checks,
                limiter,
                reauthState,
                reauthSessions,
                keypad,
                totpPrompt,
                kernel.scheduler(),
                kernel.messages(),
                kernel.messageSink(),
                clock);
        KeypadRouter router =
                new KeypadRouter(reauthSessions, enrolmentSessions, sessions, controller, reauthController, enrolment);
        keypad.register(menuBindings, router, plugin.getDataFolder().toPath(), kernel.log());
        LoginPluginHandoff handoff = new LoginPluginHandoff(plugin, kernel.log());
        if (config.joinVerification().waitForLoginPlugin() && handoff.hook(controller::onAuthenticated)) {
            controller.deferToLoginPlugin();
        }
        List<Listener> listeners = List.of(
                new SecurityJoinListener(controller),
                new VerificationFreezeListener(
                        sessions,
                        config.joinVerification()::restricts,
                        ownTeleports,
                        player -> menus.menuIdOf(player.getOpenInventory().getTopInventory())
                                .isPresent(),
                        kernel.messages(),
                        kernel.messageSink()),
                new PinKeypadWindowListener(menus, keypad),
                new PinEntryChatGuard(
                        id -> sessions.isPending(id) || keypad.isEntering(id), kernel.messages(), kernel.messageSink()),
                new ReauthCommandListener(
                        opProtection.enabled(), opProtection.policy(), reauthState, reauthController, clock),
                new SecurityGuardListener(clientGuard, brands));
        return new Wired(
                commands,
                listeners,
                pending,
                sessions,
                limiter,
                keypad,
                reauthSessions,
                enrolmentSessions,
                reauthState,
                brands,
                ownTeleports,
                holdingArea,
                handoff,
                repository,
                forceReverification,
                clock);
    }

    public record Network(boolean enabled, Bus bus, NetworkPresence presence, BooleanSupplier proxyAnswering) {

        public Network {
            Objects.requireNonNull(bus, "bus");
            Objects.requireNonNull(presence, "presence");
            Objects.requireNonNull(proxyAnswering, "proxyAnswering");
        }
    }

    public record Wired(
            List<CommandRegistration> commands,
            List<Listener> listeners,
            PendingTotpEnrollments pending,
            VerificationSessions sessions,
            AttemptLimiter limiter,
            PinKeypadView keypad,
            ReauthSessions reauthSessions,
            PinEnrolmentSessions enrolmentSessions,
            ReauthState reauthState,
            ClientBrandRegistry brands,
            FreezeTeleports ownTeleports,
            FreezeHoldingArea holdingArea,
            LoginPluginHandoff handoff,
            TwoFactorRepository repository,
            ForceReverification forceReverification,
            Clock clock) {

        public Wired {
            commands = List.copyOf(commands);
            listeners = List.copyOf(listeners);
            Objects.requireNonNull(pending, "pending");
            Objects.requireNonNull(sessions, "sessions");
            Objects.requireNonNull(limiter, "limiter");
            Objects.requireNonNull(keypad, "keypad");
            Objects.requireNonNull(reauthSessions, "reauthSessions");
            Objects.requireNonNull(enrolmentSessions, "enrolmentSessions");
            Objects.requireNonNull(reauthState, "reauthState");
            Objects.requireNonNull(brands, "brands");
            Objects.requireNonNull(ownTeleports, "ownTeleports");
            Objects.requireNonNull(holdingArea, "holdingArea");
            Objects.requireNonNull(handoff, "handoff");
            Objects.requireNonNull(repository, "repository");
            Objects.requireNonNull(forceReverification, "forceReverification");
            Objects.requireNonNull(clock, "clock");
        }

        public void stop() {
            pending.clearAll();
            keypad.closeAll();
            sessions.clearAll();
            limiter.forgetKnown();
            reauthSessions.clearAll();
            enrolmentSessions.clearAll();
            reauthState.clearAll();
            brands.clearAll();
            ownTeleports.clearAll();
            holdingArea.clearAll();
            handoff.unhook();
        }
    }

    private static final int START_RELEASE_TRIES = 4;

    private static void releaseAtStart(
            KernelPorts kernel, SessionCarry carry, String serverId, java.time.Instant started, int attempt) {
        try {
            carry.started(serverId, started);
        } catch (RuntimeException failure) {
            if (attempt >= START_RELEASE_TRIES) {
                kernel.log().error("event=security_session_start_failed server=" + serverId, failure);
                return;
            }
            kernel.scheduler()
                    .asyncAfter(
                            java.time.Duration.ofSeconds(5L << (attempt - 1)),
                            () -> releaseAtStart(kernel, carry, serverId, started, attempt + 1));
        }
    }
}
