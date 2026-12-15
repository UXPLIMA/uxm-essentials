package com.uxplima.uxmessentials.skin.adapter.outbound;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.adapter.outbound.skin.MineSkinService;
import com.uxplima.uxmessentials.shared.adapter.outbound.skin.SignedSkin;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.domain.SkinTexture;
import com.uxplima.uxmessentials.skin.application.port.SkinUploads;
import com.uxplima.uxmessentials.skin.domain.SkinModel;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class MineSkinUploads implements SkinUploads {

    private static final String DATA_URL_PREFIX = "data:image/png;base64,";

    private static final long MAX_FILE_BYTES = 512L * 1024L;

    private final MineSkinService service;
    private final Path folder;
    private final Logger log;

    public MineSkinUploads(MineSkinService service, Path folder, Logger log) {
        this.service = Objects.requireNonNull(service, "service");
        this.folder = Objects.requireNonNull(folder, "folder").toAbsolutePath().normalize();
        this.log = Objects.requireNonNull(log, "log");
    }

    @Override
    public Optional<SkinTexture> fromUrl(String url, SkinModel model) {
        Objects.requireNonNull(url, "url");
        Objects.requireNonNull(model, "model");
        return service.generateNow(url, variant(model)).map(SignedSkin::texture);
    }

    @Override
    public Optional<SkinTexture> fromFile(String fileName, SkinModel model) {
        Objects.requireNonNull(fileName, "fileName");
        Objects.requireNonNull(model, "model");
        return readable(fileName)
                .flatMap(this::dataUrl)
                .flatMap(dataUrl -> service.generateNow(dataUrl, variant(model)))
                .map(SignedSkin::texture);
    }

    private Optional<Path> readable(String fileName) {
        Path file = folder.resolve(fileName + ".png").toAbsolutePath().normalize();
        if (!file.startsWith(folder)) {
            log.warn("skin: refused the skin file {}, which points outside {}", fileName, folder);
            return Optional.empty();
        }
        if (!Files.isRegularFile(file)) {
            log.warn("skin: there is no skin file {} in {}", fileName, folder);
            return Optional.empty();
        }
        return Optional.of(file);
    }

    private Optional<String> dataUrl(Path file) {
        try {
            if (Files.size(file) > MAX_FILE_BYTES) {
                log.warn("skin: the skin file {} is far larger than a skin image and was refused", file);
                return Optional.empty();
            }
            return Optional.of(DATA_URL_PREFIX + Base64.getEncoder().encodeToString(Files.readAllBytes(file)));
        } catch (IOException | UncheckedIOException unreadable) {
            log.warn("skin: the skin file {} could not be read ({})", file, unreadable.toString());
            return Optional.empty();
        }
    }

    private static String variant(SkinModel model) {
        return model.slim() ? "slim" : "classic";
    }
}
