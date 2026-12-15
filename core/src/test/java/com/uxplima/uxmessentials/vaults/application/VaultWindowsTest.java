package com.uxplima.uxmessentials.vaults.application;

import static com.uxplima.uxmessentials.testing.Fixtures.ALEX;
import static com.uxplima.uxmessentials.testing.Fixtures.CLOCK;
import static com.uxplima.uxmessentials.testing.Fixtures.SAM;
import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.testing.FakePermissions;
import com.uxplima.uxmessentials.testing.MutableClock;
import com.uxplima.uxmessentials.testing.QueuedScheduler;
import com.uxplima.uxmessentials.testing.QuietLog;
import com.uxplima.uxmessentials.testing.RecordingEvents;
import com.uxplima.uxmessentials.vaults.application.port.VaultAudit;
import com.uxplima.uxmessentials.vaults.domain.Vault;
import com.uxplima.uxmessentials.vaults.domain.VaultContents;
import com.uxplima.uxmessentials.vaults.domain.VaultId;
import org.junit.jupiter.api.Test;

class VaultWindowsTest {

    private static final VaultChargeSettings CREATE_5_REFUND_5 =
            new VaultChargeSettings(new BigDecimal("5"), BigDecimal.ZERO, new BigDecimal("5"));
    private static final VaultContents X = VaultContents.of(new byte[] {42});
    private static final VaultContents Y = VaultContents.of(new byte[] {7});
    private static final VaultId SECOND = VaultId.of(ALEX, 2);

    private final MutableClock clock = new MutableClock(CLOCK.instant());
    private final InMemoryVaults vaults = new InMemoryVaults();
    private final InterleavedVaults store = new InterleavedVaults(vaults);
    private final FakePermissions permissions = new FakePermissions();
    private final VaultPurse purse = new VaultPurse("100");
    private final VaultCharge charge = new VaultCharge(permissions, Optional.of(purse), CREATE_5_REFUND_5);
    private final VaultNotifier notifier = new VaultNotifier((viewer, key, placeholders) -> key.key(), (v, t) -> {});
    private final SaveVault saveVault = new SaveVault(store, new RecordingEvents());
    private final QuietLog log = new QuietLog();
    private final List<String> handedBack = new ArrayList<>();
    private final QueuedScheduler retries = new QueuedScheduler();
    private final VaultWindows<Chest> windows = new VaultWindows<>(
            saveVault,
            store,
            (owner, items) -> handedBack.add(owner.name() + ":" + bytes(items)),
            retries,
            () -> true,
            clock,
            log);
    private final OpenVault openVault = new OpenVault(
            vaults, new VaultAmountQuota(permissions, 10), new VaultSizeQuota(permissions, 1), charge, clock);
    private final DeleteVault deleteVault = new DeleteVault(vaults, charge, new NoAudit(), notifier);
    private final List<Runnable> writes = new ArrayList<>();

    private static final class Chest {
        private VaultContents items = VaultContents.empty();
    }

    private static String bytes(VaultContents items) {
        return items.payload().map(b -> Byte.toString(b[0])).orElse("none");
    }

    private Optional<Chest> tryShow(PlayerRef viewer, Vault vault) {
        Chest chest = new Chest();
        Optional<VaultContents> seed = windows.claim(viewer, ALEX, vault, chest);
        seed.ifPresent(items -> chest.items = items);
        return seed.map(items -> chest);
    }

    private Chest show(PlayerRef viewer, Vault vault) {
        return tryShow(viewer, vault).orElseThrow();
    }

    private void close(VaultId id, Chest chest) {
        windows.release(id, chest, chest.items).ifPresent(write -> {
            chest.items = VaultContents.empty();
            writes.add(write);
        });
        clock.advance(java.time.Duration.ofMillis(5));
    }

    private void runWrites() {
        List<Runnable> queued = List.copyOf(writes);
        writes.clear();
        queued.forEach(Runnable::run);
    }

    private Vault stored(VaultId id) {
        return vaults.find(id).orElseThrow();
    }

    private void vaultHolding(VaultContents items) {
        Chest chest = show(ALEX, openVault.open(ALEX, 2).orElseThrow().vault());
        chest.items = items;
        close(SECOND, chest);
        runWrites();
    }

    @Test
    void aReopenBeforeTheCloseWasWrittenShowsWhatTheWindowClosedWith() {
        vaultHolding(X);
        Chest a = show(ALEX, openVault.open(ALEX, 2).orElseThrow().vault());
        a.items = VaultContents.empty();

        close(SECOND, a);
        Vault cached = openVault.open(ALEX, 2).orElseThrow().vault();
        Chest b = show(ALEX, cached);
        runWrites();
        close(SECOND, b);
        runWrites();

        assertThat(cached.contents()).isEqualTo(X);
        assertThat(b.items).isEqualTo(VaultContents.empty());
        assertThat(stored(SECOND).contents()).isEqualTo(VaultContents.empty());
    }

    @Test
    void aReopenWhoseReadPredatesALandedWriteShowsWhatWasWritten() {
        vaultHolding(X);
        Chest a = show(ALEX, openVault.open(ALEX, 2).orElseThrow().vault());
        a.items = Y;
        close(SECOND, a);
        Vault readBefore = openVault.open(ALEX, 2).orElseThrow().vault();
        runWrites();

        Chest b = show(ALEX, readBefore);

        assertThat(readBefore.contents()).isEqualTo(X);
        assertThat(b.items).isEqualTo(Y);
    }

    @Test
    void aReopenReadAfterTheWriteLandedShowsTheStoredItems() {
        vaultHolding(X);
        Chest a = show(ALEX, openVault.open(ALEX, 2).orElseThrow().vault());
        a.items = Y;
        close(SECOND, a);
        runWrites();

        Chest b = show(ALEX, openVault.open(ALEX, 2).orElseThrow().vault());

        assertThat(b.items).isEqualTo(Y);
    }

    @Test
    void anOlderWriteThatRunsLastNeverOverwritesANewerOne() {
        vaultHolding(X);
        Chest a = show(ALEX, openVault.open(ALEX, 2).orElseThrow().vault());
        close(SECOND, a);
        Chest b = show(ALEX, openVault.open(ALEX, 2).orElseThrow().vault());
        b.items = Y;
        close(SECOND, b);

        List<Runnable> queued = List.copyOf(writes);
        writes.clear();
        queued.get(1).run();
        queued.get(0).run();

        assertThat(stored(SECOND).contents()).isEqualTo(Y);
    }

    @Test
    void aVaultDeletedBeforeAClosedWindowWasWrittenGivesItsItemsBackOnceEvenWhenReopened() {
        vaultHolding(X);
        Chest a = show(ALEX, openVault.open(ALEX, 2).orElseThrow().vault());
        Vault cached = openVault.open(ALEX, 2).orElseThrow().vault();
        close(SECOND, a);
        assertThat(deleteVault.delete(ALEX, 2).isOk()).isTrue();

        Chest b = show(ALEX, cached);
        assertThat(b.items).isEqualTo(X);
        runWrites();
        assertThat(handedBack).isEmpty();
        close(SECOND, b);
        runWrites();

        assertThat(handedBack).containsExactly("Alex:42");
        assertThat(vaults.find(SECOND)).isEmpty();
    }

    @Test
    void aClosedWindowWhoseVaultWasDeletedGivesItsItemsBackAndAStaleReopenIsEmpty() {
        vaultHolding(X);
        Chest a = show(ALEX, openVault.open(ALEX, 2).orElseThrow().vault());
        Vault cached = openVault.open(ALEX, 2).orElseThrow().vault();
        deleteVault.delete(ALEX, 2);
        close(SECOND, a);
        runWrites();

        Chest b = show(ALEX, cached);

        assertThat(handedBack).containsExactly("Alex:42");
        assertThat(b.items).isEqualTo(VaultContents.empty());
    }

    @Test
    void reopeningAVaultDeletedInTheSameTickGivesItsItemsBackOnce() {
        vaultHolding(X);
        Chest a = show(ALEX, openVault.open(ALEX, 2).orElseThrow().vault());
        Vault stale = openVault.open(ALEX, 2).orElseThrow().vault();
        assertThat(deleteVault.delete(ALEX, 2).isOk()).isTrue();

        close(SECOND, a);
        Chest b = show(ALEX, stale);
        assertThat(b.items).isEqualTo(X);
        close(SECOND, b);
        runWrites();

        assertThat(a.items).isEqualTo(VaultContents.empty());
        assertThat(b.items).isEqualTo(VaultContents.empty());
        assertThat(handedBack).containsExactly("Alex:42");
        assertThat(vaults.find(SECOND)).isEmpty();
    }

    @Test
    void aWriteOfAWindowThatStaysOpenNeverHandsItsItemsBack() {
        vaultHolding(X);
        Chest a = show(ALEX, openVault.open(ALEX, 2).orElseThrow().vault());
        deleteVault.delete(ALEX, 2);

        windows.checkpoint(SECOND, a, a.items).ifPresent(Runnable::run);
        assertThat(handedBack).isEmpty();
        close(SECOND, a);
        runWrites();

        assertThat(handedBack).containsExactly("Alex:42");
    }

    @Test
    void aClosingWindowLeavesANameSetWhileItWasOpen() {
        vaultHolding(X);
        Chest a = show(ALEX, openVault.open(ALEX, 2).orElseThrow().vault());
        new RenameVault(vaults, notifier).rename(ALEX, 2, "loot");
        a.items = Y;

        close(SECOND, a);
        runWrites();

        assertThat(stored(SECOND).displayName()).isEqualTo("loot");
        assertThat(stored(SECOND).contents()).isEqualTo(Y);
    }

    @Test
    void aServerWhoseClockIsAheadStillSeesTheWriteAnotherServerMadeAfterIt() {
        vaultHolding(X);
        MutableClock behind = new MutableClock(clock.instant().minusSeconds(5));
        VaultWindows<Chest> survival = new VaultWindows<>(
                new SaveVault(vaults, new RecordingEvents()),
                vaults,
                (owner, items) -> {},
                retries,
                () -> true,
                behind,
                log);
        OpenVault survivalOpen = new OpenVault(
                vaults, new VaultAmountQuota(permissions, 10), new VaultSizeQuota(permissions, 1), charge, behind);

        Chest here = show(ALEX, openVault.open(ALEX, 2).orElseThrow().vault());
        close(SECOND, here);
        runWrites();
        behind.advance(java.time.Duration.ofSeconds(2));
        Chest there = new Chest();
        there.items = survival.claim(
                        ALEX, ALEX, survivalOpen.open(ALEX, 2).orElseThrow().vault(), there)
                .orElseThrow();
        assertThat(there.items).isEqualTo(X);
        there.items = VaultContents.empty();
        survival.release(SECOND, there, there.items).orElseThrow().run();

        Chest again = show(ALEX, openVault.open(ALEX, 2).orElseThrow().vault());

        assertThat(stored(SECOND).lastTouched()).isBefore(clock.instant());
        assertThat(again.items).isEqualTo(VaultContents.empty());
    }

    @Test
    void aWriteThatFailsOnceIsRetriedAndLandsWithoutHandingAnythingBack() {
        vaultHolding(X);
        Chest a = show(ALEX, openVault.open(ALEX, 2).orElseThrow().vault());
        a.items = Y;
        store.failNextWrite();

        close(SECOND, a);
        runWrites();
        assertThat(stored(SECOND).contents()).isEqualTo(X);
        Chest meanwhile = show(ALEX, openVault.open(ALEX, 2).orElseThrow().vault());
        assertThat(meanwhile.items).isEqualTo(Y);
        close(SECOND, meanwhile);
        retries.runAll();
        runWrites();

        assertThat(handedBack).isEmpty();
        assertThat(stored(SECOND).contents()).isEqualTo(Y);
    }

    @Test
    void aFailedWriteIsRetriedUntilItLands() {
        vaultHolding(X);
        Chest a = show(ALEX, openVault.open(ALEX, 2).orElseThrow().vault());
        a.items = Y;
        store.failWrites(2);

        close(SECOND, a);
        runWrites();
        retries.runAll();

        assertThat(handedBack).isEmpty();
        assertThat(stored(SECOND).contents()).isEqualTo(Y);
        assertThat(windows.awaitIdle(java.time.Duration.ZERO)).isTrue();
    }

    @Test
    void aWriteAppliedWithoutAnAnswerIsRecognisedByItsWriterToken() {
        vaultHolding(X);
        Chest a = show(ALEX, openVault.open(ALEX, 2).orElseThrow().vault());
        a.items = Y;
        long before = stored(SECOND).stamp().version();
        store.failNextWriteAfterCommit();

        close(SECOND, a);
        runWrites();
        retries.runAll();

        assertThat(stored(SECOND).stamp().version()).isEqualTo(before + 1);
        assertThat(stored(SECOND).contents()).isEqualTo(Y);
        assertThat(handedBack).isEmpty();
        assertThat(show(ALEX, openVault.open(ALEX, 2).orElseThrow().vault()).items)
                .isEqualTo(Y);
    }

    private VaultWindows<Chest> anotherServer() {
        return anotherServer(new QuietLog());
    }

    private VaultWindows<Chest> anotherServer(QuietLog itsLog) {
        return new VaultWindows<>(
                new SaveVault(vaults, new RecordingEvents()),
                vaults,
                (owner, items) -> handedBack.add("there " + owner.name() + ":" + bytes(items)),
                new QueuedScheduler(),
                () -> true,
                clock,
                itsLog);
    }

    private Chest staffOn(VaultWindows<Chest> server) {
        Chest staff = new Chest();
        staff.items = server.claim(SAM, ALEX, stored(SECOND), staff).orElseThrow();
        return staff;
    }

    private void editOn(VaultWindows<Chest> server, VaultContents expected, VaultContents items) {
        Chest there = new Chest();
        there.items = server.claim(
                        ALEX, ALEX, openVault.open(ALEX, 2).orElseThrow().vault(), there)
                .orElseThrow();
        assertThat(there.items).isEqualTo(expected);
        there.items = items;
        server.release(SECOND, there, there.items).orElseThrow().run();
    }

    @Test
    void aRetryNeverWritesOverWhatAnotherServerWroteAfterTheWriteFailed() {
        vaultHolding(X);
        Chest a = show(ALEX, openVault.open(ALEX, 2).orElseThrow().vault());
        a.items = Y;
        store.failNextWrite();
        close(SECOND, a);
        runWrites();

        editOn(anotherServer(), X, VaultContents.empty());
        retries.runAll();

        assertThat(stored(SECOND).contents()).isEqualTo(VaultContents.empty());
        assertThat(handedBack).isEmpty();
        assertThat(log.warnings()).anySatisfy(line -> assertThat(line).contains("two servers edited"));
        assertThat(log.warnings()).anySatisfy(line -> assertThat(line).contains("vault_items_unwritten"));
        assertThat(windows.unsettled()).containsExactly(ALEX.uuid() + "#2 (not written)");
        assertThat(windows.awaitIdle(java.time.Duration.ZERO)).isTrue();
        assertThat(show(ALEX, openVault.open(ALEX, 2).orElseThrow().vault()).items)
                .isEqualTo(Y);
    }

    @Test
    void aWriteAnotherServerMadeWhileThisOneFailedIsNotTakenForThisOne() {
        vaultHolding(X);
        Chest a = show(ALEX, openVault.open(ALEX, 2).orElseThrow().vault());
        a.items = Y;
        VaultWindows<Chest> survival = anotherServer();
        store.beforeNextWrite(() -> editOn(survival, X, VaultContents.empty()));
        store.failNextWrite();

        close(SECOND, a);
        runWrites();
        retries.runAll();

        assertThat(stored(SECOND).contents()).isEqualTo(VaultContents.empty());
        assertThat(log.warnings()).anySatisfy(line -> assertThat(line).contains("two servers edited"));
        assertThat(windows.unsettled()).containsExactly(ALEX.uuid() + "#2 (not written)");
    }

    @Test
    void aRetryOfAStoppedInstanceNeverWritesOverTheReloadedInstancesWrite() {
        vaultHolding(X);
        Chest a = show(ALEX, openVault.open(ALEX, 2).orElseThrow().vault());
        a.items = Y;
        store.failNextWrite();
        close(SECOND, a);
        runWrites();
        assertThat(windows.awaitIdle(java.time.Duration.ZERO)).isFalse();

        editOn(anotherServer(), X, VaultContents.of(new byte[] {9}));
        retries.runAll();

        assertThat(stored(SECOND).contents()).isEqualTo(VaultContents.of(new byte[] {9}));
        assertThat(handedBack).isEmpty();
        assertThat(log.warnings()).anySatisfy(line -> assertThat(line).contains("two servers edited"));
    }

    @Test
    void theOwnersCloseNeverWritesOverAStaffWriteFromAnotherServerWhileItsWindowWasOpen() {
        vaultHolding(X);
        Chest owner = show(ALEX, openVault.open(ALEX, 2).orElseThrow().vault());
        VaultWindows<Chest> survival = anotherServer();
        Chest staff = staffOn(survival);
        owner.items = Y;
        staff.items = VaultContents.of(new byte[] {9});

        survival.release(SECOND, staff, staff.items).orElseThrow().run();
        close(SECOND, owner);
        runWrites();

        assertThat(stored(SECOND).contents()).isEqualTo(VaultContents.of(new byte[] {9}));
        assertThat(handedBack).isEmpty();
        assertThat(log.warnings()).anySatisfy(line -> assertThat(line).contains("two servers edited"));
        assertThat(log.warnings()).anySatisfy(line -> assertThat(line).contains("vault_items_unwritten"));
        assertThat(windows.unsettled()).containsExactly(ALEX.uuid() + "#2 (not written)");
        assertThat(show(ALEX, openVault.open(ALEX, 2).orElseThrow().vault()).items)
                .isEqualTo(Y);
    }

    @Test
    void aStaffCloseNeverWritesOverTheOwnersWriteFromAnotherServerWhileItsWindowWasOpen() {
        vaultHolding(X);
        QuietLog survivalLog = new QuietLog();
        VaultWindows<Chest> survival = anotherServer(survivalLog);
        Chest staff = staffOn(survival);
        Chest owner = show(ALEX, openVault.open(ALEX, 2).orElseThrow().vault());
        owner.items = Y;
        staff.items = VaultContents.of(new byte[] {9});

        close(SECOND, owner);
        runWrites();
        survival.release(SECOND, staff, staff.items).orElseThrow().run();

        assertThat(stored(SECOND).contents()).isEqualTo(Y);
        assertThat(handedBack).isEmpty();
        assertThat(survivalLog.warnings()).anySatisfy(line -> assertThat(line).contains("two servers edited"));
        assertThat(survival.unsettled()).containsExactly(ALEX.uuid() + "#2 (not written)");
    }

    @Test
    void aWriteThatFailsWhileTheVaultIsGoneHandsTheItemsBackOnce() {
        vaultHolding(X);
        Chest a = show(ALEX, openVault.open(ALEX, 2).orElseThrow().vault());
        a.items = Y;
        deleteVault.delete(ALEX, 2);
        store.failNextWrite();

        close(SECOND, a);
        runWrites();
        retries.runAll();

        assertThat(handedBack).containsExactly("Alex:7");
        assertThat(vaults.find(SECOND)).isEmpty();
    }

    @Test
    void whenEveryRetryFailsTheItemsStayForAReopenAndGoToTheLog() {
        vaultHolding(X);
        Chest a = show(ALEX, openVault.open(ALEX, 2).orElseThrow().vault());
        a.items = Y;
        store.failWrites(100);

        close(SECOND, a);
        runWrites();
        retries.runAll();

        assertThat(handedBack).isEmpty();
        assertThat(log.warnings()).anySatisfy(line -> assertThat(line).contains("vault_items_unwritten"));
        assertThat(windows.unsettled()).containsExactly(ALEX.uuid() + "#2 (not written)");
        assertThat(windows.awaitIdle(java.time.Duration.ZERO)).isTrue();
        assertThat(show(ALEX, openVault.open(ALEX, 2).orElseThrow().vault()).items)
                .isEqualTo(Y);
    }

    @Test
    void theStopWaitsUntilEveryWindowIsClosedAndEveryWriteHasLanded() {
        vaultHolding(X);
        Chest a = show(ALEX, openVault.open(ALEX, 2).orElseThrow().vault());
        assertThat(windows.awaitIdle(java.time.Duration.ZERO)).isFalse();

        close(SECOND, a);
        assertThat(windows.awaitIdle(java.time.Duration.ZERO)).isFalse();
        runWrites();

        assertThat(windows.awaitIdle(java.time.Duration.ZERO)).isTrue();
    }

    @Test
    void aPeersChangeDropsALandedWriteButNeverOneStillOnItsWay() {
        vaultHolding(X);
        Chest a = show(ALEX, openVault.open(ALEX, 2).orElseThrow().vault());
        a.items = Y;
        Vault readBefore = openVault.open(ALEX, 2).orElseThrow().vault();
        close(SECOND, a);

        windows.forget(SECOND);
        Chest b = show(ALEX, readBefore);

        assertThat(b.items).isEqualTo(Y);
    }

    @Test
    void anotherViewerIsRefusedWhileTheVaultIsOpen() {
        Vault bought = openVault.open(ALEX, 1).orElseThrow().vault();
        assertThat(tryShow(ALEX, bought)).isPresent();

        assertThat(tryShow(SAM, bought)).isEmpty();
        assertThat(windows.count()).isEqualTo(1);
    }

    @Test
    void aViewerWhoLeftWithoutSeeingTheirWindowFreesTheVaultAndItsItemsAreWritten() {
        Vault bought = openVault.open(ALEX, 1).orElseThrow().vault();
        Chest staff = show(SAM, bought);
        staff.items = X;
        assertThat(tryShow(ALEX, bought)).isEmpty();

        windows.releaseLeft(
                        SAM.uuid(), chest -> false, chest -> chest.items, chest -> chest.items = VaultContents.empty())
                .forEach(Runnable::run);

        assertThat(windows.count()).isZero();
        assertThat(stored(VaultId.of(ALEX, 1)).contents()).isEqualTo(X);
        Chest owner = show(ALEX, openVault.open(ALEX, 1).orElseThrow().vault());
        assertThat(owner.items).isEqualTo(X);
    }

    @Test
    void aWindowStillLookedAtKeepsItsClaimWhenItsViewerLeaves() {
        Vault bought = openVault.open(ALEX, 1).orElseThrow().vault();
        show(SAM, bought);

        assertThat(windows.releaseLeft(
                        SAM.uuid(), chest -> true, chest -> chest.items, chest -> chest.items = VaultContents.empty()))
                .isEmpty();

        assertThat(tryShow(ALEX, bought)).isEmpty();
        assertThat(windows.count()).isEqualTo(1);
    }

    @Test
    void onlyTheLeavingViewersWindowsAreReleased() {
        Vault bought = openVault.open(ALEX, 1).orElseThrow().vault();
        show(ALEX, bought);

        assertThat(windows.releaseLeft(
                        SAM.uuid(), chest -> false, chest -> chest.items, chest -> chest.items = VaultContents.empty()))
                .isEmpty();

        assertThat(tryShow(SAM, bought)).isEmpty();
    }

    @Test
    void theViewerHoldingAVaultCannotOpenASecondWindowOfItWhileTheFirstHoldsIt() {
        Vault bought = openVault.open(ALEX, 1).orElseThrow().vault();
        Chest a = show(ALEX, bought);
        a.items = X;

        assertThat(tryShow(ALEX, openVault.open(ALEX, 1).orElseThrow().vault())).isEmpty();

        assertThat(windows.count()).isEqualTo(1);
        assertThat(windows.holder(VaultId.of(ALEX, 1)).orElseThrow().window()).isSameAs(a);
        assertThat(a.items).isEqualTo(X);
    }

    @Test
    void reopeningClosesTheOldWindowFirstSoWhatWasPutInItIsInTheNewOneAndWrittenOnce() {
        VaultId id = VaultId.of(ALEX, 1);
        Vault bought = openVault.open(ALEX, 1).orElseThrow().vault();
        Chest a = show(ALEX, bought);
        a.items = X;
        Vault readBeforeTheClose = openVault.open(ALEX, 1).orElseThrow().vault();

        close(id, a);
        Chest b = show(ALEX, readBeforeTheClose);
        runWrites();
        assertThat(b.items).isEqualTo(X);
        assertThat(stored(id).contents()).isEqualTo(X);

        b.items = Y;
        close(id, b);
        runWrites();

        assertThat(stored(id).contents()).isEqualTo(Y);
        assertThat(windows.count()).isZero();
        assertThat(handedBack).isEmpty();
        assertThat(windows.unsettled()).isEmpty();
    }

    @Test
    void aWindowReleasedWhenItsViewerLeftIsEmptiedOfWhatWasWritten() {
        Vault bought = openVault.open(ALEX, 1).orElseThrow().vault();
        Chest staff = show(SAM, bought);
        staff.items = X;

        windows.releaseLeft(
                        SAM.uuid(), chest -> false, chest -> chest.items, chest -> chest.items = VaultContents.empty())
                .forEach(Runnable::run);

        assertThat(staff.items).isEqualTo(VaultContents.empty());
        assertThat(stored(VaultId.of(ALEX, 1)).contents()).isEqualTo(X);
    }

    @Test
    void everyHeldWindowIsListedForTheModuleStop() {
        Chest a = show(ALEX, openVault.open(ALEX, 1).orElseThrow().vault());
        a.items = X;
        deleteVault.delete(ALEX, 1);

        for (VaultWindows.Window<Chest> window : windows.held()) {
            windows.release(window.vault().id(), window.window(), window.window().items)
                    .ifPresent(Runnable::run);
        }

        assertThat(handedBack).containsExactly("Alex:42");
        assertThat(windows.count()).isZero();
    }

    @Test
    void aStaffWindowKeepsItsItemsInTheVaultEvenAfterADelete() {
        Vault bought = openVault.open(ALEX, 1).orElseThrow().vault();
        Chest staff = show(SAM, bought);
        staff.items = X;
        deleteVault.delete(ALEX, 1);

        close(VaultId.of(ALEX, 1), staff);
        runWrites();

        assertThat(handedBack).isEmpty();
        Vault kept = stored(VaultId.of(ALEX, 1));
        assertThat(kept.contents()).isEqualTo(X);
        assertThat(kept.paid()).isEmpty();
    }

    private static final class NoAudit implements VaultAudit {

        @Override
        public void adminOpened(PlayerRef actor, PlayerRef owner, UUID ownerUuid, int index) {}

        @Override
        public void adminDeleted(PlayerRef actor, PlayerRef owner, UUID ownerUuid, int index) {}

        @Override
        public void purged(int count) {}
    }
}
