package com.zheng.upms.client.shiro.mgt;

import com.zheng.common.util.PropertiesFileUtil;
import org.apache.commons.lang3.StringUtils;
import org.apache.shiro.codec.Base64;
import org.apache.shiro.web.mgt.CookieRememberMeManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Hardened CookieRememberMeManager that avoids hard-coded public cipher keys
 * and restricts rememberMe cookie deserialization to PrincipalCollection types.
 *
 * By default, each deployment generates a fresh random AES key at startup via
 * Shiro's AesCipherService. Multi-node deployments that need shared rememberMe
 * cookies across restarts or instances can configure a deployment-specific
 * Base64-encoded 128/192/256-bit AES key via:
 * 1) System property: zheng.upms.rememberMe.cipherKey
 * 2) Environment variable: ZHENG_UPMS_REMEMBER_ME_CIPHER_KEY
 * 3) zheng-upms-client.properties: zheng.upms.rememberMe.cipherKey
 */
public class UpmsRememberMeManager extends CookieRememberMeManager {

    private static final Logger LOGGER = LoggerFactory.getLogger(UpmsRememberMeManager.class);

    public static final String CIPHER_KEY_PROPERTY = "zheng.upms.rememberMe.cipherKey";
    public static final String CIPHER_KEY_ENV = "ZHENG_UPMS_REMEMBER_ME_CIPHER_KEY";

    private static final List<byte[]> KNOWN_INSECURE_KEYS = Collections.unmodifiableList(Arrays.asList(
            Base64.decode("4AvVhmFLUs0KTA3Kprsdag=="),
            Base64.decode("kPH+bIxk5D2deZiIxcaaaA==")
    ));

    public UpmsRememberMeManager() {
        this(resolveConfiguredCipherKey());
    }

    public UpmsRememberMeManager(String configuredCipherKeyBase64) {
        super();
        setSerializer(new SafePrincipalCollectionSerializer());
        if (StringUtils.isNotBlank(configuredCipherKeyBase64)) {
            setCipherKey(decodeAndValidateCipherKey(configuredCipherKeyBase64));
        } else {
            LOGGER.info("No {} configured; using randomly generated per-startup AES key for Shiro rememberMe cookies.",
                    CIPHER_KEY_PROPERTY);
        }
    }

    @Override
    public void setCipherKey(byte[] cipherKey) {
        if (cipherKey != null) {
            validateCipherKeyBytes(cipherKey);
        }
        super.setCipherKey(cipherKey);
    }

    private static String resolveConfiguredCipherKey() {
        String key = System.getProperty(CIPHER_KEY_PROPERTY);
        if (StringUtils.isNotBlank(key)) {
            return key;
        }
        key = System.getenv(CIPHER_KEY_ENV);
        if (StringUtils.isNotBlank(key)) {
            return key;
        }
        try {
            key = PropertiesFileUtil.getInstance("zheng-upms-client").get(CIPHER_KEY_PROPERTY);
            if (StringUtils.isNotBlank(key)) {
                return key;
            }
        } catch (RuntimeException ignored) {
            // zheng-upms-client.properties may not be present in standalone or test environments
        }
        return null;
    }

    private static byte[] decodeAndValidateCipherKey(String base64Key) {
        String trimmed = base64Key.trim();
        byte[] decoded = Base64.decode(trimmed);
        validateCipherKeyBytes(decoded);
        return decoded;
    }

    private static void validateCipherKeyBytes(byte[] key) {
        if (key.length != 16 && key.length != 24 && key.length != 32) {
            throw new IllegalArgumentException(
                    "Invalid Shiro rememberMe AES cipherKey length: " + key.length + " bytes (expected 16, 24, or 32)");
        }
        for (byte[] insecure : KNOWN_INSECURE_KEYS) {
            if (Arrays.equals(insecure, key)) {
                throw new IllegalArgumentException(
                        "Refusing to use a known public/insecure Shiro rememberMe cipherKey");
            }
        }
    }
}
