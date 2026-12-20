package com.zheng.common.util;

import org.apache.velocity.VelocityContext;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

public class VelocityUtilTest {

    @Rule
    public TemporaryFolder tempFolder = new TemporaryFolder();

    @Test
    public void getPathAndGetFileHandleUnixWindowsAndBlankPaths() {
        assertEquals("", VelocityUtil.getPath(null));
        assertEquals("", VelocityUtil.getPath(""));
        assertEquals("", VelocityUtil.getPath("   "));
        assertEquals("", VelocityUtil.getPath("template.vm"));
        assertEquals("/opt/templates/", VelocityUtil.getPath("/opt/templates/service.vm"));
        assertEquals("C:\\work\\templates\\", VelocityUtil.getPath("C:\\work\\templates\\service.vm"));

        assertEquals("", VelocityUtil.getFile(null));
        assertEquals("", VelocityUtil.getFile(""));
        assertEquals("", VelocityUtil.getFile("   "));
        assertEquals("template.vm", VelocityUtil.getFile("template.vm"));
        assertEquals("service.vm", VelocityUtil.getFile("/opt/templates/service.vm"));
        assertEquals("service.vm", VelocityUtil.getFile("C:\\work\\templates\\service.vm"));
    }

    @Test
    public void generateSupportsMultipleTemplateDirectories() throws Exception {
        File dirA = tempFolder.newFolder("dirA");
        File dirB = tempFolder.newFolder("dirB");
        File vmA = new File(dirA, "a.vm");
        File vmB = new File(dirB, "b.vm");
        Files.write(vmA.toPath(), "Hello $name from A".getBytes(StandardCharsets.UTF_8));
        Files.write(vmB.toPath(), "你好 $name 来自 B".getBytes(StandardCharsets.UTF_8));

        File outA = new File(tempFolder.getRoot(), "outA.txt");
        File outB = new File(tempFolder.getRoot(), "outB.txt");

        VelocityContext ctxA = new VelocityContext();
        ctxA.put("name", "Zheng");
        VelocityUtil.generate(vmA.getAbsolutePath(), outA.getAbsolutePath(), ctxA);

        VelocityContext ctxB = new VelocityContext();
        ctxB.put("name", "中文");
        VelocityUtil.generate(vmB.getAbsolutePath(), outB.getAbsolutePath(), ctxB);

        assertEquals("Hello Zheng from A", new String(Files.readAllBytes(outA.toPath()), StandardCharsets.UTF_8));
        assertEquals("你好 中文 来自 B", new String(Files.readAllBytes(outB.toPath()), StandardCharsets.UTF_8));
    }

    @Test
    public void generateCreatesMissingParentDirectoriesAndSupportsNullContext() throws Exception {
        File dir = tempFolder.newFolder("tpl");
        File vm = new File(dir, "static.vm");
        Files.write(vm.toPath(), "静态内容".getBytes(StandardCharsets.UTF_8));

        File nestedOut = new File(tempFolder.getRoot(), "nested/sub/out.txt");
        VelocityUtil.generate(vm.getAbsolutePath(), nestedOut.getAbsolutePath(), null);

        assertEquals("静态内容", new String(Files.readAllBytes(nestedOut.toPath()), StandardCharsets.UTF_8));
    }

    @Test
    public void generateRejectsBlankPaths() throws Exception {
        try {
            VelocityUtil.generate("  ", "/tmp/out.txt", new VelocityContext());
            fail("Expected IllegalArgumentException for blank inputVmFilePath");
        } catch (IllegalArgumentException expected) {
            // expected
        }
        try {
            VelocityUtil.generate("/tmp/a.vm", null, new VelocityContext());
            fail("Expected IllegalArgumentException for null outputFilePath");
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }

}
