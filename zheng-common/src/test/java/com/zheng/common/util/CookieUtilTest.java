package com.zheng.common.util;

import org.junit.Test;

import javax.servlet.http.Cookie;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class CookieUtilTest {

    private static HttpServletResponse recordingResponse(final List<Cookie> cookies) {
        return (HttpServletResponse) Proxy.newProxyInstance(
                HttpServletResponse.class.getClassLoader(),
                new Class<?>[]{HttpServletResponse.class},
                (proxy, method, args) -> {
                    if ("addCookie".equals(method.getName()) && args != null && args.length == 1) {
                        cookies.add((Cookie) args[0]);
                    }
                    return null;
                }
        );
    }

    private static HttpServletRequest requestWithCookies(final Cookie[] cookies) {
        return (HttpServletRequest) Proxy.newProxyInstance(
                HttpServletRequest.class.getClassLoader(),
                new Class<?>[]{HttpServletRequest.class},
                (proxy, method, args) -> {
                    if ("getCookies".equals(method.getName())) {
                        return cookies;
                    }
                    return null;
                }
        );
    }

    @Test
    public void removeCookieSetsMaxAgeZero() {
        List<Cookie> added = new ArrayList<>();
        HttpServletResponse response = recordingResponse(added);

        CookieUtil.removeCookie(response, "token");

        assertEquals(1, added.size());
        Cookie cookie = added.get(0);
        assertEquals("token", cookie.getName());
        assertEquals("", cookie.getValue());
        assertEquals("/", cookie.getPath());
        assertEquals(0, cookie.getMaxAge());
    }

    @Test
    public void setCookieRespectsPositiveAndNegativeMaxAge() {
        List<Cookie> added = new ArrayList<>();
        HttpServletResponse response = recordingResponse(added);

        CookieUtil.setCookie(response, "sid", "abc", "/app", 1800);
        CookieUtil.setCookie(response, "sessionOnly", "xyz", "/", -1);

        assertEquals(2, added.size());
        assertEquals(1800, added.get(0).getMaxAge());
        assertEquals("/app", added.get(0).getPath());
        assertEquals(-1, added.get(1).getMaxAge());
    }

    @Test
    public void getCookieHandlesMatchesAndNulls() {
        HttpServletRequest request = requestWithCookies(new Cookie[]{
                new Cookie("a", "1"),
                new Cookie("b", "2")
        });

        assertEquals("2", CookieUtil.getCookie(request, "b"));
        assertNull(CookieUtil.getCookie(request, "missing"));
        assertNull(CookieUtil.getCookie(request, null));
        assertNull(CookieUtil.getCookie(null, "a"));
        assertNull(CookieUtil.getCookie(requestWithCookies(null), "a"));
    }
}
