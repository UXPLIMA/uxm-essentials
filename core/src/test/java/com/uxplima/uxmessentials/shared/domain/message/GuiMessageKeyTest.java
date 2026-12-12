package com.uxplima.uxmessentials.shared.domain.message;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** Each management hub entry says what its own panel holds. */
class GuiMessageKeyTest {

    @Test
    void aHubEntryReadsItsOwnLine() {
        assertThat(GuiMessageKey.hubEntryLore("npc")).isEqualTo(GuiMessageKey.HUB_ENTRY_NPC_LORE);
        assertThat(GuiMessageKey.hubEntryLore("playerstate-invsee"))
                .isEqualTo(GuiMessageKey.HUB_ENTRY_PLAYERSTATE_INVSEE_LORE);
    }

    @Test
    void anEntryWithNoLineOfItsOwnReadsTheSharedOne() {
        assertThat(GuiMessageKey.hubEntryLore("an-addon")).isEqualTo(GuiMessageKey.HUB_ENTRY_LORE);
    }
}
