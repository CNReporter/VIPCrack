package com.fuck.vipcrack.module;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Pure-JVM tests for AppShare's persisted VIP flag policy. */
public class AppSharePolicyTest {

    private static final String KEY_IS_VIP = "2f629fa7908b159df22149c11088b46a";
    private static final String KEY_IS_TRIAL_VIP = "d0c33a4bcbb253670316d99e00a87b2c";
    private static final String KEY_IS_LIFETIME_VIP = "79a2d39f0720a13c9cfa837e6756cbc2";
    private static final String KEY_UNRELATED = "9a67b4c6cb6465debee203baf924fd85";

    private static final byte[] TRUE_BLOB = AppShareHook.hex(
            "aced0005737200116a6176612e6c616e672e426f6f6c65616e"
                    + "cd207280d59cfaee0200015a000576616c7565787001");
    private static final byte[] FALSE_BLOB = AppShareHook.hex(
            "aced0005737200116a6176612e6c616e672e426f6f6c65616e"
                    + "cd207280d59cfaee0200015a000576616c7565787000");

    @Test
    public void forcedBooleanFlagsMatchMembershipPolicy() {
        assertEquals(Boolean.TRUE, AppShareHook.forcedBool(new Object[]{KEY_IS_VIP}));
        assertEquals(Boolean.TRUE, AppShareHook.forcedBool(new Object[]{KEY_IS_LIFETIME_VIP}));
        assertEquals(Boolean.FALSE, AppShareHook.forcedBool(new Object[]{KEY_IS_TRIAL_VIP}));
    }

    @Test
    public void unrelatedOrMalformedArgumentsAreIgnored() {
        assertNull(AppShareHook.forcedBool(new Object[]{KEY_UNRELATED}));
        assertNull(AppShareHook.forcedBool(new Object[]{1L, Boolean.TRUE}));
        assertNull(AppShareHook.forcedBool(new Object[]{null}));
        assertNull(AppShareHook.forcedBool(null));
        assertNull(AppShareHook.forcedBytes(null));
    }

    @Test
    public void serializedFlagsMatchJavaBooleanSerialization() {
        assertArrayEquals(TRUE_BLOB, AppShareHook.forcedBytes(new Object[]{KEY_IS_VIP}));
        assertArrayEquals(TRUE_BLOB, AppShareHook.forcedBytes(new Object[]{KEY_IS_LIFETIME_VIP}));
        assertArrayEquals(FALSE_BLOB, AppShareHook.forcedBytes(new Object[]{KEY_IS_TRIAL_VIP}));
        assertFalse(java.util.Arrays.equals(TRUE_BLOB, FALSE_BLOB));
        assertTrue(TRUE_BLOB.length == FALSE_BLOB.length);
    }

    @Test
    public void hexDecoderAcceptsUpperAndLowerCase() {
        assertArrayEquals(new byte[]{(byte) 0xAB, (byte) 0xCD, 0x01}, AppShareHook.hex("aBcD01"));
    }
}
