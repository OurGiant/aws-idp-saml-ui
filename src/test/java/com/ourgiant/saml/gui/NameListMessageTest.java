package com.ourgiant.saml.gui;

import com.ourgiant.saml.core.ProfileBundleImporter;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests the import popups' name lists (one name per line, capped with a summary). */
class NameListMessageTest {

    private static List<String> profiles(int count) {
        List<String> names = new ArrayList<>();
        for (int i = 1; i <= count; i++) {
            names.add("profile-" + i);
        }
        return names;
    }

    @Test
    void singleProfileUsesSingularHeaderAndNoEllipsis() {
        String message = NameListMessage.imported(List.of("only-one"));

        assertEquals("Imported 1 profile:\nonly-one", message);
        assertFalse(message.contains("more"), "a single profile should not add a summary line");
    }

    @Test
    void multipleProfilesUsePluralHeaderAndOnePerLine() {
        List<String> names = profiles(3);

        String message = NameListMessage.imported(names);

        String[] lines = message.split("\n");
        assertEquals("Imported 3 profiles:", lines[0]);
        assertEquals(4, lines.length, "header line plus one line per profile");
        assertEquals("profile-1", lines[1]);
        assertEquals("profile-2", lines[2]);
        assertEquals("profile-3", lines[3]);
    }

    @Test
    void exactlyFifteenProfilesAreAllListedWithoutEllipsis() {
        List<String> names = profiles(15);

        String message = NameListMessage.imported(names);

        String[] lines = message.split("\n");
        assertEquals("Imported 15 profiles:", lines[0]);
        assertEquals(16, lines.length, "header line plus all 15 profiles");
        assertEquals("profile-15", lines[15]);
        assertFalse(message.contains("more"), "exactly the cap should not be truncated");
    }

    @Test
    void sixteenProfilesListFirstFifteenThenSummariseOneMore() {
        List<String> names = profiles(16);

        String message = NameListMessage.imported(names);

        String[] lines = message.split("\n");
        assertEquals("Imported 16 profiles:", lines[0]);
        assertEquals(17, lines.length, "header, 15 listed profiles, and the summary line");
        assertEquals("profile-15", lines[15]);
        assertEquals("…and 1 more", lines[16]);
        assertFalse(message.contains("profile-16"), "the 16th profile should be summarised, not listed");
    }

    @Test
    void manyProfilesSummariseTheCorrectRemainingCount() {
        List<String> names = profiles(42);

        String message = NameListMessage.imported(names);

        String[] lines = message.split("\n");
        assertEquals("Imported 42 profiles:", lines[0]);
        assertEquals(17, lines.length, "header, 15 listed profiles, and the summary line");
        assertEquals("…and 27 more", lines[16]);
        assertTrue(message.startsWith("Imported 42 profiles:\nprofile-1\n"));
    }

    @Test
    void fileImportSummaryListsOnlyTheSectionsThatApply() {
        String message = NameListMessage.fileImportSummary(
            new ProfileBundleImporter.Result(List.of("dev"), List.of(), List.of(), List.of(), false, null));

        assertEquals("Imported 1 profile:\ndev", message);
    }

    @Test
    void largeFileImportSummaryCapsEveryList() {
        String message = NameListMessage.fileImportSummary(
            new ProfileBundleImporter.Result(profiles(100), profiles(50), profiles(20), List.of(), true, null));

        assertTrue(message.contains("profile-15\n…and 85 more\n\n50 existing profiles were replaced.\n\n"
            + "Added identity providers:\nprofile-1\n"), message);
        assertTrue(message.endsWith("profile-5\n…and 15 more\n\nApp settings and pinned profiles were imported."), message);
    }
}
