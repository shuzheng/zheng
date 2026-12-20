package com.zheng.common.util;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class MD5UtilTest {

    @Test
    public void md5HandlesNull() {
        assertNull(MD5Util.md5(null));
    }

    @Test
    public void md5MatchesStandardVectors() {
        assertEquals("D41D8CD98F00B204E9800998ECF8427E", MD5Util.md5(""));
        assertEquals("0CC175B9C0F1B6A831C399E269772661", MD5Util.md5("a"));
        assertEquals("900150983CD24FB0D6963F7D28E17F72", MD5Util.md5("abc"));
        assertEquals("E10ADC3949BA59ABBE56E057F20F883E", MD5Util.md5("123456"));
    }

    @Test
    public void md5UsesUtf8ConsistentlyForNonAscii() {
        assertEquals("089B4943EA034ACFA445D050C7913E55", MD5Util.md5("中文测试"));
    }

}
