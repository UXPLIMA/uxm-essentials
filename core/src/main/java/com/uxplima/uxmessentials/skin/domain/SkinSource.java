package com.uxplima.uxmessentials.skin.domain;

import java.util.Objects;

import org.jspecify.annotations.NullMarked;

@NullMarked
public sealed interface SkinSource {

    String value();

    record ByName(String username) implements SkinSource {

        public ByName {
            require(username, "username");
        }

        @Override
        public String value() {
            return username;
        }
    }

    record ByUrl(String url) implements SkinSource {

        public ByUrl {
            require(url, "url");
        }

        @Override
        public String value() {
            return url;
        }
    }

    record ByFile(String fileName) implements SkinSource {

        public ByFile {
            require(fileName, "fileName");
        }

        @Override
        public String value() {
            return fileName;
        }
    }

    record Bedrock(String xuid) implements SkinSource {

        public Bedrock {
            require(xuid, "xuid");
        }

        @Override
        public String value() {
            return xuid;
        }
    }

    record Fallback(String name) implements SkinSource {

        public Fallback {
            require(name, "name");
        }

        @Override
        public String value() {
            return name;
        }
    }

    private static void require(String value, String field) {
        Objects.requireNonNull(value, field);
        if (value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
    }
}
