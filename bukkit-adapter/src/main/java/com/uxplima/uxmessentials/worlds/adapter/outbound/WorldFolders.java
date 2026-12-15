package com.uxplima.uxmessentials.worlds.adapter.outbound;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Stream;

import org.bukkit.NamespacedKey;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.WorldCreator;

import com.uxplima.uxmessentials.worlds.domain.DimensionKey;
import com.uxplima.uxmessentials.worlds.domain.DimensionNames;

public final class WorldFolders {

    private static final String NETHER_SUFFIX = "_nether";

    private static final String END_SUFFIX = "_the_end";

    private final Server server;

    public WorldFolders(Server server) {
        this.server = Objects.requireNonNull(server, "server");
    }

    public Path of(String name) {
        Objects.requireNonNull(name, "name");
        if (!isAName(name)) {
            throw new IllegalArgumentException("a world name is not a path: " + name);
        }
        World live = server.getWorld(name);
        if (live != null) {
            return live.getWorldFolder().toPath();
        }
        Path dimension = dimension(name);
        if (Files.isDirectory(dimension)) {
            return dimension;
        }
        Path beside = container().resolve(name);
        return Files.isDirectory(beside) ? beside : dimension;
    }

    public Path of(String name, Optional<DimensionKey> dimension) {
        return dimension.map(this::folderOf).orElseGet(() -> of(name));
    }

    public NamespacedKey keyOf(String name) {
        NamespacedKey own = new WorldCreator(name).key();
        if (Files.isDirectory(folderOf(own))) {
            return own;
        }
        for (Path folder : folders(level().resolve("dimensions"))) {
            String namespace = String.valueOf(folder.getFileName());
            String prefix = namespace + "_";
            if (!namespace.equals(NamespacedKey.MINECRAFT) && name.startsWith(prefix)) {
                String path = name.substring(prefix.length());
                if (!path.isEmpty() && Files.isDirectory(folder.resolve(path))) {
                    return new NamespacedKey(namespace, path);
                }
            }
        }
        return own;
    }

    public boolean exists(String name, Optional<DimensionKey> dimension) {
        if (dimension.isEmpty()) {
            return exists(name);
        }
        return isAName(name) && (server.getWorld(name) != null || Files.isDirectory(folderOf(dimension.get())));
    }

    public boolean exists(String name) {
        Objects.requireNonNull(name, "name");
        if (!isAName(name)) {
            return false;
        }
        return server.getWorld(name) != null
                || Files.isDirectory(dimension(name))
                || Files.isDirectory(container().resolve(name));
    }

    public Set<String> onDisk() {
        return new TreeSet<>(onDiskFolders().keySet());
    }

    public Map<String, Path> onDiskFolders() {
        Map<String, Path> folders = new TreeMap<>();
        for (Path namespace : folders(level().resolve("dimensions"))) {
            for (Path dimension : folders(namespace)) {
                folders.put(
                        nameOf(String.valueOf(namespace.getFileName()), String.valueOf(dimension.getFileName())),
                        dimension);
            }
        }
        for (Path beside : folders(container())) {
            if (Files.isRegularFile(beside.resolve("level.dat")) && !beside.equals(level())) {
                folders.putIfAbsent(String.valueOf(beside.getFileName()), beside);
            }
        }
        return folders;
    }

    private static boolean isAName(String name) {
        return !name.isBlank()
                && !name.equals(".")
                && !name.equals("..")
                && name.indexOf('/') < 0
                && name.indexOf('\\') < 0;
    }

    private Path dimension(String name) {
        return folderOf(keyOf(name));
    }

    private Path folderOf(NamespacedKey key) {
        return level().resolve("dimensions").resolve(key.namespace()).resolve(key.value());
    }

    private Path folderOf(DimensionKey key) {
        return level().resolve("dimensions")
                .resolve(DimensionNames.namespace(key))
                .resolve(DimensionNames.path(key));
    }

    private String nameOf(String namespace, String path) {
        if (!namespace.equals(NamespacedKey.MINECRAFT)) {
            return namespace + "_" + path;
        }
        String levelName = String.valueOf(level().getFileName());
        return switch (path) {
            case "overworld" -> levelName;
            case "the_nether" -> levelName + NETHER_SUFFIX;
            case "the_end" -> levelName + END_SUFFIX;
            default -> path;
        };
    }

    private Path level() {
        return server.getLevelDirectory();
    }

    private Path container() {
        return server.getWorldContainer().toPath();
    }

    private static List<Path> folders(Path parent) {
        if (!Files.isDirectory(parent)) {
            return List.of();
        }
        try (Stream<Path> entries = Files.list(parent)) {
            return entries.filter(Files::isDirectory).toList();
        } catch (IOException unreadable) {
            throw new UncheckedIOException("cannot list " + parent, unreadable);
        }
    }
}
