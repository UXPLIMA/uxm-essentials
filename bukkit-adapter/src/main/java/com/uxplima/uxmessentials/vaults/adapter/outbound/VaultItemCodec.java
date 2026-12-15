package com.uxplima.uxmessentials.vaults.adapter.outbound;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Objects;

import org.bukkit.inventory.ItemStack;

import com.uxplima.uxmessentials.shared.adapter.outbound.PayloadLimits;
import com.uxplima.uxmessentials.vaults.domain.VaultContents;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class VaultItemCodec {

    private VaultItemCodec() {}

    public static VaultContents encode(@Nullable ItemStack[] contents) {
        Objects.requireNonNull(contents, "contents");
        if (isEmpty(contents)) {
            return VaultContents.empty();
        }
        try (ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                DataOutputStream out = new DataOutputStream(bytes)) {
            out.writeInt(contents.length);
            for (int slot = 0; slot < contents.length; slot++) {
                writeSlot(out, slot, contents[slot]);
            }
            out.writeInt(-1);
            return VaultContents.of(bytes.toByteArray());
        } catch (IOException io) {
            throw new UncheckedIOException("vault contents could not be serialized", io);
        }
    }

    public static ItemStack[] decode(VaultContents contents, int size) {
        Objects.requireNonNull(contents, "contents");
        if (size < 0) {
            throw new IllegalArgumentException("size must not be negative: " + size);
        }
        ItemStack[] slots = new ItemStack[size];
        contents.payload().ifPresent(payload -> readInto(payload, slots));
        return slots;
    }

    public static ItemStack[] decodeAll(VaultContents contents) {
        Objects.requireNonNull(contents, "contents");
        return contents.payload().map(VaultItemCodec::readAll).orElseGet(() -> new ItemStack[0]);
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

    private static void readInto(byte[] payload, ItemStack[] slots) {
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(payload))) {
            in.readInt();
            int slot;
            while ((slot = in.readInt()) != -1) {
                byte[] item = PayloadLimits.readItemBytes(in);
                if (slot >= 0 && slot < slots.length) {
                    slots[slot] = ItemStack.deserializeBytes(item);
                }
            }
        } catch (IOException io) {
            throw new UncheckedIOException("vault contents could not be deserialized", io);
        }
    }

    private static ItemStack[] readAll(byte[] payload) {
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(payload))) {
            int stored = PayloadLimits.slots(in.readInt());
            ItemStack[] slots = new ItemStack[stored];
            int slot;
            while ((slot = in.readInt()) != -1) {
                byte[] item = PayloadLimits.readItemBytes(in);
                if (slot >= 0 && slot < slots.length) {
                    slots[slot] = ItemStack.deserializeBytes(item);
                }
            }
            return slots;
        } catch (IOException io) {
            throw new UncheckedIOException("vault contents could not be deserialized", io);
        }
    }

    private static boolean isEmpty(@Nullable ItemStack[] contents) {
        for (ItemStack stack : contents) {
            if (stack != null && !stack.getType().isAir()) {
                return false;
            }
        }
        return true;
    }
}
