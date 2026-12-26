package com.ourgiant.saml.gui;

import com.ourgiant.saml.core.ProfileBundleImporter;

import java.util.List;

/**
 * Builds popup text that lists names one per line, up to a limit, with any others summarised as
 * "…and N more", so that a long list can't make the popup larger than the screen (#266).
 */
final class NameListMessage {
    /** Limit for a popup's main list. */
    static final int MAX_LISTED = 15;
    /** Limit for a shorter list that follows the main list in the same popup. */
    static final int MAX_LISTED_SECONDARY = 5;

    private NameListMessage() {
    }

    static String format(String header, List<String> names, int maxListed) {
        StringBuilder message = new StringBuilder(header);
        for (String name : names.subList(0, Math.min(names.size(), maxListed))) {
            message.append('\n').append(name);
        }
        if (names.size() > maxListed) {
            message.append("\n…and ").append(names.size() - maxListed).append(" more");
        }
        return message.toString();
    }

    static String imported(List<String> profiles) {
        return format("Imported " + profiles.size() + (profiles.size() == 1 ? " profile:" : " profiles:"),
            profiles, MAX_LISTED);
    }

    /** The summary shown after importing a profile file. */
    static String fileImportSummary(ProfileBundleImporter.Result result) {
        StringBuilder summary = new StringBuilder(imported(result.importedProfiles()));
        int overwritten = result.overwrittenProfiles().size();
        if (overwritten > 0) {
            // Just a count: these are among the names above, and were listed when the user confirmed replacing them.
            summary.append("\n\n").append(overwritten)
                .append(overwritten == 1 ? " existing profile was replaced." : " existing profiles were replaced.");
        }
        if (!result.providersAdded().isEmpty()) {
            summary.append("\n\n").append(format("Added identity providers:",
                result.providersAdded(), MAX_LISTED_SECONDARY));
        }
        if (result.settingsApplied()) {
            summary.append("\n\nApp settings and pinned profiles were imported.");
        }
        return summary.toString();
    }
}
