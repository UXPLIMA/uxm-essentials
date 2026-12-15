package com.uxplima.uxmessentials.playerstate.adapter.outbound.playerdata;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.AccessDeniedException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Predicate;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

import com.uxplima.uxmessentials.playerstate.adapter.outbound.playerdata.RawNbt.Entry;

public final class PlayerDataFiles {

    private static final String DATA_VERSION = "DataVersion";
    private static final int STRIPES = 64;

    private static final int MOVE_ATTEMPTS = 10;

    private static final ReentrantLock[] LOCKS = newLocks();

    private final Path directory;
    private final PlayerPresence presence;

    public PlayerDataFiles(Path directory, PlayerPresence presence) {
        this.directory = Objects.requireNonNull(directory, "directory");
        this.presence = Objects.requireNonNull(presence, "presence");
    }

    public sealed interface Read permits Found, Refused {}

    public record Found(StoredSlots slots) implements Read {}

    public record Refused(SaveOutcome reason) implements Read {}

    public boolean admit(UUID player, Duration wait) throws InterruptedException {
        ReentrantLock lock = lockOf(player);
        if (!lock.tryLock(wait.toNanos(), TimeUnit.NANOSECONDS)) {
            return false;
        }
        try {
            presence.joining(player);
            return true;
        } finally {
            lock.unlock();
        }
    }

    public Read read(UUID player, ContainerLayout layout) throws IOException {
        ReentrantLock lock = lockOf(player);
        lock.lock();
        try {
            if (presence.present(player)) {
                return new Refused(SaveOutcome.PLAYER_PRESENT);
            }
            Path file = file(player);
            if (!Files.isRegularFile(file)) {
                return new Refused(SaveOutcome.NO_DATA);
            }
            RawNbt.Root root = load(file);
            return new Found(new StoredSlots(dataVersion(root), layout.slots(root.entries())));
        } finally {
            lock.unlock();
        }
    }

    public SaveResult write(UUID player, ContainerLayout layout, StoredSlots seen, List<SlotWrite> writes)
            throws IOException {
        return write(player, layout, seen, writes, conflicts -> false);
    }

    public SaveResult write(
            UUID player,
            ContainerLayout layout,
            StoredSlots seen,
            List<SlotWrite> writes,
            Predicate<Set<Integer>> partly)
            throws IOException {
        ReentrantLock lock = lockOf(player);
        lock.lock();
        try {
            if (presence.present(player)) {
                return SaveResult.of(SaveOutcome.PLAYER_PRESENT);
            }
            Path file = file(player);
            if (!Files.isRegularFile(file)) {
                return SaveResult.of(SaveOutcome.NO_DATA);
            }
            RawNbt.Root root = load(file);
            Set<Integer> conflicts = new HashSet<>();
            if (dataVersion(root) != seen.dataVersion()) {
                writes.forEach(write -> conflicts.add(write.slot()));
                return new SaveResult(SaveOutcome.CHANGED, conflicts);
            }
            Map<Integer, TagPayload> now = layout.slots(root.entries());
            List<SlotWrite> clean = new ArrayList<>();
            for (SlotWrite write : writes) {
                if (Objects.equals(now.get(write.slot()), seen.slot(write.slot()))) {
                    clean.add(write);
                } else {
                    conflicts.add(write.slot());
                }
            }
            if (!conflicts.isEmpty() && !partly.test(Set.copyOf(conflicts))) {
                return new SaveResult(SaveOutcome.CHANGED, conflicts);
            }
            if (!clean.isEmpty()) {
                replace(player, file, new RawNbt.Root(root.name(), layout.apply(root.entries(), clean)));
            }
            return new SaveResult(SaveOutcome.SAVED, conflicts);
        } finally {
            lock.unlock();
        }
    }

    private void replace(UUID player, Path file, RawNbt.Root root) throws IOException {
        ByteArrayOutputStream compressed = new ByteArrayOutputStream();
        try (GZIPOutputStream gzip = new GZIPOutputStream(compressed)) {
            gzip.write(RawNbt.root(root));
        }
        Path temporary = Files.createTempFile(directory, player + "-", ".dat");
        try {
            try (FileChannel channel = FileChannel.open(temporary, StandardOpenOption.WRITE)) {
                ByteBuffer bytes = ByteBuffer.wrap(compressed.toByteArray());
                while (bytes.hasRemaining()) {
                    channel.write(bytes);
                }
                channel.force(true);
            }
            Files.copy(file, directory.resolve(player + ".dat_old"), StandardCopyOption.REPLACE_EXISTING);
            moveOver(temporary, file);
            forceDirectory();
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private static void moveOver(Path source, Path target) throws IOException {
        for (int attempt = 1; ; attempt++) {
            try {
                Files.move(source, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                return;
            } catch (AtomicMoveNotSupportedException unsupported) {
                Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);
                return;
            } catch (AccessDeniedException held) {
                if (attempt >= MOVE_ATTEMPTS) {
                    throw held;
                }
            }
        }
    }

    private void forceDirectory() {
        try (FileChannel channel = FileChannel.open(directory, StandardOpenOption.READ)) {
            channel.force(true);
        } catch (IOException unsupported) {
            // ignored
        }
    }

    private static RawNbt.Root load(Path file) throws IOException {
        try (InputStream in = new GZIPInputStream(Files.newInputStream(file))) {
            return RawNbt.root(in.readAllBytes());
        }
    }

    private static int dataVersion(RawNbt.Root root) throws IOException {
        for (Entry entry : root.entries()) {
            if (entry.name().equals(DATA_VERSION)) {
                return entry.type() == RawNbt.INT
                        ? (int) RawNbt.number(entry.type(), entry.payload())
                        : StoredSlots.NO_VERSION;
            }
        }
        return StoredSlots.NO_VERSION;
    }

    private Path file(UUID player) {
        return directory.resolve(player + ".dat");
    }

    static ReentrantLock lockOf(UUID player) {
        return LOCKS[Math.floorMod(player.hashCode(), STRIPES)];
    }

    private static ReentrantLock[] newLocks() {
        ReentrantLock[] locks = new ReentrantLock[STRIPES];
        for (int i = 0; i < STRIPES; i++) {
            locks[i] = new ReentrantLock();
        }
        return locks;
    }
}
