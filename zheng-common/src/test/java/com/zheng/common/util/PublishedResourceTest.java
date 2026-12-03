package com.zheng.common.util;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class PublishedResourceTest {

    @Test
    public void visibleOnlyWhenPublishedAndSameSystem() {
        assertTrue(PublishedResource.isVisible((byte) 1, 2, 2));
    }

    @Test
    public void hiddenWhenDraftOrRejected() {
        assertFalse(PublishedResource.isVisible((byte) 0, 2, 2));
        assertFalse(PublishedResource.isVisible((byte) -1, 2, 2));
    }

    @Test
    public void hiddenWhenSystemMismatchOrNulls() {
        assertFalse(PublishedResource.isVisible((byte) 1, 2, 3));
        assertFalse(PublishedResource.isVisible(null, 2, 2));
        assertFalse(PublishedResource.isVisible((byte) 1, null, 2));
        assertFalse(PublishedResource.isVisible((byte) 1, 2, null));
    }
}
