package com.uxplima.uxmessentials.docs;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import com.uxplima.uxmessentials.testing.RepositoryFiles;

public final class ReferenceWriter {

    private ReferenceWriter() {}

    public static void main(String[] args) throws IOException {
        Path folder = Path.of(args[0]);
        Files.createDirectories(folder);
        for (ReferencePages.Page page : ReferencePages.render(RepositoryFiles.commandDescriptions())) {
            Files.writeString(folder.resolve(page.path()), page.content(), StandardCharsets.UTF_8);
        }
    }
}
