package com.zheng.upms.client.interceptor;

import com.zheng.upms.dao.model.UpmsLog;
import com.zheng.upms.rpc.api.UpmsApiService;
import io.swagger.annotations.ApiOperation;
import org.apache.shiro.authz.annotation.RequiresPermissions;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.reflect.MethodSignature;
import org.junit.After;
import org.junit.Assert;
import org.junit.Test;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/**
 * LogAspect 单元测试
 */
public class LogAspectTest {

    @After
    public void tearDown() {
        RequestContextHolder.resetRequestAttributes();
    }

    @ApiOperation(value = "创建用户")
    @RequiresPermissions("upms:user:create")
    public String sampleControllerMethod() {
        return "ok";
    }

    private static HttpServletRequest mockRequest(final String method,
                                                  final String queryString,
                                                  final Map<String, String[]> paramMap,
                                                  final String uri) {
        return (HttpServletRequest) Proxy.newProxyInstance(
                HttpServletRequest.class.getClassLoader(),
                new Class<?>[]{HttpServletRequest.class},
                new InvocationHandler() {
                    @Override
                    public Object invoke(Object proxy, Method m, Object[] args) {
                        switch (m.getName()) {
                            case "getScheme":
                                return "https";
                            case "getServerName":
                                return "upms.example.com";
                            case "getServerPort":
                                return 443;
                            case "getRemoteAddr":
                                return "127.0.0.1";
                            case "getMethod":
                                return method;
                            case "getQueryString":
                                return queryString;
                            case "getParameterMap":
                                return paramMap;
                            case "getRequestURI":
                                return uri;
                            case "getRequestURL":
                                return new StringBuffer("https://upms.example.com" + uri);
                            case "getHeader":
                                return "User-Agent".equals(args != null && args.length > 0 ? args[0] : null)
                                        ? "JUnit-Agent" : null;
                            default:
                                return null;
                        }
                    }
                }
        );
    }

    private static ProceedingJoinPoint mockJoinPoint(final Method targetMethod, final Callable<Object> action) {
        final MethodSignature signature = (MethodSignature) Proxy.newProxyInstance(
                MethodSignature.class.getClassLoader(),
                new Class<?>[]{MethodSignature.class},
                new InvocationHandler() {
                    @Override
                    public Object invoke(Object proxy, Method m, Object[] args) {
                        if ("getMethod".equals(m.getName())) {
                            return targetMethod;
                        }
                        return null;
                    }
                }
        );
        return (ProceedingJoinPoint) Proxy.newProxyInstance(
                ProceedingJoinPoint.class.getClassLoader(),
                new Class<?>[]{ProceedingJoinPoint.class},
                new InvocationHandler() {
                    @Override
                    public Object invoke(Object proxy, Method m, Object[] args) throws Throwable {
                        if ("proceed".equals(m.getName())) {
                            return action.call();
                        }
                        if ("getSignature".equals(m.getName())) {
                            return signature;
                        }
                        return null;
                    }
                }
        );
    }

    private static UpmsApiService recordingService(final List<UpmsLog> recorded, final boolean throwOnInsert) {
        return (UpmsApiService) Proxy.newProxyInstance(
                UpmsApiService.class.getClassLoader(),
                new Class<?>[]{UpmsApiService.class},
                new InvocationHandler() {
                    @Override
                    public Object invoke(Object proxy, Method m, Object[] args) {
                        if ("insertUpmsLogSelective".equals(m.getName()) && args != null && args.length == 1) {
                            if (throwOnInsert) {
                                throw new RuntimeException("db unavailable");
                            }
                            recorded.add((UpmsLog) args[0]);
                            return 1;
                        }
                        return 0;
                    }
                }
        );
    }

    @Test
    public void proceedsWithoutRequestAttributes() throws Throwable {
        RequestContextHolder.resetRequestAttributes();
        LogAspect aspect = new LogAspect();
        List<UpmsLog> recorded = new CopyOnWriteArrayList<>();
        aspect.upmsApiService = recordingService(recorded, false);

        Method method = LogAspectTest.class.getMethod("sampleControllerMethod");
        ProceedingJoinPoint pjp = mockJoinPoint(method, new Callable<Object>() {
            @Override
            public Object call() {
                return "no-http-result";
            }
        });

        Object res = aspect.doAround(pjp);
        Assert.assertEquals("no-http-result", res);
        Assert.assertTrue(recorded.isEmpty());
    }

    @Test
    public void masksSensitiveParametersInPostAndGet() throws Throwable {
        LogAspect aspect = new LogAspect();
        List<UpmsLog> recorded = new CopyOnWriteArrayList<>();
        aspect.upmsApiService = recordingService(recorded, false);
        Method method = LogAspectTest.class.getMethod("sampleControllerMethod");

        // POST with sensitive and normal params
        Map<String, String[]> postParams = new LinkedHashMap<>();
        postParams.put("username", new String[]{"alice"});
        postParams.put("password", new String[]{"s3cr3t"});
        postParams.put("oldPwd", new String[]{"old123"});
        postParams.put("roles", new String[]{"admin", "ops"});
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(
                mockRequest("POST", null, postParams, "/manage/user/create")
        ));
        ProceedingJoinPoint postPjp = mockJoinPoint(method, new Callable<Object>() {
            @Override
            public Object call() {
                return Collections.singletonMap("code", 1);
            }
        });
        aspect.doAround(postPjp);

        Assert.assertEquals(1, recorded.size());
        UpmsLog postLog = recorded.get(0);
        Assert.assertEquals("创建用户", postLog.getDescription());
        Assert.assertEquals("upms:user:create", postLog.getPermissions());
        Assert.assertTrue(postLog.getParameter().contains("\"username\":\"alice\""));
        Assert.assertTrue(postLog.getParameter().contains("\"password\":\"******\""));
        Assert.assertTrue(postLog.getParameter().contains("\"oldPwd\":\"******\""));
        Assert.assertFalse(postLog.getParameter().contains("s3cr3t"));
        Assert.assertFalse(postLog.getParameter().contains("old123"));
        Assert.assertFalse(postLog.getParameter().contains("[Ljava.lang.String;"));

        // GET with sensitive query params
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(
                mockRequest("GET", "page=1&upms_code=ticket123&token=abc&sort=id", Collections.<String, String[]>emptyMap(), "/manage/user/list")
        ));
        ProceedingJoinPoint getPjp = mockJoinPoint(method, new Callable<Object>() {
            @Override
            public Object call() {
                return "list-ok";
            }
        });
        aspect.doAround(getPjp);

        Assert.assertEquals(2, recorded.size());
        UpmsLog getLog = recorded.get(1);
        Assert.assertEquals("page=1&upms_code=******&token=******&sort=id", getLog.getParameter());
    }

    @Test
    public void concurrentRequestsHaveIndependentTimings() throws Throwable {
        final LogAspect aspect = new LogAspect();
        final List<UpmsLog> recorded = new CopyOnWriteArrayList<>();
        aspect.upmsApiService = recordingService(recorded, false);
        final Method method = LogAspectTest.class.getMethod("sampleControllerMethod");

        final CountDownLatch slowEntered = new CountDownLatch(1);
        final CountDownLatch fastFinished = new CountDownLatch(1);
        final AtomicReference<Throwable> slowError = new AtomicReference<>();

        Thread slowThread = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(
                            mockRequest("GET", "req=slow", Collections.<String, String[]>emptyMap(), "/slow")
                    ));
                    aspect.doAround(mockJoinPoint(method, new Callable<Object>() {
                        @Override
                        public Object call() throws Exception {
                            slowEntered.countDown();
                            fastFinished.await(5, TimeUnit.SECONDS);
                            Thread.sleep(60);
                            return "slow";
                        }
                    }));
                } catch (Throwable t) {
                    slowError.set(t);
                } finally {
                    RequestContextHolder.resetRequestAttributes();
                }
            }
        });
        slowThread.start();
        Assert.assertTrue(slowEntered.await(5, TimeUnit.SECONDS));

        // Fast request starts after slow request, sleeps 30ms, and finishes before slow request
        Thread.sleep(30);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(
                mockRequest("GET", "req=fast", Collections.<String, String[]>emptyMap(), "/fast")
        ));
        aspect.doAround(mockJoinPoint(method, new Callable<Object>() {
            @Override
            public Object call() {
                return "fast";
            }
        }));
        fastFinished.countDown();

        slowThread.join(5000);
        Assert.assertNull(slowError.get());
        Assert.assertEquals(2, recorded.size());

        UpmsLog fastLog = null;
        UpmsLog slowLog = null;
        for (UpmsLog log : recorded) {
            if ("/fast".equals(log.getUri())) {
                fastLog = log;
            } else if ("/slow".equals(log.getUri())) {
                slowLog = log;
            }
        }
        Assert.assertNotNull(fastLog);
        Assert.assertNotNull(slowLog);
        Assert.assertTrue("slow startTime should be earlier than fast startTime",
                slowLog.getStartTime() < fastLog.getStartTime());
        Assert.assertTrue("slow spendTime should be >= 60ms, was " + slowLog.getSpendTime(),
                slowLog.getSpendTime() >= 50);
        Assert.assertTrue("fast spendTime should be >= 0", fastLog.getSpendTime() >= 0);
    }

    @Test
    public void loggingFailureDoesNotBreakBusinessResult() throws Throwable {
        LogAspect aspect = new LogAspect();
        List<UpmsLog> recorded = new CopyOnWriteArrayList<>();
        aspect.upmsApiService = recordingService(recorded, true);
        Method method = LogAspectTest.class.getMethod("sampleControllerMethod");

        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(
                mockRequest("GET", "a=1", Collections.<String, String[]>emptyMap(), "/manage/test")
        ));
        Object res = aspect.doAround(mockJoinPoint(method, new Callable<Object>() {
            @Override
            public Object call() {
                return "business-ok";
            }
        }));
        Assert.assertEquals("business-ok", res);
    }

}
