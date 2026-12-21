package com.zheng.common.util;

/**
 * 将字符串转义后嵌入 JavaScript 单引号或双引号字符串。
 * JSP EL 直接输出请求参数时不会转义，写进 script 会造成反射型 XSS。
 */
public final class JavaScriptEscape {

    private JavaScriptEscape() {
    }

    /**
     * @return 可安全放进 JS 字符串字面量的内容；null 视为空串
     */
    public static String escape(String input) {
        if (input == null || input.isEmpty()) {
            return "";
        }
        StringBuilder out = new StringBuilder(input.length() + 16);
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            switch (c) {
                case '\\':
                    out.append("\\\\");
                    break;
                case '\'':
                    out.append("\\'");
                    break;
                case '"':
                    out.append("\\\"");
                    break;
                case '\n':
                    out.append("\\n");
                    break;
                case '\r':
                    out.append("\\r");
                    break;
                case '\t':
                    out.append("\\t");
                    break;
                case '<':
                    out.append("\\u003C");
                    break;
                case '>':
                    out.append("\\u003E");
                    break;
                case '&':
                    out.append("\\u0026");
                    break;
                case '/':
                    // 避免 </script> 提前结束脚本块
                    out.append("\\/");
                    break;
                default:
                    if (c < 0x20 || c == '\u2028' || c == '\u2029') {
                        out.append(String.format("\\u%04X", (int) c));
                    } else {
                        out.append(c);
                    }
            }
        }
        return out.toString();
    }
}
