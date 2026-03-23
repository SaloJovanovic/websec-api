package com.example.websecurity.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

@Service
@Slf4j
public class LoginAttemptService {
    private static final int FREE_ATTEMPTS = 2;
    private static final long[] LOCKOUT_SECONDS = {3, 10, 30, 60};

    private final ConcurrentHashMap<String, AttemptInfo> attempts = new ConcurrentHashMap<>();

    public void loginFailed(String email) {
        attempts.merge(email, new AttemptInfo(1, Instant.now()),
                (existing, ignored) -> {
                    existing.count++;
                    existing.lastFailedAt = Instant.now();
                    return existing;
                });
        log.warn("Failed login attempt for: {}", email);
    }

    public void loginSucceeded(String email) {
        attempts.remove(email);
    }

    public long getLockoutSeconds(String email) {
        AttemptInfo info = attempts.get(email);
        if (info == null) return 0;

        if (info.count <= FREE_ATTEMPTS) return 0;

        int lockoutIndex = Math.min(info.count - FREE_ATTEMPTS - 1, LOCKOUT_SECONDS.length - 1);
        long lockoutDuration = LOCKOUT_SECONDS[lockoutIndex];
        long elapsed = Instant.now().getEpochSecond() - info.lastFailedAt.getEpochSecond();
        long remaining = lockoutDuration - elapsed;

        return remaining > 0 ? remaining : 0;
    }

    public boolean isBlocked(String email) {
        return getLockoutSeconds(email) > 0;
    }

    private static class AttemptInfo {
        volatile int count;
        volatile Instant lastFailedAt;

        AttemptInfo(int count, Instant lastFailedAt) {
            this.count = count;
            this.lastFailedAt = lastFailedAt;
        }
    }
}
