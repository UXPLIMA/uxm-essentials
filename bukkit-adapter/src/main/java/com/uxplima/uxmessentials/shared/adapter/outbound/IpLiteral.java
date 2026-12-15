package com.uxplima.uxmessentials.shared.adapter.outbound;

import java.util.Optional;

import com.google.common.net.InetAddresses;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class IpLiteral {

    private IpLiteral() {}

    public static Optional<String> canonical(String typed) {
        if (!InetAddresses.isInetAddress(typed)) {
            return Optional.empty();
        }
        return Optional.of(InetAddresses.forString(typed).getHostAddress());
    }

    public static boolean malformedAddress(String typed) {
        if (typed.isEmpty() || canonical(typed).isPresent()) {
            return false;
        }
        if (typed.indexOf(':') >= 0) {
            return typed.chars().allMatch(c -> c == ':' || c == '.' || Character.digit(c, 16) >= 0);
        }
        return isAsciiDigit(typed.charAt(0)) && typed.chars().allMatch(c -> c == '.' || isAsciiDigit(c));
    }

    private static boolean isAsciiDigit(int c) {
        return c >= '0' && c <= '9';
    }
}
