package com.zheng.common.util;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONException;
import com.alibaba.fastjson.parser.ParserConfig;
import org.junit.BeforeClass;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class FastjsonSafeConfigTest {

    @BeforeClass
    public static void enableSafeMode() {
        FastjsonSafeConfig.install();
    }

    @Test
    public void globalParserHasSafeModeAndNoAutoType() {
        ParserConfig global = ParserConfig.getGlobalInstance();
        assertTrue(global.isSafeMode());
        assertFalse(global.isAutoTypeSupport());
    }

    @Test
    public void parseRejectsAutoTypePayload() {
        String payload = "{\"@type\":\"java.lang.Class\",\"val\":\"java.lang.String\"}";
        boolean rejected = false;
        try {
            JSON.parse(payload);
        } catch (JSONException e) {
            rejected = true;
        } catch (Exception e) {
            // 其他解析异常也视为未走 autoType 实例化成功路径
            rejected = true;
        }
        assertTrue("SafeMode should reject @type autoType payload", rejected);
    }
}
