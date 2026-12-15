package com.uxplima.uxmessentials.custommenus.adapter;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.regex.Pattern;

import com.uxplima.uxmessentials.custommenus.adapter.inbound.command.OpenCommandSpec;
import com.uxplima.uxmessentials.custommenus.adapter.spec.MenuEditSession;
import com.uxplima.uxmessentials.custommenus.adapter.spec.MenuSpecPersistence;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmlib.menu.spec.MenuSpec;
import com.uxplima.uxmlib.menu.spec.RefreshSpec;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class MenuEditorService {

    private static final Pattern SAFE_NAME = Pattern.compile("[a-zA-Z0-9_-]+");

    private static final Set<String> RESERVED_NAMES = Set.of("openers", "patterns", "placeholders", "example");

    private static final int BLANK_ROWS = 3;

    private final Path menusDir;
    private final MenuSpecPersistence persistence;
    private final Function<String, Optional<MenuSpec>> registeredSpec;
    private final Function<String, Optional<OpenCommandSpec>> openCommandFor;
    private final Function<String, CustomMenuLoader.SingleLoad> reloadOne;
    private final Consumer<String> forget;
    private final Logger log;

    public MenuEditorService(
            Path menusDir,
            MenuSpecPersistence persistence,
            Function<String, Optional<MenuSpec>> registeredSpec,
            Function<String, Optional<OpenCommandSpec>> openCommandFor,
            Function<String, CustomMenuLoader.SingleLoad> reloadOne,
            Consumer<String> forget,
            Logger log) {
        this.menusDir = Objects.requireNonNull(menusDir, "menusDir");
        this.persistence = Objects.requireNonNull(persistence, "persistence");
        this.registeredSpec = Objects.requireNonNull(registeredSpec, "registeredSpec");
        this.openCommandFor = Objects.requireNonNull(openCommandFor, "openCommandFor");
        this.reloadOne = Objects.requireNonNull(reloadOne, "reloadOne");
        this.forget = Objects.requireNonNull(forget, "forget");
        this.log = Objects.requireNonNull(log, "log");
    }

    public EditOutcome createBlank(String rawName) {
        String name = rawName.strip();
        EditOutcome invalid = validateNewName(name);
        if (invalid != null) {
            return invalid;
        }
        return persist(name, blankSpec(name), null, EditOutcome.CREATED);
    }

    public EditOutcome duplicate(String from, String rawTo) {
        String to = rawTo.strip();
        EditOutcome invalid = validateNewName(to);
        if (invalid != null) {
            return invalid;
        }
        Optional<MenuSpec> source = registeredSpec.apply(from);
        if (source.isEmpty()) {
            return EditOutcome.SOURCE_MISSING;
        }
        return persist(to, source.get(), null, EditOutcome.DUPLICATED);
    }

    public EditOutcome rename(String from, String rawTo) {
        String to = rawTo.strip();
        EditOutcome invalid = validateNewName(to);
        if (invalid != null) {
            return invalid;
        }
        Optional<MenuSpec> source = registeredSpec.apply(from);
        if (source.isEmpty()) {
            return EditOutcome.SOURCE_MISSING;
        }
        OpenCommandSpec command = openCommandFor.apply(from).orElse(null);
        EditOutcome written = persist(to, source.get(), command, EditOutcome.RENAMED);
        if (written == EditOutcome.RENAMED) {
            removeOld(from);
        }
        return written;
    }

    public EditOutcome delete(String name) {
        Objects.requireNonNull(name, "name");
        if (registeredSpec.apply(name).isEmpty() && !Files.isRegularFile(fileFor(name))) {
            return EditOutcome.SOURCE_MISSING;
        }
        MenuSpecPersistence.DeleteStatus status = persistence.delete(menusDir, name);
        if (status == MenuSpecPersistence.DeleteStatus.IO_ERROR) {
            return EditOutcome.IO_ERROR;
        }
        forget.accept(name);
        return EditOutcome.DELETED;
    }

    public EditOutcome save(String name) {
        Objects.requireNonNull(name, "name");
        Optional<MenuSpec> source = registeredSpec.apply(name);
        if (source.isEmpty()) {
            return EditOutcome.SOURCE_MISSING;
        }
        OpenCommandSpec command = openCommandFor.apply(name).orElse(null);
        MenuEditSession session = MenuEditSession.from(source.get(), command);
        return persist(name, session.toSpec(), session.command().orElse(null), EditOutcome.SAVED);
    }

    public EditOutcome saveSession(String name, MenuEditSession session) {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(session, "session");
        OpenCommandSpec command = openCommandFor.apply(name).orElse(null);
        return persist(name, session.toSpec(), command, EditOutcome.SAVED);
    }

    public EditOutcome saveSession(String name, MenuEditSession session, @Nullable OpenCommandSpec command) {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(session, "session");
        return persist(name, session.toSpec(), command, EditOutcome.SAVED);
    }

    private EditOutcome persist(String name, MenuSpec spec, @Nullable OpenCommandSpec command, EditOutcome success) {
        MenuSpecPersistence.SaveResult result = persistence.save(menusDir, name, spec, command);
        return switch (result.status()) {
            case SAVED -> {
                var unused = reloadOne.apply(name);
                yield success;
            }
            case INVALID_REFS -> EditOutcome.INVALID_REFS;
            case IO_ERROR -> EditOutcome.IO_ERROR;
        };
    }

    private void removeOld(String from) {
        MenuSpecPersistence.DeleteStatus status = persistence.delete(menusDir, from);
        if (status == MenuSpecPersistence.DeleteStatus.IO_ERROR) {
            log.warn("renamed {} but could not remove its old file", from);
        }
        forget.accept(from);
    }

    private @Nullable EditOutcome validateNewName(String name) {
        if (name.isEmpty() || !SAFE_NAME.matcher(name).matches()) {
            return EditOutcome.NAME_INVALID;
        }
        if (RESERVED_NAMES.contains(name.toLowerCase(Locale.ROOT))) {
            return EditOutcome.NAME_RESERVED;
        }
        if (registeredSpec.apply(name).isPresent() || Files.exists(fileFor(name))) {
            return EditOutcome.NAME_TAKEN;
        }
        return null;
    }

    private Path fileFor(String name) {
        return menusDir.resolve(name + ".conf");
    }

    private static MenuSpec blankSpec(String name) {
        return new MenuSpec(name, BLANK_ROWS, new RefreshSpec(false, 0), List.of(), List.of(), List.of(), Map.of());
    }

    public enum EditOutcome {
        CREATED,
        DUPLICATED,
        RENAMED,
        DELETED,
        SAVED,
        NAME_INVALID,
        NAME_RESERVED,
        NAME_TAKEN,
        SOURCE_MISSING,
        INVALID_REFS,
        IO_ERROR;

        public boolean isSuccess() {
            return this == CREATED || this == DUPLICATED || this == RENAMED || this == DELETED || this == SAVED;
        }
    }
}
