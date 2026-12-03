package com.zheng.common.util;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class OrderByUtilTest {

    @Test
    public void buildAcceptsSnakeCaseColumnAndDesc() {
        assertEquals("ctime DESC", OrderByUtil.build("ctime", "desc", OrderByUtil.CMS_ARTICLE));
    }

    @Test
    public void buildAcceptsCamelCaseColumnAndAsc() {
        assertEquals("article_id ASC", OrderByUtil.build("articleId", "ASC", OrderByUtil.CMS_ARTICLE));
        assertEquals("user_id DESC", OrderByUtil.build("userId", "Desc", OrderByUtil.CMS_ARTICLE));
    }

    @Test
    public void buildRejectsUnknownColumn() {
        assertNull(OrderByUtil.build("not_a_column", "desc", OrderByUtil.CMS_ARTICLE));
    }

    @Test
    public void buildRejectsSqlInjectionPayloads() {
        assertNull(OrderByUtil.build("ctime; drop table cms_article", "desc", OrderByUtil.CMS_ARTICLE));
        assertNull(OrderByUtil.build("ctime, (select password from upms_user)", "asc", OrderByUtil.CMS_ARTICLE));
        assertNull(OrderByUtil.build("ctime desc", "asc", OrderByUtil.CMS_ARTICLE));
        assertNull(OrderByUtil.build("ctime/**/desc", "asc", OrderByUtil.CMS_ARTICLE));
        assertNull(OrderByUtil.build("orders", "desc; delete from cms_article", OrderByUtil.CMS_ARTICLE));
        assertNull(OrderByUtil.build("orders", "descending", OrderByUtil.CMS_ARTICLE));
    }

    @Test
    public void buildRejectsBlankOrNull() {
        assertNull(OrderByUtil.build(null, "desc", OrderByUtil.CMS_ARTICLE));
        assertNull(OrderByUtil.build("ctime", null, OrderByUtil.CMS_ARTICLE));
        assertNull(OrderByUtil.build("  ", "desc", OrderByUtil.CMS_ARTICLE));
        assertNull(OrderByUtil.build("ctime", " ", OrderByUtil.CMS_ARTICLE));
        assertNull(OrderByUtil.build("ctime", "desc", null));
    }

    @Test
    public void buildDoesNotAllowPasswordOrSaltForUser() {
        assertNull(OrderByUtil.build("password", "asc", OrderByUtil.UPMS_USER));
        assertNull(OrderByUtil.build("salt", "asc", OrderByUtil.UPMS_USER));
        assertEquals("username ASC", OrderByUtil.build("username", "asc", OrderByUtil.UPMS_USER));
    }
}
