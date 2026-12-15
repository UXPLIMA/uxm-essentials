package com.uxplima.uxmessentials.custommenus.adapter.convert;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.application.port.Logger;

public abstract class AbstractMenuConvertService {

    private static final String OUTPUT_EXTENSION = ".conf";

    private final Path menusDir;
    private final Logger log;

    protected AbstractMenuConvertService(Path menusDir, Logger log) {
        this.menusDir = Objects.requireNonNull(menusDir, "menusDir");
        this.log = Objects.requireNonNull(log, "log");
    }

    public ConvertReport convert(String rawPath) {
        Objects.requireNonNull(rawPath, "rawPath");
        List<Path> inputs = MenuConvertFiles.resolveInputs(menusDir, rawPath, log);
        if (inputs.isEmpty()) {
            return ConvertReport.notFound();
        }
        int converted = 0;
        int skipped = 0;
        int warnings = 0;
        for (Path input : inputs) {
            int emitted = convertOne(input);
            if (emitted < 0) {
                skipped++;
            } else {
                converted++;
                warnings += emitted;
            }
        }
        return new ConvertReport(true, converted, skipped, warnings);
    }

    private int convertOne(Path input) {
        try {
            ConvertedMenu result = convertSource(Files.readString(input));
            Files.createDirectories(menusDir);
            String name = MenuConvertFiles.baseName(input);
            Files.writeString(menusDir.resolve(name + OUTPUT_EXTENSION), result.hocon());
            result.warnings().forEach(warning -> log.warn("menu-convert {} : {}", name, warning));
            return result.warnings().size();
        } catch (IOException | RuntimeException failure) {
            log.warn("menu-convert skipped {} : {}", input, String.valueOf(failure.getMessage()));
            return -1;
        }
    }

    protected abstract ConvertedMenu convertSource(String raw);

    protected record ConvertedMenu(String hocon, List<String> warnings) {}

    public record ConvertReport(boolean found, int converted, int skipped, int warnings) {

        public static ConvertReport notFound() {
            return new ConvertReport(false, 0, 0, 0);
        }
    }
}
