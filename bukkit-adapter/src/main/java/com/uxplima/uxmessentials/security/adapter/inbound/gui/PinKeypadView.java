package com.uxplima.uxmessentials.security.adapter.inbound.gui;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Predicate;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.security.adapter.PinEntryPrompt;
import com.uxplima.uxmessentials.security.adapter.SecureEntryInput;
import com.uxplima.uxmessentials.security.adapter.VerificationFeedback;
import com.uxplima.uxmessentials.security.domain.SecurityMessageKey;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.MenuText;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.EngineLog;
import com.uxplima.uxmessentials.shared.adapter.outbound.LivePlayers;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.menu.spec.MenuSpecs;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class PinKeypadView {

    public static final String SPEC_ID = "pin-keypad";

    public static final String CREATE_SPEC_ID = "pin-create";

    public static boolean isKeypadSpec(String specId) {
        return SPEC_ID.equals(specId) || CREATE_SPEC_ID.equals(specId);
    }

    private static final String SPEC_RESOURCE = "modules/security/gui/pin-keypad.conf";

    private static final String CREATE_SPEC_RESOURCE = "modules/security/gui/pin-create.conf";

    private static final int ROWS = 4;

    private static final int MAX_ENTRY = 12;

    private static final Duration QUICK_CLOSE = Duration.ofSeconds(1);

    private static final Duration FIRST_BACKOFF = Duration.ofMillis(500);

    private static final Duration MAX_BACKOFF = Duration.ofSeconds(4);

    private static final int STREAK_WORTH_LOGGING = 3;

    private final Menus menus;
    private final PinEntryPrompt typed;
    private final Predicate<UUID> frozen;
    private final Predicate<UUID> wanted;
    private final Messages messages;
    private final VerificationFeedback feedback;
    private final Scheduler scheduler;
    private final Logger log;

    private final Map<UUID, Tracked> open = new ConcurrentHashMap<>();

    private final Set<UUID> suppressReopen = ConcurrentHashMap.newKeySet();

    private final Map<UUID, Integer> inFlight = new ConcurrentHashMap<>();

    private final Map<UUID, Long> typing = new ConcurrentHashMap<>();

    private final AtomicLong promptTokens = new AtomicLong();

    private final Map<UUID, Long> askedAt = new ConcurrentHashMap<>();

    private final Map<UUID, Integer> quickCloses = new ConcurrentHashMap<>();

    private final AtomicBoolean backoffLogged = new AtomicBoolean();

    private volatile @Nullable KeypadActions actions;

    public PinKeypadView(
            Menus menus,
            PinEntryPrompt typed,
            Predicate<UUID> frozen,
            Predicate<UUID> wanted,
            Messages messages,
            VerificationFeedback feedback,
            Scheduler scheduler,
            Logger log) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.typed = Objects.requireNonNull(typed, "typed");
        this.frozen = Objects.requireNonNull(frozen, "frozen");
        this.wanted = Objects.requireNonNull(wanted, "wanted");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.feedback = Objects.requireNonNull(feedback, "feedback");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.log = Objects.requireNonNull(log, "log");
    }

    public void register(MenuBindings bindings, KeypadActions actions, Path dataFolder, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(actions, "actions");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(log, "log");
        this.actions = actions;
        MenuText.markup(bindings, "security_keypad_entry", this::entryDisplay);
        for (int value = 0; value <= 9; value++) {
            int digit = value;
            MenuText.markup(bindings, "security_keypad_digit_" + digit, ctx -> digitLabel(ctx, digit));
            bindings.action("security:pin-" + digit, ctx -> pressDigit(ctx, digit));
        }
        bindings.action("security:pin-clear", this::pressClear);
        bindings.action("security:pin-submit", ctx -> pressSubmit(ctx, actions));
        bindings.action("security:pin-totp", ctx -> pressTotp(ctx, actions));
        bindings.condition("security:totp-enabled", (ctx, args) -> totpEnabled(ctx));
        menus.registerSpec(SPEC_ID, MenuSpecs.loadOrBundled(SPEC_RESOURCE, dataFolder, ROWS, EngineLog.of(log)));
        menus.registerSpec(
                CREATE_SPEC_ID, MenuSpecs.loadOrBundled(CREATE_SPEC_RESOURCE, dataFolder, ROWS, EngineLog.of(log)));
    }

    public void open(Player player, PlayerRef viewer, boolean totpEnabled) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(viewer, "viewer");
        show(viewer, totpEnabled);
    }

    public void openCreate(Player player, PlayerRef viewer) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(viewer, "viewer");
        openCreate(player, viewer, false);
    }

    private void openCreate(Player player, PlayerRef viewer, boolean confirming) {
        if (typed.typesEntry(player)) {
            askTyped(player, new Tracked(viewer, false, true, confirming, true));
            return;
        }
        open.put(viewer.uuid(), new Tracked(viewer, false, true, false, false));
        markOpening(viewer.uuid());
        menus.open(player, CREATE_SPEC_ID, new PinSession(viewer, false));
    }

    public void ensureCreateOpen(Player player, PlayerRef viewer, boolean confirming) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(viewer, "viewer");
        UUID id = viewer.uuid();
        if (typed.typesEntry(player)) {
            askTyped(player, new Tracked(viewer, false, true, confirming, true));
            return;
        }
        if (inFlight.containsKey(id)
                || menus.currentMenu(id)
                        .filter(info -> CREATE_SPEC_ID.equals(info.specId()))
                        .isPresent()) {
            return;
        }
        openCreate(player, viewer, false);
    }

    public void retry(Player player, PlayerRef viewer) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(viewer, "viewer");
        Tracked tracked = open.get(viewer.uuid());
        if (tracked != null && tracked.typed()) {
            askTyped(player, tracked);
        }
    }

    public void closeFor(PlayerRef viewer) {
        Objects.requireNonNull(viewer, "viewer");
        UUID id = viewer.uuid();
        Tracked tracked = open.get(id);
        if (tracked != null && tracked.typed()) {
            boolean asking = typing.remove(id) != null;
            forget(id);
            if (asking) {
                scheduler.onEntity(viewer, () -> closeLive(id));
            }
            return;
        }
        suppressReopen.add(id);
        scheduler.onEntity(viewer, () -> closeLive(id));
    }

    public boolean isEntering(UUID viewer) {
        Objects.requireNonNull(viewer, "viewer");
        return open.containsKey(viewer) && wanted.test(viewer);
    }

    public void closeIfAsking(PlayerRef viewer) {
        if (open.containsKey(Objects.requireNonNull(viewer, "viewer").uuid())) {
            closeFor(viewer);
        }
    }

    public void closeAll() {
        for (Tracked tracked : List.copyOf(open.values())) {
            closeFor(tracked.viewer());
        }
        open.clear();
        suppressReopen.clear();
        inFlight.clear();
        typing.clear();
        askedAt.clear();
        quickCloses.clear();
    }

    public void suppressNextClose(PlayerRef viewer) {
        suppressReopen.add(Objects.requireNonNull(viewer, "viewer").uuid());
    }

    boolean consumeSuppress(UUID viewer) {
        return suppressReopen.remove(viewer);
    }

    void reopen(UUID viewer) {
        Tracked tracked = open.get(viewer);
        if (tracked == null) {
            return;
        }
        Player live = Bukkit.getPlayer(viewer);
        if (tracked.typed() && live != null) {
            askTyped(live, tracked);
            return;
        }
        if (tracked.creating() && live != null) {
            openCreate(live, tracked.viewer(), false);
            return;
        }
        show(tracked.viewer(), tracked.totpEnabled());
    }

    void closed(UUID viewer) {
        if (consumeSuppress(viewer)) {
            forget(viewer);
            return;
        }
        if (frozen.test(viewer)) {
            reopen(viewer);
        } else {
            forget(viewer);
        }
    }

    boolean hasOpenInFlight(UUID viewer) {
        return inFlight.containsKey(viewer);
    }

    void openLanded(UUID viewer) {
        inFlight.computeIfPresent(viewer, (id, count) -> count <= 1 ? null : count - 1);
    }

    void forget(UUID viewer) {
        open.remove(viewer);
        inFlight.remove(viewer);
        typing.remove(viewer);
        askedAt.remove(viewer);
        quickCloses.remove(viewer);
    }

    private void show(PlayerRef viewer, boolean totpEnabled) {
        Player live = LivePlayers.of(viewer).orElse(null);
        if (live != null && typed.typesEntry(live)) {
            askTyped(live, new Tracked(viewer, totpEnabled, false, false, true));
            return;
        }
        open.put(viewer.uuid(), new Tracked(viewer, totpEnabled, false, false, false));
        markOpening(viewer.uuid());
        if (live != null) {
            menus.open(live, SPEC_ID, new PinSession(viewer, totpEnabled));
        }
    }

    private void askTyped(Player player, Tracked tracked) {
        UUID id = tracked.viewer().uuid();
        Tracked previous = open.put(id, tracked);
        Long showing = typing.get(id);
        if (showing != null) {
            if (previous != null && stepOf(previous) == stepOf(tracked)) {
                return;
            }
            typing.remove(id, showing);
        }
        long token = promptTokens.incrementAndGet();
        typing.put(id, token);
        askedAt.put(id, System.nanoTime());
        typed.prompt(
                player,
                tracked.viewer(),
                stepOf(tracked),
                entered -> typedSubmitted(player, tracked.viewer(), token, entered),
                () -> typedClosed(id, token),
                () -> Long.valueOf(token).equals(typing.get(id)));
    }

    private void typedSubmitted(Player player, PlayerRef viewer, long token, String entered) {
        KeypadActions target = actions;
        if (!typing.remove(viewer.uuid(), token) || target == null) {
            return;
        }
        askedAt.remove(viewer.uuid());
        quickCloses.remove(viewer.uuid());
        target.submit(player, viewer, SecureEntryInput.normalise(entered));
    }

    private static PinEntryPrompt.Step stepOf(Tracked tracked) {
        if (!tracked.creating()) {
            return PinEntryPrompt.Step.VERIFY;
        }
        return tracked.confirming() ? PinEntryPrompt.Step.CONFIRM : PinEntryPrompt.Step.CREATE;
    }

    private void typedClosed(UUID viewer, long token) {
        if (!typing.remove(viewer, token)) {
            return;
        }
        Long asked = askedAt.remove(viewer);
        boolean quick = asked != null && System.nanoTime() - asked < QUICK_CLOSE.toNanos();
        Tracked tracked = open.get(viewer);
        if (!quick || tracked == null || suppressReopen.contains(viewer) || !frozen.test(viewer)) {
            quickCloses.remove(viewer);
            closed(viewer);
            return;
        }
        int streak = quickCloses.merge(viewer, 1, Integer::sum);
        Duration delay = backoff(streak);
        if (streak >= STREAK_WORTH_LOGGING && backoffLogged.compareAndSet(false, true)) {
            log.warn(
                    "event=security_pin_prompt_backoff player={} closes_in_a_row={} delay_ms={} hint=check the input"
                            + " mode of security.verify-pin and security.create-pin in text-input.conf",
                    tracked.viewer().name(),
                    streak,
                    delay.toMillis());
        }
        scheduler.laterEntity(tracked.viewer(), delay, () -> {
            if (frozen.test(viewer)) {
                reopen(viewer);
            }
        });
    }

    private static Duration backoff(int streak) {
        Duration delay = FIRST_BACKOFF.multipliedBy(1L << Math.min(streak - 1, 8));
        return delay.compareTo(MAX_BACKOFF) > 0 ? MAX_BACKOFF : delay;
    }

    private void markOpening(UUID viewer) {
        inFlight.merge(viewer, 1, Integer::sum);
    }

    private void closeLive(UUID viewer) {
        Player live = Bukkit.getPlayer(viewer);
        if (live != null && live.isOnline()) {
            live.closeInventory();
        }
    }

    private String entryDisplay(MenuContext ctx) {
        PinSession session = sessionOf(ctx);
        int length = session == null ? 0 : session.length();
        return messages.resolve(
                BukkitRefs.toRef(ctx.viewer()),
                SecurityMessageKey.SECURITY_VERIFY_KEYPAD_ENTRY,
                Map.of("entry", mask(length)));
    }

    private String digitLabel(MenuContext ctx, int digit) {
        return messages.resolve(
                BukkitRefs.toRef(ctx.viewer()),
                SecurityMessageKey.SECURITY_VERIFY_KEYPAD_DIGIT,
                Map.of("digit", Integer.toString(digit)));
    }

    private void pressDigit(MenuActionContext ctx, int digit) {
        PinSession session = ctx.subject(PinSession.class);
        session.append(Character.forDigit(digit, 10), MAX_ENTRY);
        ctx.control().refresh();
        feedback.keyPress(BukkitRefs.toRef(ctx.viewer()));
    }

    private void pressClear(MenuActionContext ctx) {
        ctx.subject(PinSession.class).reset();
        ctx.control().refresh();
    }

    private void pressSubmit(MenuActionContext ctx, KeypadActions actions) {
        String entered = ctx.subject(PinSession.class).consume();
        ctx.control().refresh();
        actions.submit(ctx.player(), BukkitRefs.toRef(ctx.viewer()), entered);
    }

    private void pressTotp(MenuActionContext ctx, KeypadActions actions) {
        actions.requestTotp(ctx.player(), BukkitRefs.toRef(ctx.viewer()));
    }

    private boolean totpEnabled(MenuContext ctx) {
        PinSession session = sessionOf(ctx);
        return session != null && session.totpEnabled();
    }

    private static @Nullable PinSession sessionOf(MenuContext ctx) {
        return ctx.subjectRaw()
                .filter(PinSession.class::isInstance)
                .map(PinSession.class::cast)
                .orElse(null);
    }

    private static String mask(int length) {
        return "*".repeat(Math.max(0, length));
    }

    private record Tracked(
            PlayerRef viewer, boolean totpEnabled, boolean creating, boolean confirming, boolean typed) {}

    static final class PinSession {

        private final PlayerRef viewer;
        private final boolean totpEnabled;
        private final StringBuilder entry = new StringBuilder();

        PinSession(PlayerRef viewer, boolean totpEnabled) {
            this.viewer = Objects.requireNonNull(viewer, "viewer");
            this.totpEnabled = totpEnabled;
        }

        PlayerRef viewer() {
            return viewer;
        }

        boolean totpEnabled() {
            return totpEnabled;
        }

        int length() {
            return entry.length();
        }

        void append(char digit, int max) {
            if (entry.length() < max) {
                entry.append(digit);
            }
        }

        void reset() {
            entry.setLength(0);
        }

        String consume() {
            String entered = entry.toString();
            entry.setLength(0);
            return entered;
        }
    }
}
