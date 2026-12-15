package com.uxplima.uxmessentials.api.view;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

public sealed interface UxmPlayerMatch permits UxmPlayerMatch.Found, UxmPlayerMatch.Unknown, UxmPlayerMatch.Ambiguous {

    Optional<UxmPlayer> player();

    List<UxmPlayer> candidates();

    record Found(UxmPlayer account) implements UxmPlayerMatch {

        public Found {
            Objects.requireNonNull(account, "account");
        }

        @Override
        public Optional<UxmPlayer> player() {
            return Optional.of(account);
        }

        @Override
        public List<UxmPlayer> candidates() {
            return List.of(account);
        }
    }

    record Unknown() implements UxmPlayerMatch {

        @Override
        public Optional<UxmPlayer> player() {
            return Optional.empty();
        }

        @Override
        public List<UxmPlayer> candidates() {
            return List.of();
        }
    }

    record Ambiguous(String name, List<UxmPlayer> candidates) implements UxmPlayerMatch {

        public Ambiguous {
            Objects.requireNonNull(name, "name");
            candidates = List.copyOf(candidates);
            if (candidates.size() < 2) {
                throw new IllegalArgumentException("an ambiguous name needs two accounts or more: " + candidates);
            }
        }

        @Override
        public Optional<UxmPlayer> player() {
            return Optional.empty();
        }
    }
}
