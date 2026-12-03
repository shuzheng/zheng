package com.zheng.common.util;

import com.alibaba.fastjson.parser.ParserConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 打开 Fastjson SafeMode，并确保不开启 autoType。
 * 类加载时即生效；也可由 Spring 在容器启动时再次调用 {@link #install()}。
 */
public final class FastjsonSafeConfig {

    private static final Logger LOGGER = LoggerFactory.getLogger(FastjsonSafeConfig.class);

    static {
        install();
    }

    private FastjsonSafeConfig() {
    }

    /**
     * 开启全局 SafeMode，并关闭 autoType。可重复调用。
     */
    public static synchronized void install() {
        try {
            System.setProperty("fastjson.parser.safeMode", "true");
            ParserConfig global = ParserConfig.getGlobalInstance();
            global.setSafeMode(true);
            global.setAutoTypeSupport(false);
            if (LOGGER.isInfoEnabled()) {
                LOGGER.info("Fastjson SafeMode enabled, autoTypeSupport={}", global.isAutoTypeSupport());
            }
        } catch (Throwable t) {
            LOGGER.error("Failed to enable Fastjson SafeMode", t);
        }
    }
}
