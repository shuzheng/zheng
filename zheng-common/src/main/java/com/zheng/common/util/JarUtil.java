package com.zheng.common.util;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Enumeration;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

/**
 * Created by shuzheng on 2016/12/18.
 */
public class JarUtil {

    private static final Logger LOGGER = LoggerFactory.getLogger(JarUtil.class);

    /**
     * 解压jar文件到指定目录
     * @param fileName
     * @param outputPath
     */
    public static synchronized void decompress(String fileName, String outputPath) {
        // 保证输出路径为目录
        if (!outputPath.endsWith(File.separator)) {
            outputPath += File.separator;
        }
        // 如果不存在输出目录，则创建
        File dir = new File(outputPath);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        // 解压到输出目录
        try (JarFile jf = new JarFile(fileName)) {
            String canonicalOutputDir = dir.getCanonicalPath();
            String canonicalOutputPrefix = canonicalOutputDir.endsWith(File.separator)
                    ? canonicalOutputDir
                    : canonicalOutputDir + File.separator;
            for (Enumeration<JarEntry> e = jf.entries(); e.hasMoreElements(); ) {
                JarEntry je = e.nextElement();
                File f = new File(dir, je.getName());
                String canonicalTarget = f.getCanonicalPath();
                if (!canonicalTarget.equals(canonicalOutputDir) && !canonicalTarget.startsWith(canonicalOutputPrefix)) {
                    throw new SecurityException("非法压缩包路径，拒绝解压到目标目录之外: " + je.getName());
                }
                if (je.isDirectory()) {
                    if (!f.exists()) {
                        f.mkdirs();
                    }
                } else {
                    File pf = f.getParentFile();
                    if (pf != null && !pf.exists()) {
                        pf.mkdirs();
                    }
                    try (InputStream in = jf.getInputStream(je);
                         OutputStream out = new BufferedOutputStream(new FileOutputStream(f))) {
                        byte[] buffer = new byte[2048];
                        int nBytes;
                        while ((nBytes = in.read(buffer)) != -1) {
                            out.write(buffer, 0, nBytes);
                        }
                        out.flush();
                    }
                }
            }
        } catch (IOException e) {
            LOGGER.error("解压{}出错！", fileName, e);
        }
    }

}
