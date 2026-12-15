package com.uxplima.uxmessentials.custommenus.adapter.spec;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

import com.uxplima.uxmessentials.custommenus.adapter.inbound.command.OpenCommandSpec;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.spec.MenuSpec;
import com.uxplima.uxmlib.menu.spec.MenuSpecException;
import org.jspecify.annotations.Nullable;

public final class MenuSpecPersistence {

    private static final String CONF_EXTENSION = ".conf";

    private final MenuFileWriter writer;
    private final MenuBindings bindings;
    private final Logger log;

    public MenuSpecPersistence(MenuFileWriter writer, MenuBindings bindings, Logger log) {
        this.writer = Objects.requireNonNull(writer, "writer");
        this.bindings = Objects.requireNonNull(bindings, "bindings");
        this.log = Objects.requireNonNull(log, "log");
    }

    public SaveResult save(Path menusDir, String name, MenuSpec spec, @Nullable OpenCommandSpec command) {
        Objects.requireNonNull(menusDir, "menusDir");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(spec, "spec");
        List<String> missing = bindings.validate(List.of(spec));
        if (!missing.isEmpty()) {
            return SaveResult.invalidRefs(missing);
        }
        try {
            String hocon = writer.write(spec, command);
            Files.createDirectories(menusDir);
            Files.writeString(menusDir.resolve(name + CONF_EXTENSION), hocon);
            return SaveResult.saved();
        } catch (IOException failure) {
            log.warn("could not write menu {} : {}", name, String.valueOf(failure.getMessage()));
            return SaveResult.ioError();
        } catch (MenuSpecException unwritable) {
            log.warn("could not write menu {} : {}", name, String.valueOf(unwritable.getMessage()));
            return SaveResult.ioError();
        }
    }

    public DeleteStatus delete(Path menusDir, String name) {
        Objects.requireNonNull(menusDir, "menusDir");
        Objects.requireNonNull(name, "name");
        try {
            boolean removed = Files.deleteIfExists(menusDir.resolve(name + CONF_EXTENSION));
            return removed ? DeleteStatus.DELETED : DeleteStatus.NOT_FOUND;
        } catch (IOException failure) {
            log.warn("could not delete menu {} : {}", name, String.valueOf(failure.getMessage()));
            return DeleteStatus.IO_ERROR;
        }
    }

    public enum DeleteStatus {
        DELETED,
        NOT_FOUND,
        IO_ERROR
    }

    public record SaveResult(Status status, List<String> missingRefs) {

        public SaveResult {
            Objects.requireNonNull(status, "status");
            missingRefs = List.copyOf(Objects.requireNonNull(missingRefs, "missingRefs"));
        }

        static SaveResult saved() {
            return new SaveResult(Status.SAVED, List.of());
        }

        static SaveResult invalidRefs(List<String> missing) {
            return new SaveResult(Status.INVALID_REFS, missing);
        }

        static SaveResult ioError() {
            return new SaveResult(Status.IO_ERROR, List.of());
        }

        public boolean isSaved() {
            return status == Status.SAVED;
        }
    }

    public enum Status {
        SAVED,
        INVALID_REFS,
        IO_ERROR
    }
}
