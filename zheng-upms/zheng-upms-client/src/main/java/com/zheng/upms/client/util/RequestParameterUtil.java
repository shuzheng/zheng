package com.zheng.upms.client.util;

import javax.servlet.http.HttpServletRequest;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * request参数工具类
 * Created by shuzheng on 2017/1/19.
 */
public class RequestParameterUtil {

    /**
     * 移除url中的code、username参数
     * @param request
     * @return
     */
    public static String getParameterWithOutCode(HttpServletRequest request) {
        StringBuffer backUrl = request.getRequestURL();
        StringBuilder params = new StringBuilder();
        Map<String, String[]> parameterMap = request.getParameterMap();
        if (null != parameterMap) {
            for (Map.Entry<String, String[]> entry : parameterMap.entrySet()) {
                String key = entry.getKey();
                if (null == key || "upms_code".equals(key) || "upms_username".equals(key)) {
                    continue;
                }
                String[] values = entry.getValue();
                if (null == values || values.length == 0) {
                    continue;
                }
                String encodedKey = encode(key);
                for (String value : values) {
                    if (params.length() > 0) {
                        params.append("&");
                    }
                    params.append(encodedKey).append("=").append(encode(null == value ? "" : value));
                }
            }
        }
        if (params.length() > 0) {
            backUrl = backUrl.append("?").append(params);
        }
        return backUrl.toString();
    }

    private static String encode(String value) {
        try {
            return URLEncoder.encode(value, StandardCharsets.UTF_8.name());
        } catch (UnsupportedEncodingException e) {
            throw new IllegalStateException("UTF-8 encoding not supported", e);
        }
    }

}
