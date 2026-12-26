package com.ourgiant.saml.gui;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Tests that auto-renew attempts a profile once, then waits for a successful refresh (#264). */
class AutoRenewGateTest {
    private final AutoRenewGate gate = new AutoRenewGate();

    @Test
    void unsuccessfulAttemptIsNotRepeated() {
        assertEquals(List.of("dev"), gate.beginAttempts(List.of("dev")));
        assertEquals(List.of(), gate.beginAttempts(List.of("dev")));
        assertEquals(List.of(), gate.beginAttempts(List.of("dev")));
    }

    @Test
    void blockSurvivesTheProfileTemporarilyNotBeingDue() {
        gate.beginAttempts(List.of("dev"));
        gate.beginAttempts(List.of());
        assertEquals(List.of(), gate.beginAttempts(List.of("dev")));
    }

    @Test
    void successfulRefreshAllowsTheNextRenewal() {
        gate.beginAttempts(List.of("dev"));
        gate.refreshSucceeded("dev");
        assertEquals(List.of("dev"), gate.beginAttempts(List.of("dev")));
    }

    @Test
    void profilesAreBlockedIndependently() {
        gate.beginAttempts(List.of("dev", "prod"));
        gate.refreshSucceeded("prod");
        assertEquals(List.of("prod", "new"), gate.beginAttempts(List.of("dev", "prod", "new")));
    }
}
