package com.uxplima.uxmessentials.docs;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import com.uxplima.uxmessentials.shared.application.permission.PermissionCatalog;
import com.uxplima.uxmessentials.shared.application.placeholder.PlaceholderCatalog;
import com.uxplima.uxmessentials.testing.RepositoryFiles;
import org.junit.jupiter.api.Test;

class ReferencePagesTest {

    private static final int PAGE_LIMIT = 400;

    @Test
    void writesThePagesWhenAskedTo() {
        String target = System.getProperty("uxm.referenceDir", "");
        assumeTrue(!target.isEmpty());
        Path folder = Path.of(target);
        createDirectories(folder);
        for (ReferencePages.Page page : pages()) {
            writeString(folder.resolve(page.path()), page.content());
        }

        assertThat(folder.resolve(pages().getFirst().path())).exists();
    }

    @Test
    void everyPageStaysWithinTheDocumentationLimit() {
        for (ReferencePages.Page page : pages()) {
            assertThat(page.lines())
                    .as("%s is too long for one page; split its areas across another", page.path())
                    .isLessThanOrEqualTo(PAGE_LIMIT);
        }
    }

    @Test
    void everyPermissionAreaIsOnAPage() {
        assertThat(ReferencePages.permissionAreasOnPages())
                .as("a module with permissions belongs on one of the permission pages in ReferencePages")
                .containsAll(PermissionCatalog.areas());
    }

    @Test
    void thePlaceholderPagesNameAreasThatExist() {
        assertThat(PlaceholderCatalog.areas()).containsAll(ReferencePages.PLACEHOLDERS_FACTS);
    }

    @Test
    void theCommandPageDescribesEveryCommandInTheWordsAPlayerReads() {
        String page = pages().getFirst().content();

        assertThat(page)
                .contains("| `/mute` | ")
                .contains(RepositoryFiles.commandDescriptions().get("mute"))
                .contains("| `/2fa` | `/twofactor` | security |");
    }

    private static List<ReferencePages.Page> pages() {
        return ReferencePages.render(RepositoryFiles.commandDescriptions());
    }

    private static void createDirectories(Path folder) {
        try {
            Files.createDirectories(folder);
        } catch (IOException failure) {
            throw new UncheckedIOException(failure);
        }
    }

    private static void writeString(Path file, String content) {
        try {
            Files.writeString(file, content, StandardCharsets.UTF_8);
        } catch (IOException failure) {
            throw new UncheckedIOException(failure);
        }
    }
}
