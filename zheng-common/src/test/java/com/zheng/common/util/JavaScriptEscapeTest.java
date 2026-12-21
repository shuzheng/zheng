package com.zheng.common.util;

import org.junit.Assert;
import org.junit.Test;

public class JavaScriptEscapeTest {

    @Test
    public void nullAndEmptyBecomeEmpty() {
        Assert.assertEquals("", JavaScriptEscape.escape(null));
        Assert.assertEquals("", JavaScriptEscape.escape(""));
    }

    @Test
    public void keepsOrdinaryBackurlReadableAfterJsUnescape() {
        String url = "http://cms.example.com/index?x=1&y=2";
        String escaped = JavaScriptEscape.escape(url);
        Assert.assertFalse(escaped.contains("<"));
        Assert.assertTrue(escaped.contains("cms.example.com"));
        Assert.assertEquals("http:\\/\\/cms.example.com\\/index?x=1\\u0026y=2", escaped);
    }

    @Test
    public void escapesQuoteBreakout() {
        String escaped = JavaScriptEscape.escape("';alert(1);//");
        Assert.assertEquals("\\';alert(1);\\/\\/", escaped);
        Assert.assertFalse(escaped.indexOf('\'') >= 0 && !escaped.contains("\\'"));
    }

    @Test
    public void escapesScriptEndTag() {
        String escaped = JavaScriptEscape.escape("</script><script>alert(1)</script>");
        Assert.assertFalse(escaped.contains("</script>"));
        Assert.assertFalse(escaped.contains("<"));
        Assert.assertTrue(escaped.contains("\\u003C"));
    }

    @Test
    public void escapesBackslashAndLineSeparators() {
        Assert.assertEquals("\\\\", JavaScriptEscape.escape("\\"));
        Assert.assertEquals("\\n", JavaScriptEscape.escape("\n"));
        Assert.assertEquals("\\u2028", JavaScriptEscape.escape("\u2028"));
    }
}
