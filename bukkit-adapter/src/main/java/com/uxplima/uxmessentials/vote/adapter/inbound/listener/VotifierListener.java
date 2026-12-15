package com.uxplima.uxmessentials.vote.adapter.inbound.listener;

import java.lang.reflect.Method;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.Bukkit;
import org.bukkit.event.Event;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.vote.adapter.VoteServices;
import com.uxplima.uxmessentials.vote.application.ReceiveNamedVote;
import com.uxplima.uxmessentials.vote.domain.VoterNameRules;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class VotifierListener implements Listener {

    private static final String VOTIFIER_PLUGIN = "Votifier";
    private static final String EVENT_CLASS = "com.vexsoftware.votifier.model.VotifierEvent";

    private final Plugin plugin;
    private final VoteServices services;
    private final ReceiveNamedVote receive;
    private final VoterNameRules nameRules;
    private final Logger log;

    public VotifierListener(
            Plugin plugin, VoteServices services, ReceiveNamedVote receive, VoterNameRules nameRules, Logger log) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.services = Objects.requireNonNull(services, "services");
        this.receive = Objects.requireNonNull(receive, "receive");
        this.nameRules = Objects.requireNonNull(nameRules, "nameRules");
        this.log = Objects.requireNonNull(log, "log");
    }

    public void registerIfPresent() {
        if (Bukkit.getPluginManager().getPlugin(VOTIFIER_PLUGIN) == null) {
            log.info("event=vote_listener_dormant reason=votifier_absent");
            return;
        }
        Optional<Class<? extends Event>> eventClass = loadEventClass();
        if (eventClass.isEmpty()) {
            return;
        }
        Bukkit.getPluginManager()
                .registerEvent(eventClass.get(), this, EventPriority.NORMAL, this::onVotifierEvent, plugin);
        log.info("event=vote_listener_active");
    }

    public void unregister() {
        HandlerList.unregisterAll(this);
    }

    private void onVotifierEvent(Listener ignored, Event event) {
        readRaw(event).ifPresent(raw -> services.scheduler().async(() -> resolveAndHandle(raw)));
    }

    private void resolveAndHandle(RawVote raw) {
        handleRaw(raw.service(), raw.username());
    }

    void handleRaw(String service, String username) {
        if (!nameRules.isValid(username)) {
            log.warn("event=vote_rejected reason=invalid_name name={} service={}", username, service);
            return;
        }
        if (receive.receive(username, service, Instant.now()) == ReceiveNamedVote.Outcome.PARKED) {
            log.debug("event=vote_parked name={} service={}", username, service);
        }
    }

    private Optional<RawVote> readRaw(Event event) {
        try {
            Object voteObject = event.getClass().getMethod("getVote").invoke(event);
            String service = invokeString(voteObject, "getServiceName");
            String username = invokeString(voteObject, "getUsername");
            return Optional.of(new RawVote(service, username));
        } catch (ReflectiveOperationException failure) {
            log.warn("event=vote_read_failed error={}", String.valueOf(failure.getMessage()));
            return Optional.empty();
        }
    }

    private Optional<Class<? extends Event>> loadEventClass() {
        try {
            Class<?> loaded = Class.forName(EVENT_CLASS);
            return Optional.of(loaded.asSubclass(Event.class));
        } catch (ClassNotFoundException | ClassCastException failure) {
            log.warn("event=vote_event_class_missing name={}", EVENT_CLASS);
            return Optional.empty();
        }
    }

    private static String invokeString(Object target, String getter) throws ReflectiveOperationException {
        Method method = target.getClass().getMethod(getter);
        return String.valueOf(method.invoke(target));
    }

    private record RawVote(String service, String username) {}
}
