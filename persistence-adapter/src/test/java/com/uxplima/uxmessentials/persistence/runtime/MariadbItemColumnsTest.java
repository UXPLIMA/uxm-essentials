package com.uxplima.uxmessentials.persistence.runtime;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import com.uxplima.uxmessentials.persistence.jooq.DefaultSchema;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationInfo;
import org.jooq.DSLContext;
import org.jooq.Field;
import org.jooq.Meta;
import org.jooq.Queries;
import org.jooq.SQLDialect;
import org.jooq.Table;
import org.jooq.impl.DSL;
import org.jooq.impl.SQLDataType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sqlite.SQLiteDataSource;

class MariadbItemColumnsTest {

    private static final Set<String> PLAIN_TEXT = Set.of(
            "communication_announcement.lines",
            "economy_sweeps.pending_owners",
            "guard_history.after_data",
            "guard_history.before_data",
            "guard_regions.data",
            "holograms.click_command",
            "holograms.head_texture",
            "menu_player_data.data_value",
            "moderation_ip_bans.reason_args",
            "moderation_mutes.reason_args",
            "moderation_sanction_history.reason_args",
            "moderation_tempbans.reason_args",
            "npc.display_name",
            "npc.skin_signature",
            "npc.skin_texture",
            "player_notices.args",
            "player_skins.texture_sign",
            "player_skins.texture_value",
            "rank_pending_actions.action_line",
            "staff_loadout.potion_effects",
            "trade_escrow.money");

    private static final Pattern WIDEN =
            Pattern.compile("ALTER TABLE \\$\\{prefix}(\\w+) MODIFY (\\w+) LONGTEXT( NOT NULL)?;");

    private static final Pattern WIDEN_NAME =
            Pattern.compile("ALTER TABLE \\$\\{prefix}(\\w+) MODIFY (\\w+) VARCHAR\\(64\\)( NOT NULL)?;");

    private static final DSLContext MYSQL = DSL.using(SQLDialect.MYSQL);

    @TempDir
    Path folder;

    @Test
    void eachNetworkBackendReadsItsOwnVendorScriptsAndSqliteNone() {
        assertThat(FlywayMigrationRunner.resolvedLocations(DatabaseBackend.MARIADB, List.of()))
                .containsExactly("classpath:db/migration", "classpath:db/vendor/mariadb");
        assertThat(FlywayMigrationRunner.resolvedLocations(DatabaseBackend.SQLITE, List.of()))
                .containsExactly("classpath:db/migration");
        assertThat(FlywayMigrationRunner.resolvedLocations(DatabaseBackend.POSTGRES, List.of("db/migration")))
                .containsExactly("classpath:db/migration", "classpath:db/vendor/postgresql");
    }

    @Test
    void theVendorScriptsTakeVersionsNoSharedScriptHolds() {
        List<String> shared = versions(DatabaseBackend.SQLITE);
        List<String> mariadb = versions(DatabaseBackend.MARIADB);

        assertThat(mariadb).containsAll(shared).contains("105", "120.1").doesNotHaveDuplicates();
        assertThat(shared).doesNotContain("105", "120.1");
    }

    @Test
    void everyVendorStatementParsesAsMysqlAndWidensOneColumn() {
        String script = vendorScripts();

        Queries parsed = MYSQL.parser().parse(bare(script));

        assertThat(parsed.queries())
                .hasSize(widened(script).size() + widenedNames(script).size());
    }

    @Test
    void wideningKeepsEveryColumnAndWhetherItTakesNull() {
        Meta before = MYSQL.meta(DefaultSchema.DEFAULT_SCHEMA);

        Meta after = before.apply(MYSQL.parser().parse(bare(vendorScripts())));

        assertThat(nullability(after)).isEqualTo(nullability(before));
        for (Map.Entry<String, Boolean> column : widened(vendorScripts()).entrySet()) {
            assertThat(nullability(before)).containsEntry(column.getKey(), column.getValue());
        }
        for (Map.Entry<String, Boolean> column : widenedNames(vendorScripts()).entrySet()) {
            assertThat(nullability(before)).containsEntry(column.getKey(), column.getValue());
        }
    }

    @Test
    void everyTextColumnIsWidenedOrNamedAsPlainText() {
        Set<String> widened = widened(vendorScripts()).keySet();
        Set<String> text = new HashSet<>();
        for (Table<?> table : DefaultSchema.DEFAULT_SCHEMA.getTables()) {
            for (Field<?> field : table.fields()) {
                if (field.getDataType().getSQLDataType() == SQLDataType.CLOB) {
                    text.add(table.getName() + "." + field.getName());
                }
            }
        }

        assertThat(widened).doesNotContainAnyElementsOf(PLAIN_TEXT);
        Set<String> covered = new HashSet<>(widened);
        covered.addAll(PLAIN_TEXT);
        assertThat(covered).isEqualTo(text);
    }

    private List<String> versions(DatabaseBackend backend) {
        SQLiteDataSource data = new SQLiteDataSource();
        data.setUrl("jdbc:sqlite:" + folder.resolve(backend.name() + ".db"));
        Flyway flyway = Flyway.configure(getClass().getClassLoader())
                .dataSource(data)
                .locations(FlywayMigrationRunner.resolvedLocations(backend, List.of())
                        .toArray(String[]::new))
                .placeholders(Map.of("prefix", ""))
                .load();
        return Stream.of(flyway.info().all())
                .map(MigrationInfo::getVersion)
                .map(Object::toString)
                .toList();
    }

    private static Map<String, Boolean> widened(String script) {
        Map<String, Boolean> columns = new HashMap<>();
        Matcher statement = WIDEN.matcher(script);
        while (statement.find()) {
            columns.put(statement.group(1) + "." + statement.group(2), statement.group(3) == null);
        }
        return columns;
    }

    static Map<String, Boolean> widenedNames(String script) {
        Map<String, Boolean> columns = new HashMap<>();
        Matcher statement = WIDEN_NAME.matcher(script);
        while (statement.find()) {
            columns.put(statement.group(1) + "." + statement.group(2), statement.group(3) == null);
        }
        return columns;
    }

    private static Map<String, Boolean> nullability(Meta meta) {
        Map<String, Boolean> columns = new HashMap<>();
        for (Table<?> table : meta.getTables()) {
            for (Field<?> field : table.fields()) {
                columns.put(
                        table.getName() + "." + field.getName(),
                        field.getDataType().nullable());
            }
        }
        return columns;
    }

    private static String bare(String script) {
        return script.replace("${prefix}", "");
    }

    static String vendorScripts() {
        URL folder = Objects.requireNonNull(
                MariadbItemColumnsTest.class.getClassLoader().getResource("db/vendor/mariadb"), "db/vendor/mariadb");
        try (Stream<Path> files = Files.list(Path.of(folder.toURI()))) {
            StringBuilder script = new StringBuilder();
            for (Path file : files.sorted().toList()) {
                script.append(Files.readString(file, StandardCharsets.UTF_8)).append('\n');
            }
            return script.toString();
        } catch (IOException unreadable) {
            throw new UncheckedIOException(unreadable);
        } catch (URISyntaxException malformed) {
            throw new IllegalStateException(malformed);
        }
    }
}
