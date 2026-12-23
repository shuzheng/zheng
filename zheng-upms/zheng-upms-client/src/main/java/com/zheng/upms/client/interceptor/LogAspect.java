package com.zheng.upms.client.interceptor;

import com.alibaba.fastjson.JSON;
import com.zheng.common.util.RequestUtil;
import com.zheng.upms.dao.model.UpmsLog;
import com.zheng.upms.rpc.api.UpmsApiService;
import io.swagger.annotations.ApiOperation;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.shiro.authz.annotation.RequiresPermissions;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.Signature;
import org.aspectj.lang.annotation.After;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;
import java.lang.reflect.Method;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * 日志记录AOP实现
 * Created by ZhangShuzheng on 2017/3/14.
 */
@Aspect
public class LogAspect {

	private static final Logger LOGGER = LoggerFactory.getLogger(LogAspect.class);

	private static final String MASKED_VALUE = "******";

	private static final String[] SENSITIVE_KEYWORDS = {
			"password", "passwd", "pwd", "secret", "token", "upms_code"
	};

	@Autowired
	UpmsApiService upmsApiService;

	@Before("execution(* *..controller..*.*(..))")
	public void doBeforeInServiceLayer(JoinPoint joinPoint) {
		LOGGER.debug("doBeforeInServiceLayer");
	}

	@After("execution(* *..controller..*.*(..))")
	public void doAfterInServiceLayer(JoinPoint joinPoint) {
		LOGGER.debug("doAfterInServiceLayer");
	}

	@Around("execution(* *..controller..*.*(..))")
	public Object doAround(ProceedingJoinPoint pjp) throws Throwable {
		// 获取request
		RequestAttributes requestAttributes = RequestContextHolder.getRequestAttributes();
		if (!(requestAttributes instanceof ServletRequestAttributes)) {
			return pjp.proceed();
		}
		HttpServletRequest request = ((ServletRequestAttributes) requestAttributes).getRequest();
		if (null == request) {
			return pjp.proceed();
		}

		long startTime = System.currentTimeMillis();
		Object result = pjp.proceed();
		long endTime = System.currentTimeMillis();

		try {
			UpmsLog upmsLog = new UpmsLog();
			// 从注解中获取操作名称、权限值
			Signature signature = pjp.getSignature();
			if (signature instanceof MethodSignature) {
				MethodSignature methodSignature = (MethodSignature) signature;
				Method method = methodSignature.getMethod();
				if (null != method) {
					if (method.isAnnotationPresent(ApiOperation.class)) {
						ApiOperation log = method.getAnnotation(ApiOperation.class);
						upmsLog.setDescription(log.value());
					}
					if (method.isAnnotationPresent(RequiresPermissions.class)) {
						RequiresPermissions requiresPermissions = method.getAnnotation(RequiresPermissions.class);
						String[] permissions = requiresPermissions.value();
						if (null != permissions && permissions.length > 0) {
							upmsLog.setPermissions(permissions[0]);
						}
					}
				}
			}

			long elapsed = Math.max(0L, endTime - startTime);
			LOGGER.debug("doAround>>>result={},耗时：{}", result, elapsed);

			upmsLog.setBasePath(RequestUtil.getBasePath(request));
			upmsLog.setIp(RequestUtil.getIpAddr(request));
			upmsLog.setMethod(request.getMethod());
			if ("GET".equalsIgnoreCase(request.getMethod())) {
				upmsLog.setParameter(sanitizeQueryString(request.getQueryString()));
			} else {
				upmsLog.setParameter(formatParameterMap(request.getParameterMap()));
			}
			upmsLog.setResult(safeToJson(result));
			upmsLog.setSpendTime((int) Math.min(elapsed, Integer.MAX_VALUE));
			upmsLog.setStartTime(startTime);
			upmsLog.setUri(request.getRequestURI());
			upmsLog.setUrl(ObjectUtils.toString(request.getRequestURL()));
			upmsLog.setUserAgent(request.getHeader("User-Agent"));
			upmsLog.setUsername(ObjectUtils.toString(request.getUserPrincipal()));
			if (null != upmsApiService) {
				upmsApiService.insertUpmsLogSelective(upmsLog);
			}
		} catch (Exception e) {
			LOGGER.warn("记录操作日志失败", e);
		}
		return result;
	}

	static boolean isSensitiveParam(String name) {
		if (null == name || name.isEmpty()) {
			return false;
		}
		String lower = name.toLowerCase(Locale.ROOT);
		for (String keyword : SENSITIVE_KEYWORDS) {
			if (lower.contains(keyword)) {
				return true;
			}
		}
		return false;
	}

	static String sanitizeQueryString(String queryString) {
		if (null == queryString || queryString.isEmpty()) {
			return queryString;
		}
		String[] pairs = queryString.split("&", -1);
		StringBuilder sb = new StringBuilder(queryString.length());
		for (int i = 0; i < pairs.length; i++) {
			if (i > 0) {
				sb.append('&');
			}
			String pair = pairs[i];
			int idx = pair.indexOf('=');
			if (idx < 0) {
				sb.append(pair);
			} else {
				String key = pair.substring(0, idx);
				sb.append(key).append('=');
				if (isSensitiveParam(key)) {
					sb.append(MASKED_VALUE);
				} else {
					sb.append(pair.substring(idx + 1));
				}
			}
		}
		return sb.toString();
	}

	static String formatParameterMap(Map<String, String[]> parameterMap) {
		if (null == parameterMap || parameterMap.isEmpty()) {
			return "{}";
		}
		Map<String, Object> sanitized = new LinkedHashMap<>();
		for (Map.Entry<String, String[]> entry : parameterMap.entrySet()) {
			String key = entry.getKey();
			String[] values = entry.getValue();
			if (isSensitiveParam(key)) {
				sanitized.put(key, MASKED_VALUE);
			} else if (null == values || values.length == 0) {
				sanitized.put(key, "");
			} else if (values.length == 1) {
				sanitized.put(key, values[0]);
			} else {
				sanitized.put(key, values);
			}
		}
		return JSON.toJSONString(sanitized);
	}

	private static String safeToJson(Object result) {
		try {
			return JSON.toJSONString(result);
		} catch (Exception e) {
			LOGGER.debug("序列化操作日志结果失败", e);
			return ObjectUtils.toString(result);
		}
	}

}
