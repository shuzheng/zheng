package com.zheng.common.util;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class JarUtilTest {

    @Rule
    public TemporaryFolder tempFolder = new TemporaryFolder();

    private File createJar(String entryName, String content) throws IOException {
        File jarFile = tempFolder.newFile("test-" + System.nanoTime() + ".jar");
        try (JarOutputStream jos = new JarOutputStream(new FileOutputStream(jarFile))) {
            JarEntry entry = new JarEntry(entryName);
            jos.putNextEntry(entry);
            if (content != null) {
                jos.write(content.getBytes(StandardCharsets.UTF_8));
            }
            jos.closeEntry();
        }
        return jarFile;
    }

    @Test
    public void decompressExtractsNormalEntries() throws IOException {
        File jarFile = createJar("static/js/app.js", "console.log('ok');");
        File outDir = new File(tempFolder.getRoot(), "out");

        JarUtil.decompress(jarFile.getAbsolutePath(), outDir.getAbsolutePath());

        File extracted = new File(outDir, "static/js/app.js");
        assertTrue(extracted.exists());
        assertEquals("console.log('ok');", new String(Files.readAllBytes(extracted.toPath()), StandardCharsets.UTF_8));
    }

    @Test
    public void decompressRejectsZipSlipTraversal() throws IOException {
        File jarFile = createJar("../escaped.txt", "pwned");
        File outDir = new File(tempFolder.getRoot(), "out");
        File escaped = new File(tempFolder.getRoot(), "escaped.txt");

        try {
            JarUtil.decompress(jarFile.getAbsolutePath(), outDir.getAbsolutePath());
            fail("Expected SecurityException for zip slip entry");
        } catch (SecurityException expected) {
            // expected
        }
        assertFalse(escaped.exists());
    }

    @Test
    public void decompressRejectsSiblingPrefixTraversal() throws IOException {
        File jarFile = createJar("../out-sibling/evil.txt", "pwned");
        File outDir = new File(tempFolder.getRoot(), "out");
        File sibling = new File(tempFolder.getRoot(), "out-sibling/evil.txt");

        try {
            JarUtil.decompress(jarFile.getAbsolutePath(), outDir.getAbsolutePath());
            fail("Expected SecurityException for sibling prefix traversal");
        } catch (SecurityException expected) {
            // expected
        }
        assertFalse(sibling.exists());
    }
}
