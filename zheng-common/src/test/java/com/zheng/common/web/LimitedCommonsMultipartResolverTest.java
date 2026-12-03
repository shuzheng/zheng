package com.zheng.common.web;

import org.apache.commons.fileupload.FileUpload;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class LimitedCommonsMultipartResolverTest {

    @Test
    public void defaultAndConfiguredLimitsAreApplied() {
        LimitedCommonsMultipartResolver resolver = new LimitedCommonsMultipartResolver();
        resolver.setMaxUploadSize(20971520L);
        resolver.setMaxUploadSizePerFile(20971520L);
        resolver.setFileCountMax(50L);
        resolver.afterPropertiesSet();

        FileUpload upload = resolver.getFileUpload();
        assertEquals(50L, upload.getFileCountMax());
        assertEquals(20971520L, upload.getSizeMax());
        assertEquals(20971520L, upload.getFileSizeMax());
    }

    @Test
    public void log4jApiIsServedByReload4j() {
        org.apache.log4j.Logger logger = org.apache.log4j.Logger.getLogger("reload4j-smoke");
        logger.info("reload4j drop-in ok");
        String name = org.apache.log4j.Logger.class.getProtectionDomain().getCodeSource().getLocation().toString();
        assertTrue("expected reload4j jar, got " + name, name.contains("reload4j"));
    }
}
