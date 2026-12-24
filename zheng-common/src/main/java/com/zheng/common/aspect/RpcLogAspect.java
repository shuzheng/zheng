package com.zheng.common.aspect;

import com.alibaba.dubbo.common.URL;
import com.alibaba.dubbo.rpc.RpcContext;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.After;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Before;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * rpc提供者和消费者日志打印
 * Created by ZhangShuzheng on 2017/4/19.
 */
public class RpcLogAspect {

	private static final Logger LOGGER = LoggerFactory.getLogger(RpcLogAspect.class);

	@Before("execution(* *..rpc..*.*(..))")
	public void doBeforeInServiceLayer(JoinPoint joinPoint) {
		LOGGER.debug("doBeforeInServiceLayer");
	}

	@After("execution(* *..rpc..*.*(..))")
	public void doAfterInServiceLayer(JoinPoint joinPoint) {
		LOGGER.debug("doAfterInServiceLayer");
	}

	@Around("execution(* *..rpc..*.*(..))")
	public Object doAround(ProceedingJoinPoint pjp) throws Throwable {
		long startTime = System.currentTimeMillis();
		try {
			return pjp.proceed();
		} finally {
			long spendTime = System.currentTimeMillis() - startTime;
			RpcContext context = RpcContext.getContext();
			URL url = context != null ? context.getUrl() : null;
			boolean consumerSide = url != null && context.isConsumerSide();
			String ip = context != null ? context.getRemoteHost() : null;
			String rpcUrl = url != null ? url.getParameter("application") : null;
			LOGGER.info("consumerSide={}, ip={}, url={}, spendTime={}ms", consumerSide, ip, rpcUrl, spendTime);
		}
	}

}
