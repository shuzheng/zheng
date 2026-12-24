package com.zheng.upms.client.shiro.realm;

import com.zheng.common.util.MD5Util;
import com.zheng.upms.dao.model.UpmsPermission;
import com.zheng.upms.dao.model.UpmsRole;
import com.zheng.upms.dao.model.UpmsUser;
import com.zheng.upms.rpc.api.UpmsApiService;
import org.apache.shiro.authc.*;
import org.apache.shiro.authz.AuthorizationInfo;
import org.apache.shiro.subject.SimplePrincipalCollection;
import org.junit.Assert;
import org.junit.Test;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * UpmsRealm 单元测试
 */
public class UpmsRealmTest {

    private static UpmsRealm createRealm(final String upmsType, final UpmsApiService apiService) {
        UpmsRealm realm = new UpmsRealm() {
            @Override
            String resolveUpmsType() {
                return upmsType;
            }
        };
        realm.setUpmsApiService(apiService);
        return realm;
    }

    private static UpmsApiService mockApiService(final UpmsUser user,
                                                 final List<UpmsRole> roles,
                                                 final List<UpmsPermission> permissions) {
        return (UpmsApiService) Proxy.newProxyInstance(
                UpmsApiService.class.getClassLoader(),
                new Class<?>[]{UpmsApiService.class},
                new InvocationHandler() {
                    @Override
                    public Object invoke(Object proxy, Method method, Object[] args) {
                        switch (method.getName()) {
                            case "selectUpmsUserByUsername":
                                return user;
                            case "selectUpmsRoleByUpmsUserId":
                                return roles;
                            case "selectUpmsPermissionByUpmsUserId":
                                return permissions;
                            default:
                                return null;
                        }
                    }
                }
        );
    }

    @Test
    public void testAuthorizationReturnsEmptyWhenPrincipalOrUserMissing() {
        UpmsRealm realm = createRealm("server", mockApiService(null, null, null));

        AuthorizationInfo nullPrincipalInfo = realm.doGetAuthorizationInfo(null);
        Assert.assertNotNull(nullPrincipalInfo);
        Assert.assertTrue(nullPrincipalInfo.getRoles() == null || nullPrincipalInfo.getRoles().isEmpty());

        AuthorizationInfo missingUserInfo = realm.doGetAuthorizationInfo(
                new SimplePrincipalCollection("deletedUser", "upmsRealm"));
        Assert.assertNotNull(missingUserInfo);
        Assert.assertTrue(missingUserInfo.getRoles() == null || missingUserInfo.getRoles().isEmpty());
        Assert.assertTrue(missingUserInfo.getStringPermissions() == null || missingUserInfo.getStringPermissions().isEmpty());
    }

    @Test
    public void testAuthorizationHandlesNullListsAndNullElements() {
        UpmsUser user = new UpmsUser();
        user.setUserId(1);
        user.setUsername("alice");

        UpmsRole validRole = new UpmsRole();
        validRole.setName("admin");
        UpmsRole blankRole = new UpmsRole();
        blankRole.setName("  ");

        UpmsPermission validPerm = new UpmsPermission();
        validPerm.setPermissionValue("upms:user:read");

        UpmsRealm realm = createRealm("server", mockApiService(
                user,
                Arrays.asList(validRole, null, blankRole),
                Arrays.asList(validPerm, null)
        ));

        AuthorizationInfo info = realm.doGetAuthorizationInfo(
                new SimplePrincipalCollection("alice", "upmsRealm"));
        Assert.assertEquals(Collections.singleton("admin"), info.getRoles());
        Assert.assertEquals(Collections.singleton("upms:user:read"), info.getStringPermissions());

        UpmsRealm nullListsRealm = createRealm("server", mockApiService(user, null, null));
        AuthorizationInfo emptyInfo = nullListsRealm.doGetAuthorizationInfo(
                new SimplePrincipalCollection("alice", "upmsRealm"));
        Assert.assertTrue(emptyInfo.getRoles().isEmpty());
        Assert.assertTrue(emptyInfo.getStringPermissions().isEmpty());
    }

    @Test(expected = UnknownAccountException.class)
    public void testAuthenticationRejectsNullToken() {
        UpmsRealm realm = createRealm("server", mockApiService(null, null, null));
        realm.doGetAuthenticationInfo(null);
    }

    @Test(expected = UnknownAccountException.class)
    public void testAuthenticationRejectsBlankUsername() {
        UpmsRealm realm = createRealm("server", mockApiService(null, null, null));
        realm.doGetAuthenticationInfo(new UsernamePasswordToken("  ", "secret"));
    }

    @Test(expected = IncorrectCredentialsException.class)
    public void testAuthenticationRejectsNullCredentialsWithoutNpe() {
        UpmsUser user = new UpmsUser();
        user.setUsername("alice");
        user.setSalt("salt123");
        user.setPassword(MD5Util.md5("secret" + "salt123"));
        user.setLocked((byte) 0);

        UpmsRealm realm = createRealm("server", mockApiService(user, null, null));
        realm.doGetAuthenticationInfo(new UsernamePasswordToken("alice", (char[]) null));
    }

    @Test(expected = IncorrectCredentialsException.class)
    public void testAuthenticationRejectsNullStoredPasswordWithoutNpe() {
        UpmsUser user = new UpmsUser();
        user.setUsername("alice");
        user.setSalt("salt123");
        user.setPassword(null);
        user.setLocked((byte) 0);

        UpmsRealm realm = createRealm("server", mockApiService(user, null, null));
        realm.doGetAuthenticationInfo(new UsernamePasswordToken("alice", "secret"));
    }

    @Test(expected = LockedAccountException.class)
    public void testAuthenticationRejectsLockedUser() {
        UpmsUser user = new UpmsUser();
        user.setUsername("alice");
        user.setSalt("salt123");
        user.setPassword(MD5Util.md5("secret" + "salt123"));
        user.setLocked((byte) 1);

        UpmsRealm realm = createRealm("server", mockApiService(user, null, null));
        realm.doGetAuthenticationInfo(new UsernamePasswordToken("alice", "secret"));
    }

    @Test
    public void testAuthenticationSucceedsWhenLockedIsNull() {
        UpmsUser user = new UpmsUser();
        user.setUsername("alice");
        user.setSalt("salt123");
        user.setPassword(MD5Util.md5("secret" + "salt123"));
        user.setLocked(null);

        UpmsRealm realm = createRealm("server", mockApiService(user, null, null));
        AuthenticationInfo info = realm.doGetAuthenticationInfo(new UsernamePasswordToken("alice", "secret"));
        Assert.assertNotNull(info);
        Assert.assertEquals("alice", info.getPrincipals().getPrimaryPrincipal());
        Assert.assertEquals("secret", info.getCredentials());
    }

    @Test
    public void testClientModeAllowsPasswordlessAuthenticationWithNullCredentials() {
        UpmsRealm realm = createRealm("client", mockApiService(null, null, null));
        AuthenticationInfo info = realm.doGetAuthenticationInfo(new UsernamePasswordToken("bob", (char[]) null));
        Assert.assertNotNull(info);
        Assert.assertEquals("bob", info.getPrincipals().getPrimaryPrincipal());
        Assert.assertEquals("", info.getCredentials());
    }

}
