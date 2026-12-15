package com.uxplima.uxmessentials.shared.domain;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeSet;

import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import com.uxplima.uxmessentials.shared.domain.message.MessageLine;
import com.uxplima.uxmessentials.shared.domain.message.SharedMessageKey;

public sealed interface NameMatch permits NameMatch.Found, NameMatch.Unknown, NameMatch.Ambiguous {

    Optional<PlayerRef> player();

    MessageLine miss(MessageKey unknown, Map<String, String> args);

    static NameMatch of(Optional<PlayerRef> player) {
        Objects.requireNonNull(player, "player");
        return player.<NameMatch>map(Found::new).orElse(Unknown.INSTANCE);
    }

    static NameMatch found(PlayerRef player) {
        return new Found(player);
    }

    static NameMatch unknown() {
        return Unknown.INSTANCE;
    }

    static NameMatch ambiguous(String typed, Collection<PlayerRef> variants) {
        return new Ambiguous(typed, List.copyOf(variants));
    }

    record Found(PlayerRef ref) implements NameMatch {

        public Found {
            Objects.requireNonNull(ref, "ref");
        }

        @Override
        public Optional<PlayerRef> player() {
            return Optional.of(ref);
        }

        @Override
        public MessageLine miss(MessageKey unknown, Map<String, String> args) {
            return new MessageLine(unknown, args);
        }
    }

    record Unknown() implements NameMatch {

        private static final Unknown INSTANCE = new Unknown();

        @Override
        public Optional<PlayerRef> player() {
            return Optional.empty();
        }

        @Override
        public MessageLine miss(MessageKey unknown, Map<String, String> args) {
            return new MessageLine(unknown, args);
        }
    }

    record Ambiguous(String typed, List<PlayerRef> variants) implements NameMatch {

        public Ambiguous {
            Objects.requireNonNull(typed, "typed");
            variants = List.copyOf(variants);
            if (variants.size() < 2) {
                throw new IllegalArgumentException("an ambiguous name needs two accounts or more: " + variants);
            }
        }

        @Override
        public Optional<PlayerRef> player() {
            return Optional.empty();
        }

        @Override
        public MessageLine miss(MessageKey unknown, Map<String, String> args) {
            return new MessageLine(
                    SharedMessageKey.COMMAND_AMBIGUOUS_PLAYER, Map.of("player", typed, "matches", spellings()));
        }

        public String spellings() {
            TreeSet<String> names = new TreeSet<>(Comparator.<String>naturalOrder());
            for (PlayerRef variant : variants) {
                names.add(variant.name());
            }
            return String.join(", ", names);
        }
    }
}
