package com.zheng.common.aspect;

import com.alibaba.dubbo.common.URL;
import com.alibaba.dubbo.rpc.RpcContext;
import org.aspectj.lang.ProceedingJoinPoint;
import org.junit.After;
import org.junit.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class RpcLogAspectTest {

	@After
	public void tearDown() {
		RpcContext.removeContext();
	}

	@Test
	public void shouldNotThrowWhenRpcContextHasNoUrl() throws Throwable {
		RpcContext.removeContext();
		RpcLogAspect aspect = new RpcLogAspect();
		ProceedingJoinPoint pjp = joinPointReturning("ok");

		Object result = aspect.doAround(pjp);
		assertEquals("ok", result);
	}

	@Test
	public void shouldHandlePopulatedRpcContext() throws Throwable {
		RpcContext context = RpcContext.getContext();
		context.setUrl(URL.valueOf("dubbo://127.0.0.1:20880/com.zheng.upms.rpc.api.UpmsApiService?application=zheng-upms-rpc-service&side=consumer"));
		context.setRemoteAddress("10.0.0.1", 20880);

		RpcLogAspect aspect = new RpcLogAspect();
		ProceedingJoinPoint pjp = joinPointReturning(42);

		Object result = aspect.doAround(pjp);
		assertEquals(42, result);
	}

	@Test
	public void shouldPropagateTargetExceptionWithoutNpeInFinally() {
		RpcContext.removeContext();
		RpcLogAspect aspect = new RpcLogAspect();
		IllegalStateException expected = new IllegalStateException("rpc failed");
		ProceedingJoinPoint pjp = joinPointThrowing(expected);

		try {
			aspect.doAround(pjp);
			fail("Expected IllegalStateException to be propagated");
		} catch (Throwable t) {
			assertEquals(expected, t);
		}
	}

	@Test
	public void shouldHaveNoMutableInstanceFieldsAndSupportConcurrentCalls() throws Exception {
		for (Field field : RpcLogAspect.class.getDeclaredFields()) {
			assertTrue("RpcLogAspect should not declare non-static field: " + field.getName(),
					Modifier.isStatic(field.getModifiers()));
		}

		final RpcLogAspect aspect = new RpcLogAspect();
		int threads = 8;
		ExecutorService pool = Executors.newFixedThreadPool(threads);
		final CountDownLatch startLatch = new CountDownLatch(1);
		List<Future<String>> futures = new ArrayList<>();

		try {
			for (int i = 0; i < threads; i++) {
				final int index = i;
				futures.add(pool.submit(new Callable<String>() {
					@Override
					public String call() throws Exception {
						startLatch.await();
						try {
							if (index % 2 == 0) {
								RpcContext.getContext().setUrl(
										URL.valueOf("dubbo://127.0.0.1:20880/com.zheng.DemoService?application=app-" + index));
							} else {
								RpcContext.removeContext();
							}
							ProceedingJoinPoint pjp = joinPointReturning("res-" + index);
							aspect.doBeforeInServiceLayer(pjp);
							Object value = aspect.doAround(pjp);
							aspect.doAfterInServiceLayer(pjp);
							return (String) value;
						} catch (Throwable t) {
							throw new RuntimeException(t);
						} finally {
							RpcContext.removeContext();
						}
					}
				}));
			}

			startLatch.countDown();
			for (int i = 0; i < threads; i++) {
				assertEquals("res-" + i, futures.get(i).get(10, TimeUnit.SECONDS));
			}
		} finally {
			pool.shutdownNow();
		}
	}

	private static ProceedingJoinPoint joinPointReturning(final Object returnValue) {
		return (ProceedingJoinPoint) Proxy.newProxyInstance(
				ProceedingJoinPoint.class.getClassLoader(),
				new Class<?>[]{ProceedingJoinPoint.class},
				(proxy, method, args) -> {
					if ("proceed".equals(method.getName())) {
						return returnValue;
					}
					return null;
				});
	}

	private static ProceedingJoinPoint joinPointThrowing(final Throwable error) {
		return (ProceedingJoinPoint) Proxy.newProxyInstance(
				ProceedingJoinPoint.class.getClassLoader(),
				new Class<?>[]{ProceedingJoinPoint.class},
				(proxy, method, args) -> {
					if ("proceed".equals(method.getName())) {
						throw error;
					}
					return null;
				});
	}

}
