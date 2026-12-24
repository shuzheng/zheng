package com.zheng.upms.client.shiro.realm;

import com.zheng.common.util.MD5Util;
import com.zheng.common.util.PropertiesFileUtil;
import com.zheng.upms.dao.model.UpmsPermission;
import com.zheng.upms.dao.model.UpmsRole;
import com.zheng.upms.dao.model.UpmsUser;
import com.zheng.upms.rpc.api.UpmsApiService;
import org.apache.commons.lang3.StringUtils;
import org.apache.shiro.authc.*;
import org.apache.shiro.authz.AuthorizationInfo;
import org.apache.shiro.authz.SimpleAuthorizationInfo;
import org.apache.shiro.realm.AuthorizingRealm;
import org.apache.shiro.subject.PrincipalCollection;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 用户认证和授权
 * Created by shuzheng on 2017/1/20.
 */
public class UpmsRealm extends AuthorizingRealm {

    private static final Logger LOGGER = LoggerFactory.getLogger(UpmsRealm.class);

    @Autowired
    private UpmsApiService upmsApiService;

    void setUpmsApiService(UpmsApiService upmsApiService) {
        this.upmsApiService = upmsApiService;
    }

    String resolveUpmsType() {
        return PropertiesFileUtil.getInstance("zheng-upms-client").get("zheng.upms.type");
    }

    private static String extractPassword(Object credentials) {
        if (credentials instanceof char[]) {
            return new String((char[]) credentials);
        }
        if (credentials instanceof String) {
            return (String) credentials;
        }
        return null;
    }

    private static boolean constantTimeEquals(String expected, String actual) {
        if (null == expected || null == actual) {
            return false;
        }
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                actual.getBytes(StandardCharsets.UTF_8)
        );
    }

    /**
     * 授权：验证权限时调用
     * @param principalCollection
     * @return
     */
    @Override
    protected AuthorizationInfo doGetAuthorizationInfo(PrincipalCollection principalCollection) {
        SimpleAuthorizationInfo simpleAuthorizationInfo = new SimpleAuthorizationInfo();
        if (null == principalCollection) {
            return simpleAuthorizationInfo;
        }
        Object primaryPrincipal = principalCollection.getPrimaryPrincipal();
        if (!(primaryPrincipal instanceof String) || StringUtils.isBlank((String) primaryPrincipal)) {
            return simpleAuthorizationInfo;
        }
        String username = (String) primaryPrincipal;
        UpmsUser upmsUser = upmsApiService.selectUpmsUserByUsername(username);
        if (null == upmsUser || null == upmsUser.getUserId()) {
            return simpleAuthorizationInfo;
        }

        // 当前用户所有角色
        List<UpmsRole> upmsRoles = upmsApiService.selectUpmsRoleByUpmsUserId(upmsUser.getUserId());
        Set<String> roles = new HashSet<>();
        if (null != upmsRoles) {
            for (UpmsRole upmsRole : upmsRoles) {
                if (null != upmsRole && StringUtils.isNotBlank(upmsRole.getName())) {
                    roles.add(upmsRole.getName());
                }
            }
        }

        // 当前用户所有权限
        List<UpmsPermission> upmsPermissions = upmsApiService.selectUpmsPermissionByUpmsUserId(upmsUser.getUserId());
        Set<String> permissions = new HashSet<>();
        if (null != upmsPermissions) {
            for (UpmsPermission upmsPermission : upmsPermissions) {
                if (null != upmsPermission && StringUtils.isNotBlank(upmsPermission.getPermissionValue())) {
                    permissions.add(upmsPermission.getPermissionValue());
                }
            }
        }

        simpleAuthorizationInfo.setStringPermissions(permissions);
        simpleAuthorizationInfo.setRoles(roles);
        return simpleAuthorizationInfo;
    }

    /**
     * 认证：登录时调用
     * @param authenticationToken
     * @return
     * @throws AuthenticationException
     */
    @Override
    protected AuthenticationInfo doGetAuthenticationInfo(AuthenticationToken authenticationToken) throws AuthenticationException {
        if (null == authenticationToken) {
            throw new UnknownAccountException();
        }
        Object principal = authenticationToken.getPrincipal();
        if (!(principal instanceof String) || StringUtils.isBlank((String) principal)) {
            throw new UnknownAccountException();
        }
        String username = (String) principal;
        String password = extractPassword(authenticationToken.getCredentials());
        // client无密认证
        String upmsType = resolveUpmsType();
        if ("client".equals(upmsType)) {
            return new SimpleAuthenticationInfo(username, null == password ? "" : password, getName());
        }

        // 查询用户信息
        UpmsUser upmsUser = upmsApiService.selectUpmsUserByUsername(username);

        if (null == upmsUser) {
            throw new UnknownAccountException();
        }
        String storedPassword = upmsUser.getPassword();
        if (null == password || StringUtils.isBlank(storedPassword)) {
            throw new IncorrectCredentialsException();
        }
        String computedPassword = MD5Util.md5(password + upmsUser.getSalt());
        if (!constantTimeEquals(storedPassword, computedPassword)) {
            throw new IncorrectCredentialsException();
        }
        if (null != upmsUser.getLocked() && upmsUser.getLocked() == 1) {
            throw new LockedAccountException();
        }

        return new SimpleAuthenticationInfo(username, password, getName());
    }

}
