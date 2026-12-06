package com.ina.gtms.security.authz.circuit;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Enterprise-grade, thread-safe Circuit Breaker for Authz RPC calls.
 * Protects caller thread pools from saturation during downstream outages.
 * States:
 *   - CLOSED: Normal operation (requests pass through).
 *   - OPEN: Tripped after failure threshold reached. Rejects calls fast (<1 microsecond).
 *   - HALF_OPEN: Probe trial after sleep window expires to check recovery.
 */
@Component
@Slf4j
public class AuthzCircuitBreaker {

    public enum State {
        CLOSED,
        OPEN,
        HALF_OPEN
    }

    private final int failureThreshold;
    private final long openTimeoutMs;

    private final AtomicReference<State> state = new AtomicReference<>(State.CLOSED);
    private final AtomicInteger failureCount = new AtomicInteger(0);
    private final AtomicLong lastStateChangedTs = new AtomicLong(System.currentTimeMillis());

    public AuthzCircuitBreaker() {
        this(5, 10_000L); // 5 failures trip, 10s recovery wait
    }

    public AuthzCircuitBreaker(int failureThreshold, long openTimeoutMs) {
        this.failureThreshold = failureThreshold;
        this.openTimeoutMs = openTimeoutMs;
    }

    public boolean allowRequest() {
        State current = state.get();
        if (current == State.CLOSED) {
            return true;
        }

        long now = System.currentTimeMillis();
        long openDuration = now - lastStateChangedTs.get();

        if (current == State.OPEN) {
            if (openDuration >= openTimeoutMs) {
                if (state.compareAndSet(State.OPEN, State.HALF_OPEN)) {
                    lastStateChangedTs.set(now);
                    log.info("Authz Circuit Breaker transitioning from OPEN to HALF_OPEN (trial probe enabled).");
                    return true;
                }
            }
            return false;
        }

        // HALF_OPEN: allow probe
        return true;
    }

    public void recordSuccess() {
        failureCount.set(0);
        if (state.get() != State.CLOSED) {
            state.set(State.CLOSED);
            lastStateChangedTs.set(System.currentTimeMillis());
            log.info("Authz Circuit Breaker reset to CLOSED (service recovered).");
        }
    }

    public void recordFailure() {
        int failures = failureCount.incrementAndGet();
        long now = System.currentTimeMillis();

        if (state.get() == State.HALF_OPEN) {
            state.set(State.OPEN);
            lastStateChangedTs.set(now);
            log.warn("Authz Circuit Breaker probe failed in HALF_OPEN. Re-tripping to OPEN for {}ms.", openTimeoutMs);
            return;
        }

        if (failures >= failureThreshold && state.compareAndSet(State.CLOSED, State.OPEN)) {
            lastStateChangedTs.set(now);
            log.error("Authz Circuit Breaker TRIPPED to OPEN after {} consecutive failures. Rejecting downstream calls fast for {}ms.",
                    failures, openTimeoutMs);
        }
    }

    public State getState() {
        return state.get();
    }
}

