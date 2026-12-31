package com.fuck.vipcrack.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;

/** Verifies that the declared static scope matches runtime dispatch. */
public class ScopePolicyTest {

    @Test
    public void staticScopeMetadataMatchesRuntimeWhitelist() throws Exception {
        Properties module = new Properties();
        try (InputStream input = resource("META-INF/xposed/module.prop")) {
            module.load(input);
        }
        assertEquals("true", module.getProperty("staticScope"));
        assertEquals("102", module.getProperty("minApiVersion"));
        assertEquals("102", module.getProperty("targetApiVersion"));

        assertEquals(Arrays.asList(
                "com.boktime.steamx",
                "info.muge.appshare",
                "com.Lwely.vip",
                "com.heytap.health"), lines("META-INF/xposed/scope.list"));
        assertEquals(ScopePolicy.PACKAGES, lines("META-INF/xposed/scope.list"));
        assertEquals(Arrays.asList("com.fuck.vipcrack.VIPCrackEntry"),
                lines("META-INF/xposed/java_init.list"));
    }

    @Test
    public void runtimeWhitelistRejectsUnknownPackages() {
        for (String packageName : ScopePolicy.PACKAGES) {
            assertTrue(packageName, ScopePolicy.supports(packageName));
        }
        assertFalse(ScopePolicy.supports("com.android.systemui"));
        assertFalse(ScopePolicy.supports("com.njh.biubiu"));
        assertFalse(ScopePolicy.supports(null));
    }

    private static List<String> lines(String path) throws Exception {
        List<String> result = new ArrayList<String>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                resource(path), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (!line.isEmpty()) {
                    result.add(line);
                }
            }
        }
        return result;
    }

    private static InputStream resource(String path) {
        InputStream input = ScopePolicyTest.class.getClassLoader().getResourceAsStream(path);
        if (input == null) {
            throw new IllegalStateException("Missing test resource: " + path);
        }
        return input;
    }
}
