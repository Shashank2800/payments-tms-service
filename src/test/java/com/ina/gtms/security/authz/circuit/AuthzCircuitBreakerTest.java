package com.ina.gtms.security.authz.circuit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AuthzCircuitBreakerTest {

    private AuthzCircuitBreaker circuitBreaker;

    @BeforeEach
    void setUp() {
        // Threshold: 3 failures, 100ms reset timeout
        circuitBreaker = new AuthzCircuitBreaker(3, 100L);
    }

    @Test
    @DisplayName("Normal operation: Circuit starts CLOSED and allows requests")
    void testInitialStateClosed() {
        assertEquals(AuthzCircuitBreaker.State.CLOSED, circuitBreaker.getState());
        assertTrue(circuitBreaker.allowRequest());
    }

    @Test
    @DisplayName("Failure threshold reached: Circuit trips to OPEN and rejects requests")
    void testTrippingToOpen() {
        circuitBreaker.recordFailure();
        circuitBreaker.recordFailure();
        assertEquals(AuthzCircuitBreaker.State.CLOSED, circuitBreaker.getState());
        assertTrue(circuitBreaker.allowRequest());

        // 3rd failure trips the breaker
        circuitBreaker.recordFailure();
        assertEquals(AuthzCircuitBreaker.State.OPEN, circuitBreaker.getState());
        assertFalse(circuitBreaker.allowRequest(), "Circuit should reject request fast when OPEN");
    }

    @Test
    @DisplayName("Recovery window elapsed: Transitions to HALF_OPEN probe, then CLOSED upon success")
    void testHalfOpenRecovery() throws InterruptedException {
        circuitBreaker.recordFailure();
        circuitBreaker.recordFailure();
        circuitBreaker.recordFailure();
        assertEquals(AuthzCircuitBreaker.State.OPEN, circuitBreaker.getState());

        // Wait for sleep window (100ms)
        Thread.sleep(120);

        // Next request should be allowed as trial probe
        assertTrue(circuitBreaker.allowRequest());
        assertEquals(AuthzCircuitBreaker.State.HALF_OPEN, circuitBreaker.getState());

        // Probe succeeds
        circuitBreaker.recordSuccess();
        assertEquals(AuthzCircuitBreaker.State.CLOSED, circuitBreaker.getState());
        assertTrue(circuitBreaker.allowRequest());
    }

    @Test
    @DisplayName("Probe failure in HALF_OPEN: Re-trips back to OPEN")
    void testHalfOpenProbeFailure() throws InterruptedException {
        circuitBreaker.recordFailure();
        circuitBreaker.recordFailure();
        circuitBreaker.recordFailure();

        Thread.sleep(120);
        assertTrue(circuitBreaker.allowRequest());
        assertEquals(AuthzCircuitBreaker.State.HALF_OPEN, circuitBreaker.getState());

        // Probe fails
        circuitBreaker.recordFailure();
        assertEquals(AuthzCircuitBreaker.State.OPEN, circuitBreaker.getState());
        assertFalse(circuitBreaker.allowRequest());
    }

    @Test
    @DisplayName("Default constructor, CLOSED recordSuccess, and HALF_OPEN allowRequest")
    void testDefaultConstructorAndEdgeTransitions() {
        AuthzCircuitBreaker defaultBreaker = new AuthzCircuitBreaker();
        assertEquals(AuthzCircuitBreaker.State.CLOSED, defaultBreaker.getState());

        // recordSuccess while already CLOSED
        defaultBreaker.recordSuccess();
        assertEquals(AuthzCircuitBreaker.State.CLOSED, defaultBreaker.getState());

        // Trip to OPEN with long timeout and verify allowRequest returns false immediately
        AuthzCircuitBreaker longTimeoutBreaker = new AuthzCircuitBreaker(1, 60_000L);
        longTimeoutBreaker.recordFailure();
        assertEquals(AuthzCircuitBreaker.State.OPEN, longTimeoutBreaker.getState());
        assertFalse(longTimeoutBreaker.allowRequest());
        // Additional failure while already OPEN should stay OPEN
        longTimeoutBreaker.recordFailure();
        assertEquals(AuthzCircuitBreaker.State.OPEN, longTimeoutBreaker.getState());

        // Zero-timeout breaker transitions OPEN -> HALF_OPEN and subsequent allowRequest returns true
        AuthzCircuitBreaker zeroTimeoutBreaker = new AuthzCircuitBreaker(1, 0L);
        zeroTimeoutBreaker.recordFailure();
        assertTrue(zeroTimeoutBreaker.allowRequest());
        assertEquals(AuthzCircuitBreaker.State.HALF_OPEN, zeroTimeoutBreaker.getState());
        assertTrue(zeroTimeoutBreaker.allowRequest());
    }
}

