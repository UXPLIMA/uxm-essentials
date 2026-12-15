package com.uxplima.uxmessentials.migration.convert.essentialsx.parse;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Path;

import org.jspecify.annotations.NullMarked;
import org.spongepowered.configurate.CommentedConfigurationNode;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.yaml.YamlConfigurationLoader;

@NullMarked
public final class YamlSource {

    private YamlSource() {}

    public static ConfigurationNode load(Path file) throws IOException {
        YamlConfigurationLoader loader =
                YamlConfigurationLoader.builder().path(file).build();
        return loader.load();
    }

    public static ConfigurationNode load(Reader reader) throws IOException {
        YamlConfigurationLoader loader = YamlConfigurationLoader.builder()
                .source(() -> bufferedOf(reader))
                .build();
        return loader.load();
    }

    private static java.io.BufferedReader bufferedOf(Reader reader) {
        return reader instanceof java.io.BufferedReader buffered ? buffered : new java.io.BufferedReader(reader);
    }

    public static ConfigurationNode empty() {
        return CommentedConfigurationNode.root();
    }
}
