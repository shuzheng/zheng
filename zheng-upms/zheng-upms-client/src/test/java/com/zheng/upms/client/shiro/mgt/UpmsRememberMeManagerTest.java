package com.zheng.upms.client.shiro.mgt;

import org.apache.shiro.codec.Base64;
import org.apache.shiro.crypto.CryptoException;
import org.apache.shiro.io.DefaultSerializer;
import org.apache.shiro.io.SerializationException;
import org.apache.shiro.subject.PrincipalCollection;
import org.apache.shiro.subject.SimplePrincipalCollection;
import org.apache.shiro.web.mgt.CookieRememberMeManager;
import org.junit.Assert;
import org.junit.Test;

import java.io.ByteArrayOutputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.PriorityQueue;

public class UpmsRememberMeManagerTest {

    private static final String PUBLISHED_KEY_BASE64 = "4AvVhmFLUs0KTA3Kprsdag==";
    private static final String SHIRO_DEFAULT_KEY_BASE64 = "kPH+bIxk5D2deZiIxcaaaA==";

    private static final class ExposedRememberMeManager extends UpmsRememberMeManager {
        ExposedRememberMeManager() {
            super((String) null);
        }

        ExposedRememberMeManager(String configuredKey) {
            super(configuredKey);
        }

        byte[] encryptForTest(byte[] serialized) {
            return encrypt(serialized);
        }

        byte[] decryptForTest(byte[] encrypted) {
            return decrypt(encrypted);
        }
    }

    private static final class LegacyPublishedKeyManager extends CookieRememberMeManager {
        LegacyPublishedKeyManager() {
            setCipherKey(Base64.decode(PUBLISHED_KEY_BASE64));
        }

        byte[] encryptForTest(byte[] serialized) {
            return encrypt(serialized);
        }
    }

    private static final class CustomPayload implements Serializable {
        private static final long serialVersionUID = 1L;
        final String value = "unexpected";
    }

    @Test
    public void defaultConstructorGeneratesUniqueRandomAesKeys() {
        ExposedRememberMeManager first = new ExposedRememberMeManager();
        ExposedRememberMeManager second = new ExposedRememberMeManager();

        byte[] firstKey = first.getDecryptionCipherKey();
        byte[] secondKey = second.getDecryptionCipherKey();
        byte[] publishedKey = Base64.decode(PUBLISHED_KEY_BASE64);

        Assert.assertNotNull(firstKey);
        Assert.assertEquals(16, firstKey.length);
        Assert.assertFalse("Default key must not equal the published key", Arrays.equals(publishedKey, firstKey));
        Assert.assertFalse("Each instance should generate a distinct random key", Arrays.equals(firstKey, secondKey));
    }

    @Test
    public void rejectsPublishedAndInvalidCipherKeys() {
        try {
            new ExposedRememberMeManager(PUBLISHED_KEY_BASE64);
            Assert.fail("Expected IllegalArgumentException for published key");
        } catch (IllegalArgumentException expected) {
            // expected
        }

        try {
            new ExposedRememberMeManager(SHIRO_DEFAULT_KEY_BASE64);
            Assert.fail("Expected IllegalArgumentException for Shiro legacy default key");
        } catch (IllegalArgumentException expected) {
            // expected
        }

        try {
            new ExposedRememberMeManager(Base64.encodeToString(new byte[8]));
            Assert.fail("Expected IllegalArgumentException for invalid AES key length");
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }

    @Test
    public void configuredCustomKeyRoundTripsPrincipalCollection() {
        byte[] customKey = new byte[16];
        new SecureRandom().nextBytes(customKey);
        ExposedRememberMeManager manager = new ExposedRememberMeManager(Base64.encodeToString(customKey));

        SimplePrincipalCollection original = new SimplePrincipalCollection("admin", "upmsRealm");
        byte[] serialized = manager.getSerializer().serialize(original);
        byte[] encrypted = manager.encryptForTest(serialized);
        byte[] decrypted = manager.decryptForTest(encrypted);
        PrincipalCollection restored = manager.getSerializer().deserialize(decrypted);

        Assert.assertEquals("admin", restored.getPrimaryPrincipal());
        Assert.assertTrue(restored.getRealmNames().contains("upmsRealm"));
    }

    @Test
    public void cookieEncryptedWithPublishedKeyCannotBeDecrypted() {
        LegacyPublishedKeyManager legacy = new LegacyPublishedKeyManager();
        ExposedRememberMeManager hardened = new ExposedRememberMeManager();

        SimplePrincipalCollection forged = new SimplePrincipalCollection("admin", "upmsRealm");
        byte[] forgedSerialized = new DefaultSerializer<PrincipalCollection>().serialize(forged);
        byte[] forgedCookieBytes = legacy.encryptForTest(forgedSerialized);

        try {
            hardened.decryptForTest(forgedCookieBytes);
            Assert.fail("Expected CryptoException when decrypting cookie encrypted with published key");
        } catch (CryptoException expected) {
            // expected
        }
    }

    @Test
    public void serializerRejectsNonAllowlistedClasses() throws Exception {
        SafePrincipalCollectionSerializer serializer = new SafePrincipalCollectionSerializer();

        // Reject arbitrary JDK gadget-prone class
        PriorityQueue<String> queue = new PriorityQueue<String>();
        queue.add("a");
        byte[] queueBytes = rawSerialize(queue);
        try {
            serializer.deserialize(queueBytes);
            Assert.fail("Expected SerializationException for PriorityQueue");
        } catch (SerializationException expected) {
            // expected
        }

        // Reject arbitrary custom class
        byte[] customBytes = rawSerialize(new CustomPayload());
        try {
            serializer.deserialize(customBytes);
            Assert.fail("Expected SerializationException for CustomPayload");
        } catch (SerializationException expected) {
            // expected
        }
    }

    private static byte[] rawSerialize(Object obj) throws Exception {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ObjectOutputStream oos = new ObjectOutputStream(baos)) {
            oos.writeObject(obj);
            oos.flush();
        }
        return baos.toByteArray();
    }
}
