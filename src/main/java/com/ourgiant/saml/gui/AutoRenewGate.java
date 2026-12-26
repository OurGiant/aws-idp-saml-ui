package com.ourgiant.saml.gui;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Lets auto-renew try each pinned profile only once (#264). A profile is blocked as soon as an
 * attempt starts and unblocked only when a refresh of it succeeds, so an attempt that fails or is
 * cancelled (e.g. the login needs an MFA step while the user is away) isn't repeated until the
 * user has refreshed the profile manually. Kept in memory only: restarting the app clears it.
 * Not thread-safe; use from the event dispatch thread.
 */
class AutoRenewGate {
    private final Set<String> blocked = new HashSet<>();

    /** Returns the due profiles that may be auto-renewed now, and blocks them from further attempts. */
    List<String> beginAttempts(Collection<String> dueProfiles) {
        List<String> targets = new ArrayList<>();
        for (String profile : dueProfiles) {
            if (blocked.add(profile)) {
                targets.add(profile);
            }
        }
        return targets;
    }

    /** Records a successful refresh, manual or automatic, which makes the profile eligible again. */
    void refreshSucceeded(String profile) {
        blocked.remove(profile);
    }
}
