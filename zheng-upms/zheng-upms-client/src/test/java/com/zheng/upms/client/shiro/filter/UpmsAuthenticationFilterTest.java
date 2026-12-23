package com.zheng.upms.client.shiro.filter;

import com.alibaba.fastjson.JSONObject;
import org.apache.http.client.config.RequestConfig;
import org.apache.http.impl.client.CloseableHttpClient;
import org.junit.Assert;
import org.junit.Test;

import javax.servlet.ServletRequest;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * UpmsAuthenticationFilter 单元测试
 */
public class UpmsAuthenticationFilterTest {

    private static HttpServletRequest mockRequest(final Map<String, String> params) {
        return (HttpServletRequest) Proxy.newProxyInstance(
                HttpServletRequest.class.getClassLoader(),
                new Class<?>[]{HttpServletRequest.class},
                new InvocationHandler() {
                    @Override
                    public Object invoke(Object proxy, Method method, Object[] args) {
                        if ("getParameter".equals(method.getName()) && args != null && args.length == 1) {
                            return params.get(args[0]);
                        }
                        return null;
                    }
                }
        );
    }

    private static HttpServletResponse mockResponse(final boolean committed, final AtomicBoolean redirected) {
        return (HttpServletResponse) Proxy.newProxyInstance(
                HttpServletResponse.class.getClassLoader(),
                new Class<?>[]{HttpServletResponse.class},
                new InvocationHandler() {
                    @Override
                    public Object invoke(Object proxy, Method method, Object[] args) {
                        if ("isCommitted".equals(method.getName())) {
                            return committed;
                        }
                        if ("sendRedirect".equals(method.getName())) {
                            redirected.set(true);
                            return null;
                        }
                        return null;
                    }
                }
        );
    }

    @Test
    public void testHasSsoCallbackParamIgnoresOrdinaryCodeParam() {
        Map<String, String> ordinaryCode = Collections.singletonMap("code", "200");
        Assert.assertFalse(UpmsAuthenticationFilter.hasSsoCallbackParam(mockRequest(ordinaryCode)));
        Assert.assertFalse(UpmsAuthenticationFilter.hasSsoCallbackParam((ServletRequest) null));

        Map<String, String> upmsCode = Collections.singletonMap("upms_code", "ticket-1");
        Assert.assertTrue(UpmsAuthenticationFilter.hasSsoCallbackParam(mockRequest(upmsCode)));

        Map<String, String> upmsUsername = new HashMap<>();
        upmsUsername.put("upms_username", "alice");
        Assert.assertTrue(UpmsAuthenticationFilter.hasSsoCallbackParam(mockRequest(upmsUsername)));
    }

    @Test
    public void testOnAccessDeniedSkipsRedirectWhenResponseAlreadyCommitted() throws Exception {
        UpmsAuthenticationFilter filter = new UpmsAuthenticationFilter();
        AtomicBoolean redirected = new AtomicBoolean(false);
        HttpServletRequest request = mockRequest(Collections.<String, String>emptyMap());
        HttpServletResponse response = mockResponse(true, redirected);

        Assert.assertFalse(filter.onAccessDenied(request, response));
        Assert.assertFalse(redirected.get());
    }

    @Test
    public void testBuildCodeVerifyRequestConfigHasExplicitTimeouts() throws Exception {
        RequestConfig config = UpmsAuthenticationFilter.buildCodeVerifyRequestConfig();
        Assert.assertEquals(UpmsAuthenticationFilter.CODE_VERIFY_CONNECT_TIMEOUT_MS, config.getConnectTimeout());
        Assert.assertEquals(UpmsAuthenticationFilter.CODE_VERIFY_CONNECTION_REQUEST_TIMEOUT_MS, config.getConnectionRequestTimeout());
        Assert.assertEquals(UpmsAuthenticationFilter.CODE_VERIFY_SOCKET_TIMEOUT_MS, config.getSocketTimeout());

        try (CloseableHttpClient client = UpmsAuthenticationFilter.createCodeVerifyHttpClient()) {
            Assert.assertNotNull(client);
        }
    }

    @Test
    public void testParseAndValidateCodeVerifyResultHandlesMalformedAndNullSafely() {
        Assert.assertNull(UpmsAuthenticationFilter.parseCodeVerifyResult(null));
        Assert.assertNull(UpmsAuthenticationFilter.parseCodeVerifyResult("   "));
        Assert.assertNull(UpmsAuthenticationFilter.parseCodeVerifyResult("not-json"));

        JSONObject ok = UpmsAuthenticationFilter.parseCodeVerifyResult("{\"code\":1,\"data\":\"t1\",\"username\":\"alice\"}");
        Assert.assertTrue(UpmsAuthenticationFilter.isValidCodeVerifyResult(ok, "t1"));
        Assert.assertFalse(UpmsAuthenticationFilter.isValidCodeVerifyResult(ok, "t2"));
        Assert.assertFalse(UpmsAuthenticationFilter.isValidCodeVerifyResult(ok, ""));

        JSONObject nullData = UpmsAuthenticationFilter.parseCodeVerifyResult("{\"code\":1,\"data\":null}");
        Assert.assertFalse(UpmsAuthenticationFilter.isValidCodeVerifyResult(nullData, "t1"));

        JSONObject failCode = UpmsAuthenticationFilter.parseCodeVerifyResult("{\"code\":0,\"data\":\"t1\"}");
        Assert.assertFalse(UpmsAuthenticationFilter.isValidCodeVerifyResult(failCode, "t1"));
        Assert.assertFalse(UpmsAuthenticationFilter.isValidCodeVerifyResult(null, "t1"));
    }

}
