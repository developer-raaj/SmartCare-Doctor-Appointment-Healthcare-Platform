package com.smartcare.security;

import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

// Logged-out tokens are kept in memory, so this list is cleared on restart.
@Component
public class TokenBlacklist {


    private final Map<String, Date> tokens = new ConcurrentHashMap<>();

    public void add(String token, Date expiresAt) {
        Date now = new Date();
        tokens.values().removeIf(expiry -> expiry.before(now));
        tokens.put(token, expiresAt);
    }

    public boolean contains(String token) {
        return tokens.containsKey(token);
    }
}
