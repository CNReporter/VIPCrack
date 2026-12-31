package com.fuck.vipcrack.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Tests the shared reflection helpers without loading Android classes. */
public class ReflectTest {

    @Test
    public void findClassUsesGivenLoaderAndDoesNotThrow() {
        Class<?> stringClass = Reflect.findClass(
                ReflectTest.class.getClassLoader(), "java.lang.String");
        assertEquals(String.class, stringClass);
        assertNull(Reflect.findClass(ReflectTest.class.getClassLoader(), "missing.Type"));
    }

    @Test
    public void declaredMethodLookupOnlyFindsDeclaredMethods() throws Exception {
        assertNotNull(Reflect.declaredMethod(String.class, "length"));
        assertTrue(Reflect.hasDeclaredMethod(String.class, "length"));
        assertFalse(Reflect.hasDeclaredMethod(String.class, "doesNotExist"));
    }

    @Test
    public void describeHandlesNull() {
        assertEquals("NOT FOUND", Reflect.describe(null));
        assertTrue(Reflect.describe(String.class).startsWith("java.lang.String@"));
    }
}
