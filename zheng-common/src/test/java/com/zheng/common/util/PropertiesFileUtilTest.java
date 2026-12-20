package com.zheng.common.util;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

public class PropertiesFileUtilTest {

    private static final String BUNDLE = "test-properties-util";

    @Test
    public void nullAndMissingKeysReturnSafeDefaults() {
        PropertiesFileUtil util = PropertiesFileUtil.getInstance(BUNDLE);
        assertEquals("", util.get(null));
        assertEquals("", util.get("non.existent.key"));
        assertNull(util.getInt(null));
        assertNull(util.getInt("non.existent.key"));
        assertFalse(util.getBool(null));
        assertFalse(util.getBool("non.existent.key"));
    }

    @Test
    public void getStringReadsConfiguredValue() {
        PropertiesFileUtil util = PropertiesFileUtil.getInstance(BUNDLE);
        assertEquals("hello", util.get("str.normal"));
    }

    @Test
    public void getIntHandlesWhitespaceAndInvalidValues() {
        PropertiesFileUtil util = PropertiesFileUtil.getInstance(BUNDLE);
        assertEquals(Integer.valueOf(6379), util.getInt("int.normal"));
        assertEquals(Integer.valueOf(8080), util.getInt("int.whitespace"));
        assertNull(util.getInt("int.invalid"));
        assertNull(util.getInt("int.empty"));
    }

    @Test
    public void getBoolHandlesCaseAndWhitespace() {
        PropertiesFileUtil util = PropertiesFileUtil.getInstance(BUNDLE);
        assertTrue(util.getBool("bool.true"));
        assertTrue(util.getBool("bool.upper"));
        assertTrue(util.getBool("bool.whitespace"));
        assertFalse(util.getBool("bool.false"));
        assertFalse(util.getBool("bool.invalid"));
    }

    @Test
    public void getInstanceReturnsCachedInstanceWithinTimeout() {
        PropertiesFileUtil first = PropertiesFileUtil.getInstance(BUNDLE);
        PropertiesFileUtil second = PropertiesFileUtil.getInstance(BUNDLE);
        assertSame(first, second);
    }

}
