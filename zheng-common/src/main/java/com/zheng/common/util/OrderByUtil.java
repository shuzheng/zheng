package com.zheng.common.util;

import java.util.regex.Pattern;

/**
 * 将用户传入的 sort/order 转成可安全用于 MyBatis Example#setOrderByClause 的子句。
 * 只允许白名单中的列名，以及 ASC/DESC 方向，禁止原始拼接。
 */
public final class OrderByUtil {

    private static final Pattern IDENTIFIER = Pattern.compile("^[A-Za-z_][A-Za-z0-9_]*$");
    private static final int MAX_IDENTIFIER_LENGTH = 64;

    /** cms_article 可排序列（不含 blob 正文） */
    public static final String[] CMS_ARTICLE = new String[] {
            "article_id", "topic_id", "title", "author", "fromurl", "image", "keywords",
            "description", "type", "allowcomments", "status", "user_id", "readnumber",
            "top", "system_id", "ctime", "orders"
    };

    public static final String[] CMS_PAGE = new String[] {
            "page_id", "pid", "title", "alias", "keywords", "description", "ctime", "orders"
    };

    public static final String[] CMS_SETTING = new String[] {
            "setting_id", "setting_key", "setting_value"
    };

    public static final String[] CMS_TAG = new String[] {
            "tag_id", "name", "description", "icon", "type", "alias", "system_id", "ctime", "orders"
    };

    public static final String[] CMS_TOPIC = new String[] {
            "topic_id", "title", "description", "url", "ctime"
    };

    public static final String[] CMS_COMMENT = new String[] {
            "comment_id", "pid", "article_id", "user_id", "status", "ip", "agent", "system_id", "ctime"
    };

    public static final String[] CMS_MENU = new String[] {
            "menu_id", "pid", "name", "url", "target", "orders"
    };

    public static final String[] CMS_CATEGORY = new String[] {
            "category_id", "pid", "level", "name", "description", "icon", "type", "alias",
            "system_id", "ctime", "orders"
    };

    public static final String[] UPMS_SYSTEM = new String[] {
            "system_id", "icon", "banner", "theme", "basepath", "status", "name", "title",
            "description", "ctime", "orders"
    };

    public static final String[] UPMS_ORGANIZATION = new String[] {
            "organization_id", "pid", "name", "description", "ctime"
    };

    public static final String[] UPMS_ROLE = new String[] {
            "role_id", "name", "title", "description", "ctime", "orders"
    };

    /** 不含 password、salt，避免按敏感列排序 */
    public static final String[] UPMS_USER = new String[] {
            "user_id", "username", "realname", "avatar", "phone", "email", "sex", "locked", "ctime"
    };

    public static final String[] UPMS_LOG = new String[] {
            "log_id", "description", "username", "start_time", "spend_time", "base_path",
            "uri", "url", "method", "user_agent", "ip", "permissions"
    };

    public static final String[] UPMS_PERMISSION = new String[] {
            "permission_id", "system_id", "pid", "name", "type", "permission_value", "uri",
            "icon", "status", "ctime", "orders"
    };

    private OrderByUtil() {
    }

    /**
     * @return 形如 "ctime DESC" 的子句；非法输入返回 null，调用方不应再 setOrderByClause
     */
    public static String build(String sort, String order, String[] allowedSqlColumns) {
        if (sort == null || order == null || allowedSqlColumns == null) {
            return null;
        }
        String sortToken = sort.trim();
        String orderToken = order.trim();
        if (sortToken.isEmpty() || orderToken.isEmpty()) {
            return null;
        }
        if (sortToken.length() > MAX_IDENTIFIER_LENGTH || !IDENTIFIER.matcher(sortToken).matches()) {
            return null;
        }
        String direction;
        if ("asc".equalsIgnoreCase(orderToken)) {
            direction = "ASC";
        } else if ("desc".equalsIgnoreCase(orderToken)) {
            direction = "DESC";
        } else {
            return null;
        }
        String matched = matchAllowedColumn(sortToken, allowedSqlColumns);
        if (matched == null) {
            return null;
        }
        return matched + " " + direction;
    }

    private static String matchAllowedColumn(String sortToken, String[] allowedSqlColumns) {
        String snake = toSnakeCase(sortToken);
        for (int i = 0; i < allowedSqlColumns.length; i++) {
            String allowed = allowedSqlColumns[i];
            if (allowed == null) {
                continue;
            }
            if (allowed.equalsIgnoreCase(sortToken)
                    || allowed.equalsIgnoreCase(snake)
                    || toSnakeCase(allowed).equalsIgnoreCase(snake)) {
                return allowed;
            }
        }
        return null;
    }

    static String toSnakeCase(String token) {
        if (token == null || token.isEmpty()) {
            return token;
        }
        // 避免首字母大写时被转成 "_article_id"
        String normalized = Character.toLowerCase(token.charAt(0)) + token.substring(1);
        return StringUtil.humpToLine(normalized);
    }
}
