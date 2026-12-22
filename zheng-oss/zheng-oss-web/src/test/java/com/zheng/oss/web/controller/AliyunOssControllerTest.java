package com.zheng.oss.web.controller;

import com.alibaba.fastjson.JSONObject;
import com.zheng.oss.common.constant.OssResult;
import com.zheng.oss.common.constant.OssResultConstant;
import com.zheng.oss.web.service.AliyunOssService;
import org.junit.Assert;
import org.junit.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.json.MappingJacksonValue;

import java.lang.reflect.Field;
import java.util.concurrent.atomic.AtomicInteger;

public class AliyunOssControllerTest {

	@Test
	public void testIsValidJsonpCallbackAcceptsValidIdentifiers() {
		Assert.assertTrue(AliyunOssController.isValidJsonpCallback("callback"));
		Assert.assertTrue(AliyunOssController.isValidJsonpCallback("jQuery11240567890_1494835200000"));
		Assert.assertTrue(AliyunOssController.isValidJsonpCallback("window.myApp.onPolicyLoaded"));
		Assert.assertTrue(AliyunOssController.isValidJsonpCallback("$cb_1"));
	}

	@Test
	public void testIsValidJsonpCallbackRejectsUnsafeOrMalformedValues() {
		Assert.assertFalse(AliyunOssController.isValidJsonpCallback(null));
		Assert.assertFalse(AliyunOssController.isValidJsonpCallback(""));
		Assert.assertFalse(AliyunOssController.isValidJsonpCallback("   "));
		Assert.assertFalse(AliyunOssController.isValidJsonpCallback("<script>alert(1)</script>"));
		Assert.assertFalse(AliyunOssController.isValidJsonpCallback("alert(1);//"));
		Assert.assertFalse(AliyunOssController.isValidJsonpCallback("cb;alert(1)"));
		Assert.assertFalse(AliyunOssController.isValidJsonpCallback("cb\nalert(1)"));
		Assert.assertFalse(AliyunOssController.isValidJsonpCallback("123invalid"));
		Assert.assertFalse(AliyunOssController.isValidJsonpCallback(".leadingDot"));
		Assert.assertFalse(AliyunOssController.isValidJsonpCallback("trailingDot."));
		Assert.assertFalse(AliyunOssController.isValidJsonpCallback("double..dot"));
		Assert.assertFalse(AliyunOssController.isValidJsonpCallback(" cb"));

		StringBuilder tooLong = new StringBuilder();
		for (int i = 0; i < 129; i++) {
			tooLong.append('a');
		}
		Assert.assertFalse(AliyunOssController.isValidJsonpCallback(tooLong.toString()));
	}

	@Test
	public void testPolicyReturnsJsonWhenCallbackBlank() throws Exception {
		AtomicInteger calls = new AtomicInteger(0);
		AliyunOssController controller = createController(calls);

		Object resp = controller.policy(null);
		Assert.assertTrue(resp instanceof JSONObject);
		Assert.assertEquals("ok", ((JSONObject) resp).getString("policy"));
		Assert.assertEquals(1, calls.get());
	}

	@Test
	public void testPolicyReturnsJsonpWhenCallbackValid() throws Exception {
		AtomicInteger calls = new AtomicInteger(0);
		AliyunOssController controller = createController(calls);

		Object resp = controller.policy("jQuery123_456");
		Assert.assertTrue(resp instanceof MappingJacksonValue);
		MappingJacksonValue jsonp = (MappingJacksonValue) resp;
		Assert.assertEquals("jQuery123_456", jsonp.getJsonpFunction());
		Assert.assertTrue(jsonp.getValue() instanceof JSONObject);
		Assert.assertEquals(1, calls.get());
	}

	@Test
	public void testPolicyRejectsInvalidCallbackWithBadRequestBeforeCallingService() throws Exception {
		AtomicInteger calls = new AtomicInteger(0);
		AliyunOssController controller = createController(calls);

		Object resp = controller.policy("<script>alert(1)</script>//");
		Assert.assertTrue(resp instanceof ResponseEntity);
		ResponseEntity<?> entity = (ResponseEntity<?>) resp;
		Assert.assertEquals(HttpStatus.BAD_REQUEST, entity.getStatusCode());
		Assert.assertTrue(entity.getBody() instanceof OssResult);
		OssResult body = (OssResult) entity.getBody();
		Assert.assertEquals(OssResultConstant.FAILED.getCode(), body.getCode());
		Assert.assertEquals(0, calls.get());
	}

	private static AliyunOssController createController(final AtomicInteger calls) throws Exception {
		AliyunOssController controller = new AliyunOssController();
		AliyunOssService stubService = new AliyunOssService() {
			@Override
			public JSONObject policy() {
				calls.incrementAndGet();
				JSONObject obj = new JSONObject();
				obj.put("policy", "ok");
				return obj;
			}
		};
		Field field = AliyunOssController.class.getDeclaredField("aliyunOssService");
		field.setAccessible(true);
		field.set(controller, stubService);
		return controller;
	}

}
