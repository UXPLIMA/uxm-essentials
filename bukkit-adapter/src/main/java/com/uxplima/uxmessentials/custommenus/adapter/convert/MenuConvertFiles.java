package com.uxplima.uxmessentials.custommenus.adapter.convert;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import org.jspecify.annotations.Nullable;

final class MenuConvertFiles {

    private MenuConvertFiles() {}

    static List<Path> resolveInputs(Path menusDir, String rawPath, Logger log) {
        Path resolved = resolve(menusDir, rawPath, log);
        if (resolved == null) {
            return List.of();
        }
        if (Files.isDirectory(resolved)) {
            return ymlFiles(resolved, log);
        }
        return Files.isRegularFile(resolved) && isYaml(resolved) ? List.of(resolved) : List.of();
    }

    static String baseName(Path file) {
        String name = file.getFileName().toString();
        int dot = name.lastIndexOf('.');
        return dot < 0 ? name : name.substring(0, dot);
    }

    private static @Nullable Path resolve(Path menusDir, String rawPath, Logger log) {
        try {
            Path path = Path.of(rawPath);
            return path.isAbsolute() ? path : menusDir.resolve(path);
        } catch (InvalidPathException malformed) {
            log.warn("menu-convert could not read path {} : {}", rawPath, String.valueOf(malformed.getMessage()));
            return null;
        }
    }

    private static List<Path> ymlFiles(Path dir, Logger log) {
        try (Stream<Path> entries = Files.list(dir)) {
            return entries.filter(Files::isRegularFile)
                    .filter(MenuConvertFiles::isYaml)
                    .sorted()
                    .toList();
        } catch (IOException failure) {
            log.warn("menu-convert could not list {} : {}", dir, String.valueOf(failure.getMessage()));
            return List.of();
        }
    }

    private static boolean isYaml(Path file) {
        String name = file.getFileName().toString().toLowerCase(Locale.ROOT);
        return name.endsWith(".yml") || name.endsWith(".yaml");
    }
}
