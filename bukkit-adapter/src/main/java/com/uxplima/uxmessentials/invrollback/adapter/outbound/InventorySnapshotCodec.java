package com.uxplima.uxmessentials.invrollback.adapter.outbound;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.IntConsumer;

import org.bukkit.inventory.ItemStack;

import com.uxplima.uxmessentials.shared.adapter.outbound.PayloadLimits;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.shared.domain.WorldRef;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class InventorySnapshotCodec {

    private static final int END_OF_SECTION = -1;

    private static final int LOCATION_FORMAT_MARKER = 0xC0DE_0001;

    private static final int FORMAT_VERSION = 1;

    private static final int ARMOR_START = 36;

    private static final int OFFHAND_SLOT = 40;

    private static final ItemStack[] EMPTY = new ItemStack[0];

    private InventorySnapshotCodec() {}

    public static byte[] encode(@Nullable ItemStack[] contents, @Nullable ItemStack @Nullable [] enderChest) {
        return encode(contents, enderChest, null);
    }

    public static byte[] encode(
            @Nullable ItemStack[] contents, @Nullable ItemStack @Nullable [] enderChest, @Nullable Position location) {
        Objects.requireNonNull(contents, "contents");
        try (ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                DataOutputStream out = new DataOutputStream(bytes)) {
            out.writeInt(LOCATION_FORMAT_MARKER);
            out.writeInt(FORMAT_VERSION);
            writeLocation(out, location);
            writeSection(out, contents);
            writeSection(out, enderChest == null ? EMPTY : enderChest);
            return bytes.toByteArray();
        } catch (IOException io) {
            throw new UncheckedIOException("inventory snapshot could not be serialized", io);
        }
    }

    public static Decoded decode(byte[] payload) {
        Objects.requireNonNull(payload, "payload");
        if (payload.length == 0) {
            return new Decoded(EMPTY, EMPTY, Optional.empty());
        }
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(payload))) {
            int first = in.readInt();
            Optional<Position> location = Optional.empty();
            int mainLength = first;
            if (first == LOCATION_FORMAT_MARKER) {
                in.readInt();
                location = Optional.ofNullable(readLocation(in));
                mainLength = in.readInt();
            }
            ItemStack[] contents = readSection(in, mainLength);
            ItemStack[] enderChest = readSection(in, in.readInt());
            return new Decoded(contents, enderChest, location);
        } catch (IOException io) {
            throw new UncheckedIOException("inventory snapshot could not be deserialized", io);
        }
    }

    public static Summary summarize(byte[] payload) {
        Objects.requireNonNull(payload, "payload");
        if (payload.length == 0) {
            return Summary.empty();
        }
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(payload))) {
            int first = in.readInt();
            Optional<Position> location = Optional.empty();
            if (first == LOCATION_FORMAT_MARKER) {
                in.readInt();
                location = Optional.ofNullable(readLocation(in));
                in.readInt();
            }
            int[] main = new int[3];
            walkSection(in, slot -> bucket(main, slot));
            int[] ender = new int[1];
            in.readInt();
            walkSection(in, slot -> ender[0]++);
            return new Summary(location, main[0], main[1], main[2], ender[0]);
        } catch (IOException io) {
            throw new UncheckedIOException("inventory snapshot could not be summarized", io);
        }
    }

    private static void writeLocation(DataOutputStream out, @Nullable Position location) throws IOException {
        if (location == null) {
            out.writeBoolean(false);
            return;
        }
        WorldRef world = location.world();
        out.writeBoolean(true);
        out.writeLong(world.uid().getMostSignificantBits());
        out.writeLong(world.uid().getLeastSignificantBits());
        out.writeUTF(world.name());
        out.writeDouble(location.x());
        out.writeDouble(location.y());
        out.writeDouble(location.z());
        out.writeFloat(location.yaw());
        out.writeFloat(location.pitch());
    }

    private static @Nullable Position readLocation(DataInputStream in) throws IOException {
        if (!in.readBoolean()) {
            return null;
        }
        UUID uid = new UUID(in.readLong(), in.readLong());
        String world = in.readUTF();
        double x = in.readDouble();
        double y = in.readDouble();
        double z = in.readDouble();
        float yaw = in.readFloat();
        float pitch = in.readFloat();
        return new Position(new WorldRef(uid, world), x, y, z, yaw, pitch);
    }

    private static void writeSection(DataOutputStream out, @Nullable ItemStack[] slots) throws IOException {
        out.writeInt(slots.length);
        for (int slot = 0; slot < slots.length; slot++) {
            writeSlot(out, slot, slots[slot]);
        }
        out.writeInt(END_OF_SECTION);
    }

    private static void writeSlot(DataOutputStream out, int slot, @Nullable ItemStack stack) throws IOException {
        if (stack == null || stack.getType().isAir()) {
            return;
        }
        byte[] item = stack.serializeAsBytes();
        out.writeInt(slot);
        out.writeInt(item.length);
        out.write(item);
    }

    private static ItemStack[] readSection(DataInputStream in, int rawLength) throws IOException {
        ItemStack[] slots = new ItemStack[PayloadLimits.slots(rawLength)];
        int slot;
        while ((slot = in.readInt()) != END_OF_SECTION) {
            byte[] item = PayloadLimits.readItemBytes(in);
            if (slot >= 0 && slot < slots.length) {
                slots[slot] = ItemStack.deserializeBytes(item);
            }
        }
        return slots;
    }

    private static void walkSection(DataInputStream in, IntConsumer onSlot) throws IOException {
        int slot;
        while ((slot = in.readInt()) != END_OF_SECTION) {
            PayloadLimits.readItemBytes(in);
            if (slot >= 0) {
                onSlot.accept(slot);
            }
        }
    }

    private static void bucket(int[] counts, int slot) {
        if (slot >= ARMOR_START && slot < OFFHAND_SLOT) {
            counts[1]++;
        } else if (slot == OFFHAND_SLOT) {
            counts[2]++;
        } else {
            counts[0]++;
        }
    }

    public static final class Decoded {

        private final ItemStack[] contents;
        private final ItemStack[] enderChest;
        private final Optional<Position> location;

        Decoded(ItemStack[] contents, ItemStack[] enderChest, Optional<Position> location) {
            this.contents = contents;
            this.enderChest = enderChest;
            this.location = Objects.requireNonNull(location, "location");
        }

        public ItemStack[] contents() {
            return contents;
        }

        public ItemStack[] enderChest() {
            return enderChest;
        }

        public Optional<Position> location() {
            return location;
        }
    }

    public record Summary(Optional<Position> location, int items, int armor, int offhand, int ender) {

        public Summary {
            Objects.requireNonNull(location, "location");
        }

        static Summary empty() {
            return new Summary(Optional.empty(), 0, 0, 0, 0);
        }

        public int carriedItems() {
            return items + offhand;
        }
    }
}
