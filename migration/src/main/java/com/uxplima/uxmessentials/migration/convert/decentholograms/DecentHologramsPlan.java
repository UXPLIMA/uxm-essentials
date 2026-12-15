package com.uxplima.uxmessentials.migration.convert.decentholograms;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.stream.Stream;

import com.uxplima.uxmessentials.migration.ImportPlan;
import com.uxplima.uxmessentials.migration.ImportRecord;
import com.uxplima.uxmessentials.migration.convert.decentholograms.map.HologramMapper;
import com.uxplima.uxmessentials.migration.convert.decentholograms.parse.DhHologramParser;
import org.jspecify.annotations.NullMarked;

@NullMarked
final class DecentHologramsPlan implements ImportPlan {

    private final Path hologramsDirectory;
    private final DhHologramParser parser;
    private final HologramMapper mapper;

    DecentHologramsPlan(Path hologramsDirectory, HologramMapper mapper) {
        this.hologramsDirectory = Objects.requireNonNull(hologramsDirectory, "hologramsDirectory");
        this.mapper = Objects.requireNonNull(mapper, "mapper");
        this.parser = new DhHologramParser();
    }

    @Override
    public Stream<ImportRecord> records() {
        return ymlFiles(hologramsDirectory).flatMap(this::toRecord);
    }

    private Stream<ImportRecord> toRecord(Path file) {
        try {
            var parsed = parser.parse(file);
            if (parsed == null) {
                return Stream.empty();
            }
            return mapper.map(parsed).<ImportRecord>map(ImportRecord.HologramRecord::new).stream();
        } catch (IOException | RuntimeException badFile) {
            return Stream.empty();
        }
    }

    private static Stream<Path> ymlFiles(Path dir) {
        if (!Files.isDirectory(dir)) {
            return Stream.empty();
        }
        try (Stream<Path> listing = Files.list(dir)) {
            return listing.filter(p -> p.getFileName().toString().endsWith(".yml")).toList().stream();
        } catch (IOException unreadableDir) {
            throw new UncheckedIOException("failed to list " + dir, unreadableDir);
        }
    }

    @Override
    public void close() {}
}
