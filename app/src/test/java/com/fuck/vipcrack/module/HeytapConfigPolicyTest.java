package com.fuck.vipcrack.module;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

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

    @Test
    public void configValuesConvertToSetterTypes() {
        assertEquals(Integer.valueOf(12), HeytapHealthHook.convertConfigValue(int.class, "12"));
        assertEquals(Integer.valueOf(12), HeytapHealthHook.convertConfigValue(Integer.class, "12"));
        assertEquals(Long.valueOf(34L), HeytapHealthHook.convertConfigValue(long.class, "34"));
        assertEquals(Boolean.TRUE, HeytapHealthHook.convertConfigValue(boolean.class, "true"));
        assertEquals("OWW261", HeytapHealthHook.convertConfigValue(String.class, "OWW261"));
    }

    @Test
    public void invalidNumericValueThrowsNumberFormatException() {
        try {
            HeytapHealthHook.convertConfigValue(int.class, "abc");
            fail("expected NumberFormatException");
        } catch (NumberFormatException expected) {
            // The caller catches this per entry and keeps applying the rest.
        }
    }
}
