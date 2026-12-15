package com.uxplima.uxmessentials.staff.adapter.outbound;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;

import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import com.uxplima.uxmessentials.shared.adapter.outbound.PayloadLimits;
import com.uxplima.uxmessentials.staff.domain.LoadoutBlob;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
final class StaffEffectCodec {

    private StaffEffectCodec() {}

    static LoadoutBlob encode(Collection<PotionEffect> effects) {
        Objects.requireNonNull(effects, "effects");
        if (effects.isEmpty()) {
            return LoadoutBlob.empty();
        }
        try (ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                DataOutputStream out = new DataOutputStream(bytes)) {
            out.writeInt(effects.size());
            for (PotionEffect effect : effects) {
                writeEffect(out, effect);
            }
            return LoadoutBlob.of(bytes.toByteArray());
        } catch (IOException io) {
            throw new UncheckedIOException("staff loadout potion effects could not be serialized", io);
        }
    }

    static List<PotionEffect> decode(LoadoutBlob blob) {
        Objects.requireNonNull(blob, "blob");
        if (blob.isEmpty()) {
            return List.of();
        }
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(blob.bytes()))) {
            int count = PayloadLimits.entries(in.readInt());
            List<PotionEffect> effects = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                PotionEffect effect = readEffect(in);
                if (effect != null) {
                    effects.add(effect);
                }
            }
            return List.copyOf(effects);
        } catch (IOException io) {
            throw new UncheckedIOException("staff loadout potion effects could not be deserialized", io);
        }
    }

    private static void writeEffect(DataOutputStream out, PotionEffect effect) throws IOException {
        out.writeUTF(effect.getType().getKey().toString());
        out.writeInt(effect.getDuration());
        out.writeInt(effect.getAmplifier());
        out.writeBoolean(effect.isAmbient());
        out.writeBoolean(effect.hasParticles());
        out.writeBoolean(effect.hasIcon());
    }

    private static @Nullable PotionEffect readEffect(DataInputStream in) throws IOException {
        String key = in.readUTF();
        int duration = in.readInt();
        int amplifier = in.readInt();
        boolean ambient = in.readBoolean();
        boolean particles = in.readBoolean();
        boolean icon = in.readBoolean();
        NamespacedKey namespaced = NamespacedKey.fromString(key);
        if (namespaced == null) {
            return null;
        }
        PotionEffectType type = Registry.EFFECT.get(namespaced);
        if (type == null) {
            return null;
        }
        return new PotionEffect(type, duration, amplifier, ambient, particles, icon);
    }
}
