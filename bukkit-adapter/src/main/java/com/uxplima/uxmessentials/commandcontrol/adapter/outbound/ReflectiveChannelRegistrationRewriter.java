package com.uxplima.uxmessentials.commandcontrol.adapter.outbound;

import java.io.ByteArrayOutputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import com.uxplima.uxmessentials.commandcontrol.domain.ChannelHidePolicy;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmlib.pipeline.PacketVerdict;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class ReflectiveChannelRegistrationRewriter implements ChannelRegistrationRewriter {

    private static final String PACKET_SIMPLE_NAME = "ClientboundCustomPayloadPacket";
    private static final String REGISTER_ID = "minecraft:register";
    private static final String UNREGISTER_ID = "minecraft:unregister";
    private static final int CHANNEL_SEPARATOR = 0;

    private final Logger log;
    private volatile boolean warned;

    public ReflectiveChannelRegistrationRewriter(Logger log) {
        this.log = Objects.requireNonNull(log, "log");
    }

    @Override
    public PacketVerdict rewrite(Object outboundPacket, ChannelHidePolicy policy) {
        Objects.requireNonNull(outboundPacket, "outboundPacket");
        Objects.requireNonNull(policy, "policy");
        if (!policy.isEnabled() || !outboundPacket.getClass().getSimpleName().equals(PACKET_SIMPLE_NAME)) {
            return PacketVerdict.pass();
        }
        try {
            return rewriteRegistration(outboundPacket, policy);
        } catch (ReflectiveOperationException | RuntimeException failure) {
            warnOnce(failure);
            return PacketVerdict.pass();
        }
    }

    private PacketVerdict rewriteRegistration(Object packet, ChannelHidePolicy policy)
            throws ReflectiveOperationException {
        Object payload = invokeAccessor(packet, "payload");
        if (payload == null) {
            return PacketVerdict.pass();
        }
        String channelId = payloadChannelId(payload);
        if (channelId == null || !isRegistration(channelId)) {
            return PacketVerdict.pass();
        }
        byte[] data = payloadData(payload);
        if (data == null) {
            return PacketVerdict.pass();
        }
        List<String> channels = splitChannels(data);
        List<String> kept = policy.filter(channels);
        if (kept.size() == channels.size()) {
            return PacketVerdict.pass();
        }
        if (kept.isEmpty()) {
            return PacketVerdict.cancel();
        }
        Object rebuilt = rebuildPacket(packet, payload, joinChannels(kept));
        return rebuilt == null ? PacketVerdict.pass() : PacketVerdict.rewrite(rebuilt);
    }

    private static boolean isRegistration(String channelId) {
        return channelId.equalsIgnoreCase(REGISTER_ID) || channelId.equalsIgnoreCase(UNREGISTER_ID);
    }

    private static @Nullable String payloadChannelId(Object payload) throws ReflectiveOperationException {
        Object id = invokeAccessor(payload, "id");
        if (id != null) {
            return id.toString();
        }
        Object type = invokeAccessor(payload, "type");
        if (type == null) {
            return null;
        }
        Object typeId = invokeAccessor(type, "id");
        return typeId == null ? null : typeId.toString();
    }

    private static byte @Nullable [] payloadData(Object payload) {
        Object raw = readDataMember(payload);
        if (raw instanceof ByteBuf buffer) {
            ByteBuf copy = buffer.duplicate();
            byte[] bytes = new byte[copy.readableBytes()];
            copy.readBytes(bytes);
            return bytes;
        }
        return raw instanceof byte[] bytes ? bytes.clone() : null;
    }

    private static @Nullable Object readDataMember(Object payload) {
        try {
            Object viaAccessor = invokeAccessor(payload, "data");
            if (viaAccessor != null) {
                return viaAccessor;
            }
        } catch (ReflectiveOperationException ignored) {
            // No data() accessor on this build; fall through to a field scan.
        }
        for (Field field : payload.getClass().getDeclaredFields()) {
            if (ByteBuf.class.isAssignableFrom(field.getType()) || field.getType() == byte[].class) {
                try {
                    field.setAccessible(true);
                    return field.get(payload);
                } catch (ReflectiveOperationException ignored) {
                    return null;
                }
            }
        }
        return null;
    }

    private @Nullable Object rebuildPacket(Object packet, Object payload, byte[] channelBytes)
            throws ReflectiveOperationException {
        Object id = invokeAccessor(payload, "id");
        if (id == null) {
            return null;
        }
        Object newPayload = rebuildPayload(payload, id, channelBytes);
        if (newPayload == null) {
            return null;
        }
        Constructor<?> packetCtor = singleArgConstructor(packet.getClass());
        return packetCtor == null ? null : packetCtor.newInstance(newPayload);
    }

    private static @Nullable Object rebuildPayload(Object payload, Object id, byte[] channelBytes)
            throws ReflectiveOperationException {
        for (Constructor<?> ctor : payload.getClass().getDeclaredConstructors()) {
            Class<?>[] params = ctor.getParameterTypes();
            if (params.length != 2 || !params[0].isInstance(id)) {
                continue;
            }
            ctor.setAccessible(true);
            if (ByteBuf.class.isAssignableFrom(params[1])) {
                return ctor.newInstance(id, Unpooled.wrappedBuffer(channelBytes));
            }
            if (params[1] == byte[].class) {
                return ctor.newInstance(id, channelBytes);
            }
        }
        return null;
    }

    private static @Nullable Constructor<?> singleArgConstructor(Class<?> type) {
        for (Constructor<?> ctor : type.getDeclaredConstructors()) {
            if (ctor.getParameterCount() == 1) {
                ctor.setAccessible(true);
                return ctor;
            }
        }
        return null;
    }

    private static List<String> splitChannels(byte[] data) {
        List<String> channels = new ArrayList<>();
        int start = 0;
        for (int i = 0; i <= data.length; i++) {
            if (i == data.length || data[i] == CHANNEL_SEPARATOR) {
                if (i > start) {
                    channels.add(new String(data, start, i - start, StandardCharsets.UTF_8));
                }
                start = i + 1;
            }
        }
        return channels;
    }

    private static byte[] joinChannels(List<String> channels) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (int i = 0; i < channels.size(); i++) {
            if (i > 0) {
                out.write(CHANNEL_SEPARATOR);
            }
            byte[] name = channels.get(i).getBytes(StandardCharsets.UTF_8);
            out.write(name, 0, name.length);
        }
        return out.toByteArray();
    }

    private static @Nullable Object invokeAccessor(Object target, String name) throws ReflectiveOperationException {
        Method method;
        try {
            method = target.getClass().getMethod(name);
        } catch (NoSuchMethodException absent) {
            return null;
        }
        method.setAccessible(true);
        return method.invoke(target);
    }

    private void warnOnce(Throwable failure) {
        if (!warned) {
            warned = true;
            log.warn("plugin-channel hider could not read/rewrite a channel-registration packet on this server "
                    + "build; leaving channel lists unfiltered (pass-through). Cause: " + failure);
        }
    }
}
