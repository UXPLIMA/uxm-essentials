package com.uxplima.uxmessentials.shared.application;

import java.net.InetAddress;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.domain.AddressRange;

public final class RelayAddresses {

    public static final RelayAddresses LOOPBACK = new RelayAddresses(List.of());

    private static final List<String> LOOPBACK_FORMS = List.of("127.0.0.1", "0:0:0:0:0:0:0:1");

    private final List<AddressRange> listed;

    private RelayAddresses(List<AddressRange> listed) {
        this.listed = List.copyOf(listed);
    }

    public static RelayAddresses of(List<String> entries, Logger log) {
        Objects.requireNonNull(entries, "entries");
        Objects.requireNonNull(log, "log");
        List<AddressRange> ranges = new ArrayList<>();
        for (String entry : entries) {
            Optional<AddressRange> range = AddressRange.parse(entry);
            if (range.isPresent()) {
                ranges.add(range.get());
            } else {
                log.warn("event=relay_address_unreadable entry={} expected=address|address/prefix", entry);
            }
        }
        return new RelayAddresses(ranges);
    }

    public boolean listed() {
        return !listed.isEmpty();
    }

    public boolean isRelay(String address) {
        Objects.requireNonNull(address, "address");
        Optional<InetAddress> parsed = AddressRange.literal(address);
        if (parsed.isEmpty()) {
            return false;
        }
        InetAddress ip = parsed.get();
        if (ip.isLoopbackAddress() || ip.isAnyLocalAddress()) {
            return true;
        }
        for (AddressRange range : listed) {
            if (range.contains(ip)) {
                return true;
            }
        }
        return false;
    }

    public Set<String> singleAddresses() {
        Set<String> singles = new LinkedHashSet<>(LOOPBACK_FORMS);
        for (AddressRange range : listed) {
            range.single().ifPresent(singles::add);
        }
        return Set.copyOf(singles);
    }
}
