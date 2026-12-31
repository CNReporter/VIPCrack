package com.fuck.vipcrack.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Pure-JVM tests for the adapter target-version matching policy. */
public class TargetVersionTest {

    @Test
    public void nameAndCodeMustBothMatch() {
        String[] names = {"6.0.1.beta.1"};
        assertTrue(TargetVersion.matches(426, names, "6.0.1.beta.1", 426));
        assertFalse(TargetVersion.matches(426, names, "6.0.1.beta.1", 427));
        assertFalse(TargetVersion.matches(426, names, "6.0.2.beta.1", 426));
    }

    @Test
    public void codeWildcardAndAlternativeNames() {
        String[] names = {"3.1.8", "3.1.2"};
        assertTrue(TargetVersion.matches(-1, names, "3.1.2", 999));
        assertTrue(TargetVersion.matches(-1, names, "3.1.8", 1));
        assertFalse(TargetVersion.matches(-1, names, "3.1.9", 1));
    }

    @Test
    public void noExpectedNamesMatchesAnyVersionForDiagnostics() {
        assertTrue(TargetVersion.matches(-1, new String[0], "1.0.0", 1));
        assertTrue(TargetVersion.matches(-1, null, "1.0.0", 1));
        assertFalse(TargetVersion.matches(5, new String[0], "1.0.0", 5));
    }

    @Test
    public void describeFormatsExpectation() {
        assertEquals("6.0.1.beta.1 (426)", TargetVersion.describe(426, "6.0.1.beta.1"));
        assertEquals("3.1.8 / 3.1.2", TargetVersion.describe(-1, "3.1.8", "3.1.2"));
        assertEquals("any", TargetVersion.describe(-1));
        assertEquals("5", TargetVersion.describe(5));
    }
}
