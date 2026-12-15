package com.uxplima.uxmessentials.playerwarps.application.port;

import com.uxplima.uxmessentials.playerwarps.domain.PasswordHash;

public interface PasswordHasher {

    PasswordHash hash(String plaintext);

    boolean verify(String plaintext, PasswordHash against);
}
