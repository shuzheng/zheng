package com.zheng.upms.server.controller;

import com.zheng.upms.dao.model.UpmsSystem;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class SsoBackurlValidatorTest {

    private static List<UpmsSystem> systems() {
        List<UpmsSystem> list = new ArrayList<UpmsSystem>();
        list.add(system("http://upms.zhangshuzheng.cn:1111", (byte) 1));
        list.add(system("http://cms.zhangshuzheng.cn:2222/", (byte) 1));
        list.add(system("https://oss.example.com/admin", (byte) 1));
        list.add(system("http://blocked.example.com", (byte) -1));
        return list;
    }

    private static UpmsSystem system(String basepath, byte status) {
        UpmsSystem s = new UpmsSystem();
        s.setBasepath(basepath);
        s.setStatus(status);
        return s;
    }

    @Test
    public void allowsRegisteredSystemsAndRelativePaths() {
        assertTrue(SsoBackurlValidator.isAllowed("/manage/index", systems()));
        assertTrue(SsoBackurlValidator.isAllowed("/sso/login?x=1", systems()));
        assertTrue(SsoBackurlValidator.isAllowed("http://cms.zhangshuzheng.cn:2222/manage/index?a=b", systems()));
        assertTrue(SsoBackurlValidator.isAllowed("http://CMS.zhangshuzheng.cn:2222", systems()));
        assertTrue(SsoBackurlValidator.isAllowed("http://upms.zhangshuzheng.cn:1111/manage", systems()));
        assertTrue(SsoBackurlValidator.isAllowed("https://oss.example.com/admin/list", systems()));
        assertTrue(SsoBackurlValidator.isAllowed("https://oss.example.com:443/admin", systems()));
    }

    @Test
    public void rejectsForeignAndDisguisedTargets() {
        assertFalse(SsoBackurlValidator.isAllowed(null, systems()));
        assertFalse(SsoBackurlValidator.isAllowed(" ", systems()));
        assertFalse(SsoBackurlValidator.isAllowed("http://127.0.0.1:44109/landing", systems()));
        assertFalse(SsoBackurlValidator.isAllowed("//127.0.0.1:44109/landing", systems()));
        assertFalse(SsoBackurlValidator.isAllowed("/\\127.0.0.1:44109/landing", systems()));
        assertFalse(SsoBackurlValidator.isAllowed("http://cms.zhangshuzheng.cn:2222.evil.com/", systems()));
        assertFalse(SsoBackurlValidator.isAllowed("http://cms.zhangshuzheng.cn:2223/manage", systems()));
        assertFalse(SsoBackurlValidator.isAllowed("https://cms.zhangshuzheng.cn:2222/manage", systems()));
        assertFalse(SsoBackurlValidator.isAllowed("http://evil.com@cms.zhangshuzheng.cn:2222/", systems()));
        assertFalse(SsoBackurlValidator.isAllowed("http://cms.zhangshuzheng.cn:2222\\@evil.com/", systems()));
        assertFalse(SsoBackurlValidator.isAllowed("http://cms.zhangshuzheng.cn:2222/\r\nLocation: http://evil.com", systems()));
        assertFalse(SsoBackurlValidator.isAllowed("javascript:alert(1)", systems()));
        assertFalse(SsoBackurlValidator.isAllowed("https://oss.example.com/administrator", systems()));
        assertFalse(SsoBackurlValidator.isAllowed("https://oss.example.com/other", systems()));
        assertFalse(SsoBackurlValidator.isAllowed("http://blocked.example.com/", systems()));
        assertFalse(SsoBackurlValidator.isAllowed("http://cms.zhangshuzheng.cn:2222/", null));
    }
}
