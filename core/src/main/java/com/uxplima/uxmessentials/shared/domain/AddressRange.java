package com.uxplima.uxmessentials.shared.domain;

import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.util.Objects;
import java.util.Optional;

public final class AddressRange {

    private final InetAddress base;
    private final byte[] network;
    private final int prefix;

    private AddressRange(InetAddress base, int prefix) {
        this.base = base;
        this.network = base.getAddress();
        this.prefix = prefix;
    }

    public static Optional<AddressRange> parse(String entry) {
        Objects.requireNonNull(entry, "entry");
        String text = entry.strip();
        int slash = text.indexOf('/');
        Optional<InetAddress> base = literal(slash < 0 ? text : text.substring(0, slash));
        if (base.isEmpty()) {
            return Optional.empty();
        }
        byte[] bytes = base.get().getAddress();
        int bits = bytes.length * 8;
        int prefix = bits;
        if (slash >= 0) {
            try {
                prefix = Integer.parseInt(text.substring(slash + 1));
            } catch (NumberFormatException notANumber) {
                return Optional.empty();
            }
        }
        return prefix < 0 || prefix > bits ? Optional.empty() : Optional.of(new AddressRange(base.get(), prefix));
    }

    public static Optional<InetAddress> literal(String address) {
        Objects.requireNonNull(address, "address");
        try {
            return Optional.of(InetAddress.ofLiteral(address.strip()));
        } catch (IllegalArgumentException notALiteral) {
            return Optional.empty();
        }
    }

    public Optional<String> single() {
        return prefix == network.length * 8 ? Optional.of(base.getHostAddress()) : Optional.empty();
    }

    public boolean contains(InetAddress address) {
        Objects.requireNonNull(address, "address");
        byte[] bytes = address.getAddress();
        if (bytes.length != network.length
                || (address instanceof Inet4Address) != (network.length == 4)
                || (address instanceof Inet6Address) != (network.length == 16)) {
            return false;
        }
        int whole = prefix / 8;
        for (int i = 0; i < whole; i++) {
            if (bytes[i] != network[i]) {
                return false;
            }
        }
        int rest = prefix % 8;
        if (rest == 0) {
            return true;
        }
        int mask = (0xff << (8 - rest)) & 0xff;
        return (bytes[whole] & mask) == (network[whole] & mask);
    }
}
