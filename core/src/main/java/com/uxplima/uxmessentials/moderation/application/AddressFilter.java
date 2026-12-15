package com.uxplima.uxmessentials.moderation.application;

import java.net.InetAddress;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.application.RelayAddresses;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.domain.AddressRange;

public final class AddressFilter {

    public static final AddressFilter DEFAULT = new AddressFilter(List.of(), RelayAddresses.LOOPBACK);

    private static final AddressRange CARRIER_NAT =
            AddressRange.parse("100.64.0.0/10").orElseThrow();
    private static final AddressRange UNIQUE_LOCAL =
            AddressRange.parse("fc00::/7").orElseThrow();

    private final List<AddressRange> ignored;
    private final RelayAddresses relays;

    private AddressFilter(List<AddressRange> ignored, RelayAddresses relays) {
        this.ignored = List.copyOf(ignored);
        this.relays = relays;
    }

    public static AddressFilter of(List<String> entries, Logger log) {
        return of(entries, RelayAddresses.LOOPBACK, log);
    }

    public static AddressFilter of(List<String> entries, RelayAddresses relays, Logger log) {
        Objects.requireNonNull(entries, "entries");
        Objects.requireNonNull(relays, "relays");
        Objects.requireNonNull(log, "log");
        List<AddressRange> ranges = new ArrayList<>();
        for (String entry : entries) {
            Optional<AddressRange> range = AddressRange.parse(entry);
            if (range.isPresent()) {
                ranges.add(range.get());
            } else {
                log.warn(
                        "event=case_variant_address_ignored_unreadable entry={} expected=address|address/prefix",
                        entry);
            }
        }
        return new AddressFilter(ranges, relays);
    }

    public boolean counts(String address) {
        Objects.requireNonNull(address, "address");
        Optional<InetAddress> parsed = AddressRange.literal(address);
        if (parsed.isEmpty() || relays.isRelay(address)) {
            return false;
        }
        InetAddress ip = parsed.get();
        if (ip.isLoopbackAddress()
                || ip.isAnyLocalAddress()
                || ip.isLinkLocalAddress()
                || ip.isSiteLocalAddress()
                || ip.isMulticastAddress()
                || CARRIER_NAT.contains(ip)
                || UNIQUE_LOCAL.contains(ip)) {
            return false;
        }
        for (AddressRange range : ignored) {
            if (range.contains(ip)) {
                return false;
            }
        }
        return true;
    }
}
