package com.zheng.common.util;

import org.junit.Test;

import javax.servlet.http.HttpServletRequest;
import java.lang.reflect.Proxy;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class RequestUtilTest {

    private static HttpServletRequest requestWith(final Map<String, String> headers, final String remoteAddr) {
        return (HttpServletRequest) Proxy.newProxyInstance(
                HttpServletRequest.class.getClassLoader(),
                new Class<?>[]{HttpServletRequest.class},
                (proxy, method, args) -> {
                    if ("getHeader".equals(method.getName()) && args != null && args.length == 1) {
                        return headers.get(args[0]);
                    }
                    if ("getRemoteAddr".equals(method.getName())) {
                        return remoteAddr;
                    }
                    return null;
                }
        );
    }

    @Test
    public void getIpAddrReturnsNullForNullRequest() {
        assertNull(RequestUtil.getIpAddr(null));
    }

    @Test
    public void getIpAddrExtractsFirstValidIpFromMultiHopXForwardedFor() {
        Map<String, String> headers = new HashMap<>();
        headers.put("X-Forwarded-For", "203.0.113.195, 70.41.3.18, 150.172.238.178");

        assertEquals("203.0.113.195", RequestUtil.getIpAddr(requestWith(headers, "127.0.0.1")));
    }

    @Test
    public void getIpAddrSkipsUnknownAndBlankSegments() {
        Map<String, String> headers = new HashMap<>();
        headers.put("X-Forwarded-For", " unknown , , UNKNOWN, 198.51.100.42 , 10.0.0.1");

        assertEquals("198.51.100.42", RequestUtil.getIpAddr(requestWith(headers, "127.0.0.1")));
    }

    @Test
    public void getIpAddrFallsThroughWhenHeaderHasOnlyUnknownOrWhitespace() {
        Map<String, String> headers = new HashMap<>();
        headers.put("Cdn-Src-Ip", "   ");
        headers.put("HTTP_CLIENT_IP", "unknown, UNKNOWN");
        headers.put("X-Forwarded-For", " , ");
        headers.put("Proxy-Client-IP", " 192.0.2.9 ");

        assertEquals("192.0.2.9", RequestUtil.getIpAddr(requestWith(headers, "127.0.0.1")));
    }

    @Test
    public void getIpAddrFallsBackToRemoteAddrWhenNoValidHeaderPresent() {
        Map<String, String> headers = new HashMap<>();
        headers.put("X-Forwarded-For", "unknown");

        assertEquals("10.1.2.3", RequestUtil.getIpAddr(requestWith(headers, "10.1.2.3")));
        assertEquals("10.1.2.4", RequestUtil.getIpAddr(requestWith(Collections.emptyMap(), "10.1.2.4")));
    }

    @Test
    public void getIpAddrRespectsHeaderPriority() {
        Map<String, String> headers = new HashMap<>();
        headers.put("Cdn-Src-Ip", "198.51.100.1");
        headers.put("X-Forwarded-For", "203.0.113.9");

        assertEquals("198.51.100.1", RequestUtil.getIpAddr(requestWith(headers, "127.0.0.1")));
    }
}
