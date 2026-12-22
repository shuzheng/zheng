package com.zheng.oss.web.controller;

import com.alibaba.fastjson.JSONObject;
import com.zheng.oss.common.constant.OssConstant;
import com.zheng.oss.common.constant.OssResult;
import com.zheng.oss.common.constant.OssResultConstant;
import com.zheng.oss.web.service.AliyunOssService;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.json.MappingJacksonValue;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.regex.Pattern;

/**
 * Created by ZhangShuzheng on 2017/5/15.
 */
@Controller
@RequestMapping("/aliyun/oss")
public class AliyunOssController {

	private static final Logger LOGGER = LoggerFactory.getLogger(AliyunOssController.class);

	private static final int MAX_JSONP_CALLBACK_LENGTH = 128;

	private static final Pattern JSONP_CALLBACK_PATTERN =
			Pattern.compile("^[A-Za-z_$][A-Za-z0-9_$]*(\\.[A-Za-z_$][A-Za-z0-9_$]*)*$");

	@Autowired
	private AliyunOssService aliyunOssService;

	static boolean isValidJsonpCallback(String callback) {
		if (StringUtils.isBlank(callback) || callback.length() > MAX_JSONP_CALLBACK_LENGTH) {
			return false;
		}
		return JSONP_CALLBACK_PATTERN.matcher(callback).matches();
	}

	/**
	 * 签名生成
	 * @param callback 跨域请求
	 * @return
	 */
	@GetMapping("/policy")
	@ResponseBody
	//@CrossOrigin(origins = "*", methods = RequestMethod.GET) // 该注解不支持JDK1.7
	public Object policy(@RequestParam(required = false) String callback) {
		if (StringUtils.isBlank(callback)) {
			return aliyunOssService.policy();
		}
		if (!isValidJsonpCallback(callback)) {
			LOGGER.warn("Rejected invalid JSONP callback parameter");
			return ResponseEntity.status(HttpStatus.BAD_REQUEST)
					.body(new OssResult(OssResultConstant.FAILED, "Invalid callback parameter"));
		}
		JSONObject result = aliyunOssService.policy();
		MappingJacksonValue jsonp = new MappingJacksonValue(result);
		jsonp.setJsonpFunction(callback);
		return jsonp;
	}

	/**
	 * 上传成功回调方法
	 * @param request
	 * @return
	 */
	@PostMapping("callback")
	@ResponseBody
	public Object callback(HttpServletRequest request) {
		JSONObject data = new JSONObject();
		String filename = request.getParameter("filename");
		filename = "http://".concat(OssConstant.ALIYUN_OSS_BUCKET_NAME).concat(".").concat(OssConstant.ALIYUN_OSS_ENDPOINT).concat("/").concat(filename);
		data.put("filename", filename);
		data.put("size", request.getParameter("size"));
		data.put("mimeType", request.getParameter("mimeType"));
		data.put("width", request.getParameter("width"));
		data.put("height", request.getParameter("height"));
		return new OssResult(OssResultConstant.SUCCESS, data);
	}

}
