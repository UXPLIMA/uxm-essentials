package com.uxplima.uxmessentials.migration.convert.essentialsx.parse;

import java.io.IOException;
import java.io.Reader;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.spongepowered.configurate.ConfigurationNode;

@NullMarked
public final class WarpParser {

    public @Nullable EssXWarp parse(java.nio.file.Path file) throws IOException {
        String name = stem(file.getFileName().toString());
        return parse(name, YamlSource.load(file));
    }

    public @Nullable EssXWarp parse(String name, Reader reader) throws IOException {
        return parse(name, YamlSource.load(reader));
    }

    private @Nullable EssXWarp parse(String name, ConfigurationNode root) {
        EssXLocation location = LocationNodes.read(root);
        return location == null ? null : new EssXWarp(name, location);
    }

    private static String stem(String fileName) {
        return fileName.endsWith(".yml") ? fileName.substring(0, fileName.length() - 4) : fileName;
    }
}
