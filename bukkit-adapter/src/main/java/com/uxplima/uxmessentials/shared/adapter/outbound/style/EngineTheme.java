package com.uxplima.uxmessentials.shared.adapter.outbound.style;

import java.nio.file.Path;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

import com.uxplima.uxmlib.text.style.Theme;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class EngineTheme implements Supplier<Theme> {

    private final Path themeFolder;

    private final AtomicReference<Theme> current;

    public EngineTheme(Path themeFolder) {
        this.themeFolder = Objects.requireNonNull(themeFolder, "themeFolder");
        this.current = new AtomicReference<>(ThemeFile.theme(themeFolder));
    }

    public void reload() {
        current.set(ThemeFile.theme(themeFolder));
    }

    @Override
    public Theme get() {
        return Objects.requireNonNull(current.get(), "theme");
    }
}
