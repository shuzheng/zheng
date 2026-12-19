package com.zheng.common.util;

import org.junit.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class CaptchaUtilTest {

    @Test
    public void generatesExpectedImageSizeAndCode() {
        CaptchaUtil captcha = new CaptchaUtil(120, 36, 6, 10);
        assertNotNull(captcha.getBuffImg());
        assertEquals(120, captcha.getBuffImg().getWidth());
        assertEquals(36, captcha.getBuffImg().getHeight());
        String code = captcha.getCode();
        assertNotNull(code);
        assertEquals(6, code.length());
        assertTrue(code.matches("[a-z0-9]{6}"));
    }

    @Test
    public void randomCodeCanGenerateLastAlphabetCharacterZero() {
        boolean sawZero = false;
        for (int i = 0; i < 500; i++) {
            CaptchaUtil captcha = new CaptchaUtil(100, 30, 8, 1);
            if (captcha.getCode().indexOf('0') >= 0) {
                sawZero = true;
                break;
            }
        }
        assertTrue("Expected character '0' to be reachable in generated captcha codes", sawZero);
    }

    @Test
    public void writeOutputsValidPngAndClosesStream() throws IOException {
        CaptchaUtil captcha = new CaptchaUtil(100, 30, 4, 5);
        final AtomicBoolean closed = new AtomicBoolean(false);
        ByteArrayOutputStream out = new ByteArrayOutputStream() {
            @Override
            public void close() throws IOException {
                closed.set(true);
                super.close();
            }
        };

        captcha.write(out);

        assertTrue(closed.get());
        BufferedImage decoded = ImageIO.read(new ByteArrayInputStream(out.toByteArray()));
        assertNotNull(decoded);
        assertEquals(100, decoded.getWidth());
        assertEquals(30, decoded.getHeight());
    }

    @Test
    public void writeClosesStreamEvenWhenWritingFails() {
        CaptchaUtil captcha = new CaptchaUtil(80, 24, 4, 2);
        final AtomicBoolean closed = new AtomicBoolean(false);
        OutputStream failingOut = new OutputStream() {
            @Override
            public void write(int b) throws IOException {
                throw new IOException("simulated write failure");
            }

            @Override
            public void close() {
                closed.set(true);
            }
        };

        try {
            captcha.write(failingOut);
            fail("Expected IOException");
        } catch (IOException expected) {
            // expected
        }
        assertTrue("Stream should be closed even when ImageIO.write fails", closed.get());
    }
}
