package com.zheng.common.util;

/**
 * 分页参数钳制，供控制器与 BaseServiceImpl 共用。
 */
public final class PagingUtil {

    public static final int MIN_PAGE = 1;
    public static final int MAX_PAGE = 10000;
    public static final int MIN_LIMIT = 1;
    public static final int MAX_LIMIT = 100;
    public static final int DEFAULT_LIMIT = 10;
    public static final int MIN_OFFSET = 0;

    private PagingUtil() {
    }

    /**
     * 将页码限制在 [1, 10000]。
     */
    public static int normalizePage(int page) {
        if (page < MIN_PAGE) {
            return MIN_PAGE;
        }
        if (page > MAX_PAGE) {
            return MAX_PAGE;
        }
        return page;
    }

    /**
     * 将 Integer 页码限制在 [1, 10000]，null 视为第 1 页。
     */
    public static int normalizePage(Integer page) {
        if (page == null) {
            return MIN_PAGE;
        }
        return normalizePage(page.intValue());
    }

    /**
     * offset 小于 0 或为 null 时视为 0。
     */
    public static int normalizeOffset(Integer offset) {
        if (offset == null || offset.intValue() < MIN_OFFSET) {
            return MIN_OFFSET;
        }
        return offset.intValue();
    }

    /**
     * limit 限制在 [1, 100]；null 或小于 1 时使用 1，避免 0 被部分分页实现当成不限制。
     */
    public static int normalizeLimit(Integer limit) {
        if (limit == null || limit.intValue() < MIN_LIMIT) {
            return MIN_LIMIT;
        }
        if (limit.intValue() > MAX_LIMIT) {
            return MAX_LIMIT;
        }
        return limit.intValue();
    }

    /**
     * 由已钳制的 page 与每页条数计算 offset，避免 (page - 1) * rows 溢出。
     */
    public static int offsetForPage(int page, int rows) {
        int safePage = normalizePage(page);
        int safeRows = rows < MIN_LIMIT ? MIN_LIMIT : rows;
        long offset = (long) (safePage - 1) * (long) safeRows;
        if (offset > Integer.MAX_VALUE) {
            return Integer.MAX_VALUE;
        }
        return (int) offset;
    }
}
