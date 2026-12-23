package com.zheng.upms.client.shiro.filter;

import com.alibaba.fastjson.JSONObject;
import com.zheng.common.util.PropertiesFileUtil;
import com.zheng.common.util.RedisUtil;
import com.zheng.upms.client.shiro.session.UpmsSessionDao;
import com.zheng.upms.client.util.RequestParameterUtil;
import com.zheng.upms.common.constant.UpmsConstant;
import org.apache.commons.lang3.StringUtils;
import org.apache.http.HttpEntity;
import org.apache.http.HttpStatus;
import org.apache.http.NameValuePair;
import org.apache.http.client.config.RequestConfig;
import org.apache.http.client.entity.UrlEncodedFormEntity;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.message.BasicNameValuePair;
import org.apache.http.util.EntityUtils;
import org.apache.shiro.authc.UsernamePasswordToken;
import org.apache.shiro.session.Session;
import org.apache.shiro.subject.Subject;
import org.apache.shiro.web.filter.authc.AuthenticationFilter;
import org.apache.shiro.web.util.WebUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import redis.clients.jedis.Jedis;

import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * 重写authc过滤器
 * Created by shuzheng on 2017/3/11.
 */
public class UpmsAuthenticationFilter extends AuthenticationFilter {

    private static final Logger LOGGER = LoggerFactory.getLogger(UpmsAuthenticationFilter.class);

    // 局部会话key
    private final static String ZHENG_UPMS_CLIENT_SESSION_ID = "zheng-upms-client-session-id";
    // 单点同一个code所有局部会话key
    private final static String ZHENG_UPMS_CLIENT_SESSION_IDS = "zheng-upms-client-session-ids";

    static final int CODE_VERIFY_CONNECT_TIMEOUT_MS = 5000;
    static final int CODE_VERIFY_CONNECTION_REQUEST_TIMEOUT_MS = 5000;
    static final int CODE_VERIFY_SOCKET_TIMEOUT_MS = 10000;

    @Autowired
    UpmsSessionDao upmsSessionDao;

    static boolean hasSsoCallbackParam(ServletRequest request) {
        return null != request
                && (null != request.getParameter("upms_code") || null != request.getParameter("upms_username"));
    }

    static RequestConfig buildCodeVerifyRequestConfig() {
        return RequestConfig.custom()
                .setConnectTimeout(CODE_VERIFY_CONNECT_TIMEOUT_MS)
                .setConnectionRequestTimeout(CODE_VERIFY_CONNECTION_REQUEST_TIMEOUT_MS)
                .setSocketTimeout(CODE_VERIFY_SOCKET_TIMEOUT_MS)
                .build();
    }

    static CloseableHttpClient createCodeVerifyHttpClient() {
        return HttpClients.custom()
                .setDefaultRequestConfig(buildCodeVerifyRequestConfig())
                .build();
    }

    static JSONObject parseCodeVerifyResult(String body) {
        if (StringUtils.isBlank(body)) {
            return null;
        }
        try {
            return JSONObject.parseObject(body);
        } catch (RuntimeException e) {
            LOGGER.warn("解析认证中心校验响应失败：{}", e.getMessage());
            return null;
        }
    }

    static boolean isValidCodeVerifyResult(JSONObject result, String expectedCode) {
        return result != null
                && StringUtils.isNotBlank(expectedCode)
                && 1 == result.getIntValue("code")
                && expectedCode.equals(result.getString("data"));
    }

    @Override
    protected boolean isAccessAllowed(ServletRequest request, ServletResponse response, Object mappedValue) {
        Subject subject = getSubject(request, response);
        Session session = subject.getSession();
        // 判断请求类型
        String upmsType = PropertiesFileUtil.getInstance("zheng-upms-client").get("zheng.upms.type");
        session.setAttribute(UpmsConstant.UPMS_TYPE, upmsType);
        if ("client".equals(upmsType)) {
            return validateClient(request, response);
        }
        if ("server".equals(upmsType)) {
            return subject.isAuthenticated();
        }
        return false;
    }

    @Override
    protected boolean onAccessDenied(ServletRequest request, ServletResponse response) throws Exception {
        if (response.isCommitted()) {
            return false;
        }
        StringBuffer ssoServerUrl = new StringBuffer(PropertiesFileUtil.getInstance("zheng-upms-client").get("zheng.upms.sso.server.url"));
        // server需要登录
        String upmsType = PropertiesFileUtil.getInstance("zheng-upms-client").get("zheng.upms.type");
        if ("server".equals(upmsType)) {
            WebUtils.toHttp(response).sendRedirect(ssoServerUrl.append("/sso/login").toString());
            return false;
        }
        ssoServerUrl.append("/sso/index").append("?").append("appid").append("=").append(PropertiesFileUtil.getInstance("zheng-upms-client").get("zheng.upms.appID"));
        // 回跳地址
        HttpServletRequest httpServletRequest = WebUtils.toHttp(request);
        StringBuffer backurl = httpServletRequest.getRequestURL();
        String queryString = httpServletRequest.getQueryString();
        if (StringUtils.isNotBlank(queryString)) {
            backurl.append("?").append(queryString);
        }
        ssoServerUrl.append("&").append("backurl").append("=").append(URLEncoder.encode(backurl.toString(), "utf-8"));
        WebUtils.toHttp(response).sendRedirect(ssoServerUrl.toString());
        return false;
    }

    /**
     * 认证中心登录成功带回code
     * @param request
     */
    private boolean validateClient(ServletRequest request, ServletResponse response) {
        Subject subject = getSubject(request, response);
        Session session = subject.getSession();
        String sessionId = session.getId().toString();
        int timeOut = (int) session.getTimeout() / 1000;
        // 判断局部会话是否登录
        String cacheClientSession = RedisUtil.get(ZHENG_UPMS_CLIENT_SESSION_ID + "_" + session.getId());
        if (StringUtils.isNotBlank(cacheClientSession)) {
            // 更新code有效期
            RedisUtil.set(ZHENG_UPMS_CLIENT_SESSION_ID + "_" + sessionId, cacheClientSession, timeOut);
            // 更新 code 对应局部会话集合的有效期；取出的 Jedis 放在 finally 中归还连接池，避免 expire 抛异常时泄漏连接
            Jedis jedis = RedisUtil.getJedis();
            try {
                if (null != jedis) {
                    jedis.expire(ZHENG_UPMS_CLIENT_SESSION_IDS + "_" + cacheClientSession, timeOut);
                }
            } finally {
                if (null != jedis) {
                    jedis.close();
                }
            }
            // 移除 url 中的 upms_code / upms_username 参数（避免误判普通业务参数 code 引发无限重定向）
            if (hasSsoCallbackParam(request)) {
                String backUrl = RequestParameterUtil.getParameterWithOutCode(WebUtils.toHttp(request));
                HttpServletResponse httpServletResponse = WebUtils.toHttp(response);
                try {
                    httpServletResponse.sendRedirect(backUrl);
                } catch (IOException e) {
                    LOGGER.error("局部会话已登录，移除upms_code参数跳转出错：", e);
                }
                return false;
            }
            return true;
        }
        // 判断是否有认证中心code
        String code = request.getParameter("upms_code");
        // 已拿到code
        if (StringUtils.isNotBlank(code)) {
            // HttpPost去校验code，显式配置超时并在 try-with-resources 中关闭客户端与响应，避免阻塞和连接泄漏
            try (CloseableHttpClient httpclient = createCodeVerifyHttpClient()) {
                String ssoServerUrl = PropertiesFileUtil.getInstance("zheng-upms-client").get("zheng.upms.sso.server.url");
                HttpPost httpPost = new HttpPost(ssoServerUrl + "/sso/code");

                List<NameValuePair> nameValuePairs = new ArrayList<>();
                nameValuePairs.add(new BasicNameValuePair("code", code));
                httpPost.setEntity(new UrlEncodedFormEntity(nameValuePairs, StandardCharsets.UTF_8));

                try (CloseableHttpResponse httpResponse = httpclient.execute(httpPost)) {
                    if (httpResponse.getStatusLine().getStatusCode() == HttpStatus.SC_OK) {
                        HttpEntity httpEntity = httpResponse.getEntity();
                        String body = httpEntity == null ? null : EntityUtils.toString(httpEntity, StandardCharsets.UTF_8);
                        JSONObject result = parseCodeVerifyResult(body);
                        if (isValidCodeVerifyResult(result, code)) {
                            // 只使用认证中心与 code 绑定的用户名，忽略请求参数 upms_username
                            String username = result.getString("username");
                            if (StringUtils.isBlank(username)) {
                                LOGGER.warn("认证中心未返回与 code 绑定的用户名，拒绝登录");
                                return false;
                            }
                            // 局部会话关联认证中心返回的全局 sessionCode，确保一次性 code 消费后仍支持单点退出
                            String sessionCode = result.getString("sessionCode");
                            String clientSessionCode = StringUtils.isNotBlank(sessionCode) ? sessionCode : code;
                            // code校验正确，创建局部会话
                            RedisUtil.set(ZHENG_UPMS_CLIENT_SESSION_ID + "_" + sessionId, clientSessionCode, timeOut);
                            // 保存code对应的局部会话sessionId，方便退出操作
                            RedisUtil.sadd(ZHENG_UPMS_CLIENT_SESSION_IDS + "_" + clientSessionCode, sessionId, timeOut);
                            // 这里取出的 Jedis 必须归还连接池，否则每次 code 校验成功都会泄漏一个连接
                            Jedis jedis = RedisUtil.getJedis();
                            try {
                                LOGGER.debug("当前sessionCode={}，对应的注册系统个数：{}个", clientSessionCode, jedis == null ? null : jedis.scard(ZHENG_UPMS_CLIENT_SESSION_IDS + "_" + clientSessionCode));
                            } finally {
                                if (null != jedis) {
                                    jedis.close();
                                }
                            }
                            // 移除url中的token参数
                            String backUrl = RequestParameterUtil.getParameterWithOutCode(WebUtils.toHttp(request));
                            // 返回请求资源
                            try {
                                subject.login(new UsernamePasswordToken(username, ""));
                                HttpServletResponse httpServletResponse = WebUtils.toHttp(response);
                                httpServletResponse.sendRedirect(backUrl);
                                return false;
                            } catch (IOException e) {
                                LOGGER.error("已拿到code，移除code参数跳转出错：", e);
                            }
                        } else if (result != null) {
                            LOGGER.warn("校验 upms_code 失败：{}", result.getString("data"));
                        }
                    }
                }
            } catch (IOException e) {
                LOGGER.error("验证token失败：", e);
            }
        }
        return false;
    }

}
