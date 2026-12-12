package com.uxplima.uxmessentials.shared.adapter.inbound.gui.menu.vocab;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.eval.PagedResult;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.menu.spec.Ref;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class ListConditionsTest {

    private ServerMock server;
    private PlayerMock viewer;
    private final MenuBindings bindings = new MenuBindings();
    private final List<String> warnings = new ArrayList<>();

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        viewer = server.addPlayer("Alex");
        ListConditions.register(bindings, new Logger() {
            @Override
            public void info(String message, Object... args) {}

            @Override
            public void warn(String message, Object... args) {
                warnings.add(message);
            }

            @Override
            public void error(String message, Throwable cause) {}

            @Override
            public void debug(String message, Object... args) {}
        });
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void holdsWhenAPlainSourceHasNothing() {
        bindings.list("homes:invited-players", ctx -> List.of());

        assertThat(test("list-empty:homes:invited-players")).isTrue();
    }

    @Test
    void failsWhenAPlainSourceHasRows() {
        bindings.list("homes:invited-players", ctx -> List.of("Sam"));

        assertThat(test("list-empty:homes:invited-players")).isFalse();
    }

    @Test
    void readsAPagedSourceByItsFirstRow() {
        bindings.pagedList("economy:baltop", (ctx, page) -> PagedResult.of(List.of(), 0));
        bindings.pagedList("economy:transactions", (ctx, page) -> PagedResult.of(List.of("deposit"), 40));

        assertThat(test("list-empty:economy:baltop")).isTrue();
        assertThat(test("list-empty:economy:transactions")).isFalse();
    }

    @Test
    void asksTheSourceWithTheWindowsOwnSubject() {
        bindings.list(
                "homes:invited-players",
                ctx -> ctx.subjectRaw().filter("empty-home"::equals).isPresent() ? List.of() : List.of("Sam"));

        assertThat(test("list-empty:homes:invited-players", "empty-home")).isTrue();
        assertThat(test("list-empty:homes:invited-players", "busy-home")).isFalse();
    }

    @Test
    void failsClosedOnAnUnknownOrBrokenSource() {
        bindings.list("worlds:list", ctx -> {
            throw new IllegalStateException("database is down");
        });

        assertThat(test("list-empty:nobody:registered-this")).isFalse();
        assertThat(test("list-empty:worlds:list")).isFalse();
        assertThat(warnings).hasSize(1);
    }

    private boolean test(String written) {
        return test(written, "any-window");
    }

    private boolean test(String written, Object subject) {
        Ref ref = Ref.parse(written).resolve(bindings.conditions()::has);
        MenuContext ctx = MenuContext.of(viewer, subject, 0, Map.of());
        return bindings.condition(ref.id()).orElseThrow().test(ctx, ref.args());
    }
}
