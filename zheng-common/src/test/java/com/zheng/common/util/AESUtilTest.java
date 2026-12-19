package com.zheng.common.util;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class AESUtilTest {

    @Test
    public void nullInputReturnsNullWithoutNpe() {
        assertNull(AESUtil.aesEncode(null));
        assertNull(AESUtil.aesDecode(null));
    }

    @Test
    public void roundTripEmptyAsciiAndUtf8() {
        String[] samples = {"", "123456", "root", "中文密码!@#123"};
        for (String sample : samples) {
            String encoded = AESUtil.aesEncode(sample);
            assertNotNull(encoded);
            assertEquals(sample, AESUtil.aesDecode(encoded));
        }
    }

    @Test
    public void backwardCompatibleWithExistingConfigCiphertexts() {
        // 仓库默认配置文件中的历史密文
        String redisEncoded = "FNFl9F2O2Skb8yoKM0jhHA==";
        String jdbcEncoded = "rWd3Hb+AzNg3IXF1b5vD+g==";
        String redisPlain = AESUtil.aesDecode(redisEncoded);
        String jdbcPlain = AESUtil.aesDecode(jdbcEncoded);
        assertNotNull(redisPlain);
        assertNotNull(jdbcPlain);
        assertEquals(redisEncoded, AESUtil.aesEncode(redisPlain));
        assertEquals(jdbcEncoded, AESUtil.aesEncode(jdbcPlain));
    }

    @Test
    public void longPlaintextEncodedWithoutLineBreaksAndLegacyMultilineStillDecodes() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 20; i++) {
            sb.append("zheng-secret-segment-");
        }
        String longText = sb.toString();
        String encoded = AESUtil.aesEncode(longText);
        assertNotNull(encoded);
        assertFalse(encoded.contains("\n"));
        assertFalse(encoded.contains("\r"));
        assertEquals(longText, AESUtil.aesDecode(encoded));

        // 模拟旧版 sun.misc.BASE64Encoder 每 76 字符插入换行符的密文
        StringBuilder legacyMultiline = new StringBuilder();
        for (int i = 0; i < encoded.length(); i += 76) {
            if (i > 0) {
                legacyMultiline.append("\r\n");
            }
            legacyMultiline.append(encoded, i, Math.min(i + 76, encoded.length()));
        }
        assertEquals(longText, AESUtil.aesDecode(legacyMultiline.toString()));
    }

    @Test
    public void unencryptedShortPasswordThrowsFriendlyRuntimeException() {
        try {
            AESUtil.aesDecode("123456");
            fail("Expected RuntimeException for unencrypted password");
        } catch (RuntimeException e) {
            assertTrue(e.getMessage().contains("AESUtil"));
        }
    }

    @Test
    public void malformedBase64ReturnsNull() {
        assertNull(AESUtil.aesDecode("a"));
    }

}
