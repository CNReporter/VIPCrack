package com.fuck.vipcrack.module;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** Pure-JVM tests for the emulated NewHook native license state machine. */
public class NewHookPolicyTest {

    @Test
    public void queryThreeReturnsLicenseSubStates() {
        assertEquals(45, NewHookPatcher.fakeLicenseState(3, 0));
        assertEquals(122, NewHookPatcher.fakeLicenseState(3, 1));
        assertEquals(19, NewHookPatcher.fakeLicenseState(3, 2));
        assertEquals(81, NewHookPatcher.fakeLicenseState(3, 3));
    }

    @Test
    public void unknownQueryThreeSubStatesReturnZero() {
        assertEquals(0, NewHookPatcher.fakeLicenseState(3, -1));
        assertEquals(0, NewHookPatcher.fakeLicenseState(3, 4));
        assertEquals(0, NewHookPatcher.fakeLicenseState(3, 99));
    }

    @Test
    public void otherQueriesMatchKnownNativeAnswers() {
        assertEquals(1, NewHookPatcher.fakeLicenseState(0, 0));
        assertEquals(1, NewHookPatcher.fakeLicenseState(1, 0));
        assertEquals(2, NewHookPatcher.fakeLicenseState(2, 0));
        assertEquals(0, NewHookPatcher.fakeLicenseState(4, 0));
        assertEquals(0, NewHookPatcher.fakeLicenseState(-1, 0));
    }

    @Test
    public void nonZeroSubCommandDoesNotAffectOtherQueries() {
        assertEquals(1, NewHookPatcher.fakeLicenseState(1, 3));
        assertEquals(2, NewHookPatcher.fakeLicenseState(2, 3));
    }
}
