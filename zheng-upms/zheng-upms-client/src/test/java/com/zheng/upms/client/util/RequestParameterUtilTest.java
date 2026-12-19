package com.zheng.upms.client.util;

import org.junit.Assert;
import org.junit.Test;

import javax.servlet.http.HttpServletRequest;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * RequestParameterUtil 单元测试
 */
public class RequestParameterUtilTest {

    private static HttpServletRequest mockRequest(final String url, final Map<String, String[]> params) {
        return (HttpServletRequest) Proxy.newProxyInstance(
                HttpServletRequest.class.getClassLoader(),
                new Class<?>[]{HttpServletRequest.class},
                new InvocationHandler() {
                    @Override
                    public Object invoke(Object proxy, Method method, Object[] args) {
                        if ("getRequestURL".equals(method.getName())) {
                            return new StringBuffer(url);
                        }
                        if ("getParameterMap".equals(method.getName())) {
                            return params;
                        }
                        return null;
                    }
                }
        );
    }

    @Test
    public void testRemovesUpmsCodeAndUsername() {
        Map<String, String[]> params = new LinkedHashMap<>();
        params.put("upms_code", new String[]{"abc"});
        params.put("upms_username", new String[]{"admin"});
        params.put("page", new String[]{"2"});
        params.put("size", new String[]{"20"});

        String result = RequestParameterUtil.getParameterWithOutCode(mockRequest("https://example.com/list", params));
        Assert.assertEquals("https://example.com/list?page=2&size=20", result);
    }

    @Test
    public void testEncodesSpecialCharsUnicodeAndCrlf() {
        Map<String, String[]> params = new LinkedHashMap<>();
        params.put("q", new String[]{"a&b=c 中文"});
        params.put("next", new String[]{"foo\r\nSet-Cookie: x=1"});

        String result = RequestParameterUtil.getParameterWithOutCode(mockRequest("https://example.com/search", params));
        Assert.assertEquals(
                "https://example.com/search?q=a%26b%3Dc+%E4%B8%AD%E6%96%87&next=foo%0D%0ASet-Cookie%3A+x%3D1",
                result
        );
    }

    @Test
    public void testPreservesMultiValueParamsAndHandlesNullOrEmptyValues() {
        Map<String, String[]> params = new LinkedHashMap<>();
        params.put("tag", new String[]{"java", "spring"});
        params.put("emptyArr", new String[]{});
        params.put("nullArr", null);
        params.put("nullElem", new String[]{null});

        String result = RequestParameterUtil.getParameterWithOutCode(mockRequest("https://example.com/items", params));
        Assert.assertEquals("https://example.com/items?tag=java&tag=spring&nullElem=", result);
    }

    @Test
    public void testNoRemainingParamsOmitsQuestionMark() {
        Map<String, String[]> onlyUpms = new LinkedHashMap<>();
        onlyUpms.put("upms_code", new String[]{"xyz"});
        Assert.assertEquals(
                "https://example.com/home",
                RequestParameterUtil.getParameterWithOutCode(mockRequest("https://example.com/home", onlyUpms))
        );
        Assert.assertEquals(
                "https://example.com/home",
                RequestParameterUtil.getParameterWithOutCode(mockRequest("https://example.com/home", Collections.<String, String[]>emptyMap()))
        );
        Assert.assertEquals(
                "https://example.com/home",
                RequestParameterUtil.getParameterWithOutCode(mockRequest("https://example.com/home", null))
        );
    }

}
