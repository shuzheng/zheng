package com.zheng.upms.server.controller;

import com.zheng.upms.dao.model.UpmsPermission;
import com.zheng.upms.dao.model.UpmsSystem;
import com.zheng.upms.dao.model.UpmsUser;
import com.zheng.upms.rpc.api.UpmsApiService;
import com.zheng.upms.rpc.api.UpmsSystemService;
import org.apache.shiro.subject.Subject;
import org.apache.shiro.util.ThreadContext;
import org.junit.After;
import org.junit.Assert;
import org.junit.Test;
import org.springframework.ui.ModelMap;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * ManageController 单元测试
 */
public class ManageControllerTest {

    @After
    public void tearDown() {
        ThreadContext.unbindSubject();
    }

    private static Subject mockSubject(final Object principal) {
        return (Subject) Proxy.newProxyInstance(
                Subject.class.getClassLoader(),
                new Class<?>[]{Subject.class},
                new InvocationHandler() {
                    @Override
                    public Object invoke(Object proxy, Method method, Object[] args) {
                        if ("getPrincipal".equals(method.getName())) {
                            return principal;
                        }
                        return null;
                    }
                }
        );
    }

    private static ManageController createController(final List<UpmsSystem> systems,
                                                     final UpmsUser user,
                                                     final List<UpmsPermission> permissions,
                                                     final AtomicInteger userLookups) throws Exception {
        ManageController controller = new ManageController();
        UpmsSystemService systemService = (UpmsSystemService) Proxy.newProxyInstance(
                UpmsSystemService.class.getClassLoader(),
                new Class<?>[]{UpmsSystemService.class},
                new InvocationHandler() {
                    @Override
                    public Object invoke(Object proxy, Method method, Object[] args) {
                        if ("selectByExample".equals(method.getName())) {
                            return systems;
                        }
                        return null;
                    }
                }
        );
        UpmsApiService apiService = (UpmsApiService) Proxy.newProxyInstance(
                UpmsApiService.class.getClassLoader(),
                new Class<?>[]{UpmsApiService.class},
                new InvocationHandler() {
                    @Override
                    public Object invoke(Object proxy, Method method, Object[] args) {
                        if ("selectUpmsUserByUsername".equals(method.getName())) {
                            userLookups.incrementAndGet();
                            return user;
                        }
                        if ("selectUpmsPermissionByUpmsUserId".equals(method.getName())) {
                            return permissions;
                        }
                        return null;
                    }
                }
        );
        Field sysField = ManageController.class.getDeclaredField("upmsSystemService");
        sysField.setAccessible(true);
        sysField.set(controller, systemService);
        Field apiField = ManageController.class.getDeclaredField("upmsApiService");
        apiField.setAccessible(true);
        apiField.set(controller, apiService);
        return controller;
    }

    @Test
    public void testIndexHandlesMissingPrincipalWithoutLookup() throws Exception {
        AtomicInteger lookups = new AtomicInteger();
        ManageController controller = createController(Collections.<UpmsSystem>emptyList(), null, null, lookups);

        for (Object principal : new Object[]{null, "", "  ", Integer.valueOf(9)}) {
            ThreadContext.bind(mockSubject(principal));
            ModelMap modelMap = new ModelMap();
            Assert.assertEquals("/manage/index.jsp", controller.index(modelMap));
            List<?> perms = (List<?>) modelMap.get("upmsPermissions");
            Assert.assertNotNull(perms);
            Assert.assertTrue(perms.isEmpty());
        }
        Assert.assertEquals(0, lookups.get());
    }

    @Test
    public void testIndexHandlesMissingUserOrNullUserIdWithoutNpe() throws Exception {
        AtomicInteger lookups = new AtomicInteger();
        ManageController controllerNoUser = createController(Collections.<UpmsSystem>emptyList(), null, null, lookups);
        ThreadContext.bind(mockSubject("deleted"));
        ModelMap model1 = new ModelMap();
        Assert.assertEquals("/manage/index.jsp", controllerNoUser.index(model1));
        Assert.assertTrue(((List<?>) model1.get("upmsPermissions")).isEmpty());
        Assert.assertEquals(1, lookups.get());

        UpmsUser userNoId = new UpmsUser();
        userNoId.setUsername("noid");
        ManageController controllerNoId = createController(Collections.<UpmsSystem>emptyList(), userNoId, null, lookups);
        ThreadContext.bind(mockSubject("noid"));
        ModelMap model2 = new ModelMap();
        Assert.assertEquals("/manage/index.jsp", controllerNoId.index(model2));
        Assert.assertTrue(((List<?>) model2.get("upmsPermissions")).isEmpty());
    }

    @Test
    public void testIndexLoadsPermissionsForValidUser() throws Exception {
        UpmsUser alice = new UpmsUser();
        alice.setUserId(10);
        alice.setUsername("alice");
        UpmsPermission perm = new UpmsPermission();
        perm.setPermissionId(1);
        UpmsSystem sys = new UpmsSystem();
        sys.setSystemId(1);

        AtomicInteger lookups = new AtomicInteger();
        ManageController controller = createController(
                Collections.singletonList(sys),
                alice,
                Collections.singletonList(perm),
                lookups
        );
        ThreadContext.bind(mockSubject("alice"));

        ModelMap modelMap = new ModelMap();
        Assert.assertEquals("/manage/index.jsp", controller.index(modelMap));
        Assert.assertEquals(1, ((List<?>) modelMap.get("upmsSystems")).size());
        Assert.assertEquals(1, ((List<?>) modelMap.get("upmsPermissions")).size());
        Assert.assertEquals(1, lookups.get());
    }

    @Test
    public void testIndexNormalizesNullPermissionListToEmptyList() throws Exception {
        UpmsUser alice = new UpmsUser();
        alice.setUserId(10);
        alice.setUsername("alice");

        AtomicInteger lookups = new AtomicInteger();
        ManageController controller = createController(Collections.<UpmsSystem>emptyList(), alice, null, lookups);
        ThreadContext.bind(mockSubject("alice"));

        ModelMap modelMap = new ModelMap();
        Assert.assertEquals("/manage/index.jsp", controller.index(modelMap));
        List<?> perms = (List<?>) modelMap.get("upmsPermissions");
        Assert.assertNotNull(perms);
        Assert.assertTrue(perms.isEmpty());
    }
}
