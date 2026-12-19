package com.zheng.common.util;

import org.junit.Test;

import javax.servlet.http.HttpServletRequest;
import java.lang.reflect.Proxy;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class PaginatorTest {

    private static HttpServletRequest requestWith(final String uri, final String query) {
        return (HttpServletRequest) Proxy.newProxyInstance(
                HttpServletRequest.class.getClassLoader(),
                new Class<?>[]{HttpServletRequest.class},
                (proxy, method, args) -> {
                    if ("getRequestURI".equals(method.getName())) {
                        return uri;
                    }
                    if ("getQueryString".equals(method.getName())) {
                        return query;
                    }
                    return null;
                }
        );
    }

    @Test
    public void getHtmlEscapesAttributeInjectionInUrlAndQuery() {
        HttpServletRequest req = requestWith(
                "/blog/list",
                "q=\" onclick=\"alert(1)\"><script>&page=1"
        );
        Paginator paginator = new Paginator(30, 1, 10, req);
        String html = paginator.getHtml();

        assertFalse(html.contains("onclick=\"alert(1)\""));
        assertFalse(html.contains("<script>"));
        assertTrue(html.contains("&quot;"));
        assertTrue(html.contains("&lt;script&gt;"));
        assertTrue(html.contains("&amp;page=2"));
    }

    @Test
    public void getHtmlIsIdempotentAndDoesNotMutateUrl() {
        HttpServletRequest req = requestWith("/blog/list", "tag=java&page=1");
        Paginator paginator = new Paginator(30, 1, 10, req);

        String first = paginator.getHtml();
        String second = paginator.getHtml();

        assertEquals(first, second);
        assertEquals("/blog/list", paginator.getUrl());
        assertFalse(second.contains("?tag=java?tag=java"));
    }

    @Test
    public void getHtmlPreservesParamsSharingPrefixWithPageParam() {
        HttpServletRequest req = requestWith("/news", "pageSize=20&page=2&pager=true");
        Paginator paginator = new Paginator(60, 2, 10, req);

        String html = paginator.getHtml();

        assertTrue(html.contains("pageSize=20"));
        assertTrue(html.contains("pager=true"));
        assertTrue(html.contains("/news?pageSize=20&amp;pager=true&amp;page=3"));
    }

    @Test
    public void handlesInvalidRowsTotalStepAndNullRequestSafely() {
        Paginator paginator = new Paginator(-5, 3, 0, null);

        assertEquals(0L, paginator.getTotal());
        assertEquals(10, paginator.getRows());
        assertEquals(0L, paginator.getTotalPage());
        assertEquals(1, paginator.getPage());
        assertEquals("", paginator.getHtml());

        paginator.setStep(0);
        assertEquals(1, paginator.getStep());
    }
}
