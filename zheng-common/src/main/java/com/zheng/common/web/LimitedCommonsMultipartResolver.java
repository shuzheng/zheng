package com.zheng.common.web;

import org.apache.commons.fileupload.FileItemFactory;
import org.apache.commons.fileupload.FileUpload;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.web.multipart.commons.CommonsMultipartResolver;

/**
 * 在 Spring 4.3 的 CommonsMultipartResolver 上显式设置 commons-fileupload 1.5+ 的
 * {@code fileCountMax}。CVE-2023-24998 的修复默认不启用，必须调用 setFileCountMax。
 * Spring 4.3 不会复制该属性，因此在 newFileUpload / prepareFileUpload 中一并应用。
 */
public class LimitedCommonsMultipartResolver extends CommonsMultipartResolver implements InitializingBean {

    /** 单次请求允许的最大文件个数 */
    public static final long DEFAULT_FILE_COUNT_MAX = 50L;

    private long fileCountMax = DEFAULT_FILE_COUNT_MAX;

    public long getFileCountMax() {
        return fileCountMax;
    }

    public void setFileCountMax(long fileCountMax) {
        if (fileCountMax < 1) {
            throw new IllegalArgumentException("fileCountMax must be >= 1");
        }
        this.fileCountMax = fileCountMax;
        applyLimits(getFileUpload());
    }

    @Override
    public void afterPropertiesSet() {
        applyLimits(getFileUpload());
    }

    @Override
    protected FileUpload newFileUpload(FileItemFactory fileItemFactory) {
        FileUpload fileUpload = super.newFileUpload(fileItemFactory);
        applyLimits(fileUpload);
        return fileUpload;
    }

    @Override
    protected FileUpload prepareFileUpload(String encoding) {
        FileUpload actualFileUpload = super.prepareFileUpload(encoding);
        applyLimits(actualFileUpload);
        return actualFileUpload;
    }

    private void applyLimits(FileUpload fileUpload) {
        if (fileUpload == null) {
            return;
        }
        long countMax = fileCountMax > 0 ? fileCountMax : DEFAULT_FILE_COUNT_MAX;
        fileUpload.setFileCountMax(countMax);
    }
}
