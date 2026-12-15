package com.uxplima.uxmessentials.warps.adapter.inbound.gui;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import com.uxplima.uxmessentials.playerwarps.application.port.PlayerWarpRepository;
import com.uxplima.uxmessentials.playerwarps.domain.IconSpec;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarp;
import com.uxplima.uxmessentials.playerwarps.domain.WarpEffects;
import com.uxplima.uxmessentials.playerwarps.domain.WarpTimingOverrides;
import com.uxplima.uxmessentials.warps.application.port.WarpRepository;
import com.uxplima.uxmessentials.warps.domain.Warp;
import com.uxplima.uxmessentials.warps.domain.WelcomeMessage;
import org.jspecify.annotations.NullMarked;

@NullMarked
interface EditableWarp {

    boolean isLocked();

    List<WelcomeMessage> welcomeMessages();

    void setIconMaterial(Optional<String> material);

    void setLocked(boolean locked);

    void setPassword(Optional<String> password);

    void clearSounds();

    void clearParticles();

    void setWarmupOverride(Optional<Double> seconds);

    void setCooldownOverride(Optional<Double> seconds);

    void setDepartureSound(Optional<String> sound);

    void setArrivalSound(Optional<String> sound);

    void setDepartureParticle(Optional<String> particle);

    void setArrivalParticle(Optional<String> particle);

    void setWelcomeMessages(List<WelcomeMessage> messages);

    static EditableWarp ofServer(Warp warp, WarpRepository repository) {
        return new EditableWarp() {
            private Warp current = warp;

            @Override
            public boolean isLocked() {
                return current.isLocked();
            }

            @Override
            public List<WelcomeMessage> welcomeMessages() {
                return current.welcomeMessages();
            }

            @Override
            public void setIconMaterial(Optional<String> material) {
                save(current.withIconMaterial(material));
            }

            @Override
            public void setLocked(boolean locked) {
                save(current.withLocked(locked));
            }

            @Override
            public void setPassword(Optional<String> password) {
                save(current.withPassword(password));
            }

            @Override
            public void clearSounds() {
                save(current.withDepartureSound(Optional.empty()).withArrivalSound(Optional.empty()));
            }

            @Override
            public void clearParticles() {
                save(current.withDepartureParticle(Optional.empty()).withArrivalParticle(Optional.empty()));
            }

            @Override
            public void setWarmupOverride(Optional<Double> seconds) {
                save(current.withWarmupOverride(seconds));
            }

            @Override
            public void setCooldownOverride(Optional<Double> seconds) {
                save(current.withCooldownOverride(seconds));
            }

            @Override
            public void setDepartureSound(Optional<String> sound) {
                save(current.withDepartureSound(sound));
            }

            @Override
            public void setArrivalSound(Optional<String> sound) {
                save(current.withArrivalSound(sound));
            }

            @Override
            public void setDepartureParticle(Optional<String> particle) {
                save(current.withDepartureParticle(particle));
            }

            @Override
            public void setArrivalParticle(Optional<String> particle) {
                save(current.withArrivalParticle(particle));
            }

            @Override
            public void setWelcomeMessages(List<WelcomeMessage> messages) {
                save(current.withWelcomeMessages(messages));
            }

            private void save(Warp updated) {
                current = updated;
                repository.save(updated);
            }
        };
    }

    static EditableWarp ofPlayer(PlayerWarp warp, PlayerWarpRepository repository) {
        return new EditableWarp() {
            private PlayerWarp current = warp;

            @Override
            public boolean isLocked() {
                return false;
            }

            @Override
            public List<WelcomeMessage> welcomeMessages() {
                return List.of();
            }

            @Override
            public void setIconMaterial(Optional<String> material) {
                save(current.withIcon(material.map(IconSpec::of), Instant.now()));
            }

            @Override
            public void setLocked(boolean locked) {}

            @Override
            public void setPassword(Optional<String> password) {}

            @Override
            public void clearSounds() {
                WarpEffects e = current.effects();
                save(current.withEffects(
                        new WarpEffects(Optional.empty(), Optional.empty(), e.departureParticle(), e.arrivalParticle()),
                        Instant.now()));
            }

            @Override
            public void clearParticles() {
                WarpEffects e = current.effects();
                save(current.withEffects(
                        new WarpEffects(e.departureSound(), e.arrivalSound(), Optional.empty(), Optional.empty()),
                        Instant.now()));
            }

            @Override
            public void setWarmupOverride(Optional<Double> seconds) {
                save(current.withTiming(
                        new WarpTimingOverrides(seconds, current.timing().cooldownSeconds()), Instant.now()));
            }

            @Override
            public void setCooldownOverride(Optional<Double> seconds) {
                save(current.withTiming(
                        new WarpTimingOverrides(current.timing().warmupSeconds(), seconds), Instant.now()));
            }

            @Override
            public void setDepartureSound(Optional<String> sound) {
                WarpEffects e = current.effects();
                save(current.withEffects(
                        new WarpEffects(sound, e.arrivalSound(), e.departureParticle(), e.arrivalParticle()),
                        Instant.now()));
            }

            @Override
            public void setArrivalSound(Optional<String> sound) {
                WarpEffects e = current.effects();
                save(current.withEffects(
                        new WarpEffects(e.departureSound(), sound, e.departureParticle(), e.arrivalParticle()),
                        Instant.now()));
            }

            @Override
            public void setDepartureParticle(Optional<String> particle) {
                WarpEffects e = current.effects();
                save(current.withEffects(
                        new WarpEffects(e.departureSound(), e.arrivalSound(), particle, e.arrivalParticle()),
                        Instant.now()));
            }

            @Override
            public void setArrivalParticle(Optional<String> particle) {
                WarpEffects e = current.effects();
                save(current.withEffects(
                        new WarpEffects(e.departureSound(), e.arrivalSound(), e.departureParticle(), particle),
                        Instant.now()));
            }

            @Override
            public void setWelcomeMessages(List<WelcomeMessage> messages) {}

            private void save(PlayerWarp updated) {
                current = updated;
                repository.save(updated);
            }
        };
    }
}
