package com.zheng.common.util;

/**
 * 判断前台详情资源是否对访客可见：必须已发布，且属于当前站点。
 */
public final class PublishedResource {

    public static final byte STATUS_PUBLISHED = (byte) 1;

    private PublishedResource() {
    }

    public static boolean isVisible(Byte status, Integer resourceSystemId, Integer expectedSystemId) {
        if (status == null || resourceSystemId == null || expectedSystemId == null) {
            return false;
        }
        return status.byteValue() == STATUS_PUBLISHED && expectedSystemId.equals(resourceSystemId);
    }
}
