package com.uxplima.uxmessentials.homes.application;

import static com.uxplima.uxmessentials.testing.Fixtures.ALEX;
import static com.uxplima.uxmessentials.testing.Fixtures.NOW;
import static com.uxplima.uxmessentials.testing.Fixtures.SAM;
import static com.uxplima.uxmessentials.testing.Fixtures.at;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import com.uxplima.uxmessentials.homes.domain.Home;
import com.uxplima.uxmessentials.homes.domain.HomeSlot;
import com.uxplima.uxmessentials.testing.RecordingNotifier;
import org.junit.jupiter.api.Test;

/**
 * The lines an owner hears from {@code /home invite} and {@code /home uninvite} say what happened: inviting yourself
 * is refused, and taking back an invite nobody holds says so rather than claiming it was revoked.
 */
class HomeInviteLinesTest {

    private static final HomeSlot SLOT = HomeSlot.of(0);

    private final InMemoryHomes homes = new InMemoryHomes();
    private final RecordingNotifier notifier = new RecordingNotifier();
    private final InviteToHome invite = new InviteToHome(homes, homes, notifier.notifier());
    private final UninviteFromHome uninvite = new UninviteFromHome(homes, notifier.notifier());

    HomeInviteLinesTest() {
        homes.save(Home.create(ALEX, SLOT, at(0, 64, 0), NOW));
    }

    @Test
    void anOwnerCannotInviteThemselves() {
        assertThat(invite.invite(ALEX, SLOT, ALEX).isErr()).isTrue();

        assertThat(homes.invites(ALEX, SLOT)).isEmpty();
        assertThat(notifier.keys()).containsExactly("home.invite-self");
    }

    @Test
    void takingBackAnInviteNobodyHoldsSaysTheyAreNotInvited() {
        uninvite.uninvite(ALEX, SLOT, SAM);

        assertThat(notifier.sent())
                .containsExactly(
                        new RecordingNotifier.Sent(ALEX, "home.not-invited", Map.of("player", "Sam", "slot", "1")));
    }

    @Test
    void takingBackAHeldInviteRevokesIt() {
        invite.invite(ALEX, SLOT, SAM);

        uninvite.uninvite(ALEX, SLOT, SAM);

        assertThat(homes.invites(ALEX, SLOT)).isEmpty();
        assertThat(notifier.keys()).containsExactly("home.invited", "home.uninvited");
    }
}
