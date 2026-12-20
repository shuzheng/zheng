package com.zheng.common.util;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class StringUtilTest {

    @Test
    public void lineToHumpHandlesNullEmptyAndSnakeCase() {
        assertNull(StringUtil.lineToHump(null));
        assertEquals("", StringUtil.lineToHump(""));
        assertEquals("UserName", StringUtil.lineToHump("user_name"));
        assertEquals("UpmsUserRole", StringUtil.lineToHump("UPMS_USER_ROLE"));
    }

    @Test
    public void humpToLineHandlesNullEmptyAndCamelCase() {
        assertNull(StringUtil.humpToLine(null));
        assertEquals("", StringUtil.humpToLine(""));
        assertEquals("user_name", StringUtil.humpToLine("userName"));
        assertEquals("_user_name", StringUtil.humpToLine("UserName"));

        assertNull(StringUtil.humpToLine2(null));
        assertEquals("", StringUtil.humpToLine2(""));
        assertEquals("user_name", StringUtil.humpToLine2("userName"));
    }

    @Test
    public void firstLetterCaseConversion() {
        assertNull(StringUtil.toLowerCaseFirstOne(null));
        assertEquals("  ", StringUtil.toLowerCaseFirstOne("  "));
        assertEquals("userName", StringUtil.toLowerCaseFirstOne("UserName"));
        assertEquals("userName", StringUtil.toLowerCaseFirstOne("userName"));

        assertNull(StringUtil.toUpperCaseFirstOne(null));
        assertEquals("  ", StringUtil.toUpperCaseFirstOne("  "));
        assertEquals("UserName", StringUtil.toUpperCaseFirstOne("userName"));
        assertEquals("UserName", StringUtil.toUpperCaseFirstOne("UserName"));
    }

    @Test
    public void getStringHandlesNullAndExceptionInToString() {
        assertEquals("", StringUtil.getString(null));
        assertEquals("fallback", StringUtil.getString(null, "fallback"));
        assertEquals("123", StringUtil.getString(123));
        Object broken = new Object() {
            @Override
            public String toString() {
                throw new RuntimeException("boom");
            }
        };
        assertEquals("fallback", StringUtil.getString(broken, "fallback"));
    }

    @Test
    public void getIntHandlesWhitespaceInvalidAndNullDefault() {
        assertEquals(42, StringUtil.getInt("42"));
        assertEquals(42, StringUtil.getInt(" 42 ", 0));
        assertEquals(-1, StringUtil.getInt(null));
        assertEquals(7, StringUtil.getInt(null, 7));
        assertEquals(-1, StringUtil.getInt(null, null));
        assertEquals(-1, StringUtil.getInt("not-a-number", null));
        assertEquals(9, StringUtil.getInt("not-a-number", 9));
    }

    @Test
    public void getBooleanHandlesCaseWhitespaceInvalidAndNullDefault() {
        assertTrue(StringUtil.getBoolean("true"));
        assertTrue(StringUtil.getBoolean(" TRUE "));
        assertFalse(StringUtil.getBoolean("false", true));
        assertFalse(StringUtil.getBoolean(" FALSE ", true));
        assertTrue(StringUtil.getBoolean("invalid", true));
        assertFalse(StringUtil.getBoolean("invalid"));
        assertFalse(StringUtil.getBoolean(null, null));
        assertTrue(StringUtil.getBoolean(null, true));
    }

}
