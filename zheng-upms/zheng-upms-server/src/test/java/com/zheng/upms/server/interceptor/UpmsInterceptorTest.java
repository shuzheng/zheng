package com.zheng.upms.server.interceptor;

import com.zheng.upms.dao.model.UpmsUser;
import com.zheng.upms.rpc.api.UpmsApiService;
import org.apache.shiro.subject.Subject;
import org.apache.shiro.util.ThreadContext;
import org.junit.After;
import org.junit.Assert;
import org.junit.Test;

import javax.servlet.http.HttpServletRequest;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * UpmsInterceptor 单元测试
 */
public class UpmsInterceptorTest {

    @After
    public void tearDown() {
        ThreadContext.unbindSubject();
    }

    private static Subject mockSubject(final Object principal) {
        return (Subject) Proxy.newProxyInstance(
                Subject.class.getClassLoader(),
                new Class<?>[]{Subject.class},
                new InvocationHandler() {
                    @Override
                    public Object invoke(Object proxy, Method method, Object[] args) {
                        if ("getPrincipal".equals(method.getName())) {
                            return principal;
                        }
                        return null;
                    }
                }
        );
    }

    private static HttpServletRequest mockRequest(final String xRequestedWith, final Map<String, Object> attrs) {
        return (HttpServletRequest) Proxy.newProxyInstance(
                HttpServletRequest.class.getClassLoader(),
                new Class<?>[]{HttpServletRequest.class},
                new InvocationHandler() {
                    @Override
                    public Object invoke(Object proxy, Method method, Object[] args) {
                        if ("getHeader".equals(method.getName()) && "X-Requested-With".equals(args[0])) {
                            return xRequestedWith;
                        }
                        if ("setAttribute".equals(method.getName())) {
                            attrs.put((String) args[0], args[1]);
                            return null;
                        }
                        if ("getAttribute".equals(method.getName())) {
                            return attrs.get(args[0]);
                        }
                        return null;
                    }
                }
        );
    }

    private static UpmsApiService mockApiService(final UpmsUser user, final AtomicInteger callCount) {
        return (UpmsApiService) Proxy.newProxyInstance(
                UpmsApiService.class.getClassLoader(),
                new Class<?>[]{UpmsApiService.class},
                new InvocationHandler() {
                    @Override
                    public Object invoke(Object proxy, Method method, Object[] args) {
                        if ("selectUpmsUserByUsername".equals(method.getName())) {
                            callCount.incrementAndGet();
                            return user;
                        }
                        return null;
                    }
                }
        );
    }

    @Test
    public void testPreHandleSkipsLookupWhenPrincipalMissingOrInvalid() throws Exception {
        UpmsInterceptor interceptor = new UpmsInterceptor();
        AtomicInteger calls = new AtomicInteger();
        interceptor.upmsApiService = mockApiService(new UpmsUser(), calls);

        for (Object principal : new Object[]{null, "", "   ", Integer.valueOf(42)}) {
            ThreadContext.bind(mockSubject(principal));
            Map<String, Object> attrs = new HashMap<String, Object>();
            boolean allowed = interceptor.preHandle(mockRequest(null, attrs), null, null);
            Assert.assertTrue(allowed);
            Assert.assertFalse(attrs.containsKey("upmsUser"));
        }
        Assert.assertEquals(0, calls.get());
    }

    @Test
    public void testPreHandleSkipsLookupForAjaxRequests() throws Exception {
        UpmsInterceptor interceptor = new UpmsInterceptor();
        AtomicInteger calls = new AtomicInteger();
        interceptor.upmsApiService = mockApiService(new UpmsUser(), calls);
        ThreadContext.bind(mockSubject("alice"));

        Map<String, Object> attrs = new HashMap<String, Object>();
        boolean allowed = interceptor.preHandle(mockRequest("XMLHttpRequest", attrs), null, null);
        Assert.assertTrue(allowed);
        Assert.assertEquals(0, calls.get());
        Assert.assertFalse(attrs.containsKey("upmsUser"));
    }

    @Test
    public void testPreHandleLoadsUserWhenPrincipalPresent() throws Exception {
        UpmsUser alice = new UpmsUser();
        alice.setUserId(7);
        alice.setUsername("alice");

        UpmsInterceptor interceptor = new UpmsInterceptor();
        AtomicInteger calls = new AtomicInteger();
        interceptor.upmsApiService = mockApiService(alice, calls);
        ThreadContext.bind(mockSubject("alice"));

        Map<String, Object> attrs = new HashMap<String, Object>();
        boolean allowed = interceptor.preHandle(mockRequest(null, attrs), null, null);
        Assert.assertTrue(allowed);
        Assert.assertEquals(1, calls.get());
        Assert.assertSame(alice, attrs.get("upmsUser"));
    }
}
