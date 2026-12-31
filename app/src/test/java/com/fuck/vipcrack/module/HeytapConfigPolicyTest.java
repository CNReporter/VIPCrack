package com.fuck.vipcrack.module;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Pure-JVM tests for the OPPO Health spoof switch parser. */
public class HeytapConfigPolicyTest {

    @Test
    public void falseLikeValuesDisableModelSpoof() {
        assertTrue(HeytapHealthHook.isFalseValue("false"));
        assertTrue(HeytapHealthHook.isFalseValue("FALSE"));
        assertTrue(HeytapHealthHook.isFalseValue("0"));
        assertTrue(HeytapHealthHook.isFalseValue("off"));
        assertTrue(HeytapHealthHook.isFalseValue("Off"));
        assertTrue(HeytapHealthHook.isFalseValue("no"));
        assertTrue(HeytapHealthHook.isFalseValue("NO"));
    }

    @Test
    public void otherValuesKeepSpoofEnabled() {
        assertFalse(HeytapHealthHook.isFalseValue("true"));
        assertFalse(HeytapHealthHook.isFalseValue("1"));
        assertFalse(HeytapHealthHook.isFalseValue("on"));
        assertFalse(HeytapHealthHook.isFalseValue("yes"));
        assertFalse(HeytapHealthHook.isFalseValue(""));
        assertFalse(HeytapHealthHook.isFalseValue("OWW261"));
    }
}
