package com.zheng.common.util;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class PagingUtilTest {

    @Test
    public void normalizePageClampsBounds() {
        assertEquals(1, PagingUtil.normalizePage(0));
        assertEquals(1, PagingUtil.normalizePage(-5));
        assertEquals(1, PagingUtil.normalizePage((Integer) null));
        assertEquals(2, PagingUtil.normalizePage(2));
        assertEquals(PagingUtil.MAX_PAGE, PagingUtil.normalizePage(PagingUtil.MAX_PAGE + 1));
    }

    @Test
    public void normalizeOffsetClampsNegative() {
        assertEquals(0, PagingUtil.normalizeOffset(null));
        assertEquals(0, PagingUtil.normalizeOffset(-1));
        assertEquals(20, PagingUtil.normalizeOffset(20));
    }

    @Test
    public void normalizeLimitClampsRange() {
        assertEquals(PagingUtil.MIN_LIMIT, PagingUtil.normalizeLimit(null));
        assertEquals(PagingUtil.MIN_LIMIT, PagingUtil.normalizeLimit(0));
        assertEquals(PagingUtil.MIN_LIMIT, PagingUtil.normalizeLimit(-10));
        assertEquals(10, PagingUtil.normalizeLimit(10));
        assertEquals(PagingUtil.MAX_LIMIT, PagingUtil.normalizeLimit(101));
        assertEquals(PagingUtil.MAX_LIMIT, PagingUtil.normalizeLimit(Integer.MAX_VALUE));
    }

    @Test
    public void offsetForPageUsesClampedPageAndAvoidsOverflow() {
        assertEquals(0, PagingUtil.offsetForPage(1, 10));
        assertEquals(10, PagingUtil.offsetForPage(2, 10));
        assertEquals(0, PagingUtil.offsetForPage(-3, 10));
        assertEquals((PagingUtil.MAX_PAGE - 1) * 10, PagingUtil.offsetForPage(Integer.MAX_VALUE, 10));
    }
}
