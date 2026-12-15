package com.uxplima.uxmessentials.bootstrap.health;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Stream;

import com.uxplima.uxmessentials.shared.application.health.HealthCheck;
import com.uxplima.uxmessentials.shared.application.health.HealthResult;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class MenuFilesHealthCheck implements HealthCheck {

    private static final Set<String> NOT_A_MENU = Set.of("openers.conf", "placeholders.conf");

    private final Path menusDir;
    private final Supplier<List<String>> loaded;

    public MenuFilesHealthCheck(Path menusDir, Supplier<List<String>> loaded) {
        this.menusDir = Objects.requireNonNull(menusDir, "menusDir");
        this.loaded = Objects.requireNonNull(loaded, "loaded");
    }

    @Override
    public String name() {
        return "windows";
    }

    @Override
    public HealthResult check() {
        int onDisk = filesOnDisk();
        int read = loaded.get().size();
        if (onDisk == 0) {
            return HealthResult.ok("no operator window: menus/ holds none");
        }
        if (read == 0) {
            return HealthResult.fail(onDisk + " files in menus/ and none was read: every one was refused, and"
                    + " the reason for each is in the console from startup");
        }
        if (read < onDisk) {
            return HealthResult.warn(read + " of " + onDisk + " read: the rest were refused, and the reason"
                    + " for each is in the console from startup");
        }
        return HealthResult.ok(read + " read");
    }

    private int filesOnDisk() {
        if (!Files.isDirectory(menusDir)) {
            return 0;
        }
        try (Stream<Path> files = Files.list(menusDir)) {
            return (int) files.filter(Files::isRegularFile)
                    .map(path -> path.getFileName().toString())
                    .filter(name -> name.endsWith(".conf"))
                    .filter(name -> !NOT_A_MENU.contains(name))
                    .count();
        } catch (IOException unreadable) {
            return 0;
        }
    }
}
