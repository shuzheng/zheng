package com.zheng.common.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Created by shuzheng on 2017/1/19.
 */
public class MD5Util {

    private static final char[] HEX_DIGITS = {
            '0', '1', '2', '3', '4', '5', '6', '7',
            '8', '9', 'A', 'B', 'C', 'D', 'E', 'F'
    };

    public final static String md5(String content) {
        if (content == null) {
            return null;
        }
        try {
            // 统一使用 UTF-8 编码，避免不同平台默认字符集导致非 ASCII 文本摘要不一致
            byte[] btInput = content.getBytes(StandardCharsets.UTF_8);

            // 信息摘要是安全的单向哈希函数，它接收任意大小的数据，并输出固定长度的哈希值。
            MessageDigest mdInst = MessageDigest.getInstance("MD5");

            // MessageDigest 对象通过使用 update 方法处理数据，使用指定的 byte 数组更新摘要
            mdInst.update(btInput);

            // 摘要更新之后，通过调用 digest() 执行哈希计算，获得密文
            byte[] md = mdInst.digest();

            // 把密文转换成十六进制的字符串形式
            int j = md.length;
            char[] str = new char[j * 2];
            int k = 0;
            for (int i = 0; i < j; i++) {
                byte byte0 = md[i];
                str[k++] = HEX_DIGITS[byte0 >>> 4 & 0xf];
                str[k++] = HEX_DIGITS[byte0 & 0xf];
            }

            // 返回经过加密后的字符串
            return new String(str);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("MD5 algorithm not available", e);
        }
    }

}
