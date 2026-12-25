package com.zheng.upms.client.util;

import com.zheng.upms.client.shiro.session.UpmsSession;
import org.apache.shiro.codec.Base64;
import org.apache.shiro.session.Session;
import org.apache.shiro.subject.SimplePrincipalCollection;
import org.apache.shiro.subject.support.DefaultSubjectContext;
import org.junit.Assert;
import org.junit.Test;

import java.io.ByteArrayOutputStream;
import java.io.InvalidClassException;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Date;
import java.util.HashMap;
import java.util.PriorityQueue;
import java.util.UUID;

public class SerializableUtilTest {

    private static final class CustomPayload implements Serializable {
        private static final long serialVersionUID = 1L;
        final String value = "unexpected";
    }

    private static final class DummyHandler implements InvocationHandler, Serializable {
        private static final long serialVersionUID = 1L;

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) {
            return null;
        }
    }

    @Test
    public void nullAndBlankInputsReturnNull() {
        Assert.assertNull(SerializableUtil.serialize(null));
        Assert.assertNull(SerializableUtil.deserialize(null));
        Assert.assertNull(SerializableUtil.deserialize(""));
        Assert.assertNull(SerializableUtil.deserialize("   "));
    }

    @Test
    public void roundTripsUpmsSessionWithPrincipalsAndAttributes() {
        UpmsSession session = new UpmsSession();
        String sessionId = UUID.randomUUID().toString();
        session.setId(sessionId);
        session.setHost("127.0.0.1");
        session.setUserAgent("Mozilla/5.0");
        session.setStatus(UpmsSession.OnlineStatus.on_line);
        session.setTimeout(1800000L);
        session.setLastAccessTime(new Date());
        session.setAttribute("FORCE_LOGOUT", "FORCE_LOGOUT");
        session.setAttribute(DefaultSubjectContext.AUTHENTICATED_SESSION_KEY, Boolean.TRUE);
        session.setAttribute(
                DefaultSubjectContext.PRINCIPALS_SESSION_KEY,
                new SimplePrincipalCollection("admin", "upmsRealm"));

        String encoded = SerializableUtil.serialize(session);
        Assert.assertNotNull(encoded);

        Session restored = SerializableUtil.deserialize(encoded);
        Assert.assertTrue(restored instanceof UpmsSession);
        UpmsSession restoredUpms = (UpmsSession) restored;
        Assert.assertEquals(sessionId, restoredUpms.getId());
        Assert.assertEquals("127.0.0.1", restoredUpms.getHost());
        Assert.assertEquals("Mozilla/5.0", restoredUpms.getUserAgent());
        Assert.assertEquals(UpmsSession.OnlineStatus.on_line, restoredUpms.getStatus());
        Assert.assertEquals("FORCE_LOGOUT", restoredUpms.getAttribute("FORCE_LOGOUT"));
        Assert.assertEquals(Boolean.TRUE, restoredUpms.getAttribute(DefaultSubjectContext.AUTHENTICATED_SESSION_KEY));
        SimplePrincipalCollection principals =
                (SimplePrincipalCollection) restoredUpms.getAttribute(DefaultSubjectContext.PRINCIPALS_SESSION_KEY);
        Assert.assertNotNull(principals);
        Assert.assertEquals("admin", principals.getPrimaryPrincipal());
    }

    @Test
    public void rejectsNonAllowlistedGadgetAndCustomClasses() throws Exception {
        PriorityQueue<String> queue = new PriorityQueue<String>();
        queue.add("a");
        assertDeserializationRejected(rawSerializeToBase64(queue));

        assertDeserializationRejected(rawSerializeToBase64(new CustomPayload()));
    }

    @Test
    public void rejectsDynamicProxyDeserialization() throws Exception {
        Object proxy = Proxy.newProxyInstance(
                Serializable.class.getClassLoader(),
                new Class<?>[]{Serializable.class},
                new DummyHandler());
        assertDeserializationRejected(rawSerializeToBase64(proxy));
    }

    @Test
    public void rejectsAllowlistedNonSessionRootObject() throws Exception {
        HashMap<String, String> map = new HashMap<String, String>();
        map.put("k", "v");
        assertDeserializationRejected(rawSerializeToBase64(map));
    }

    private static void assertDeserializationRejected(String payload) {
        try {
            SerializableUtil.deserialize(payload);
            Assert.fail("Expected RuntimeException rejecting unauthorized deserialization");
        } catch (RuntimeException expected) {
            Assert.assertTrue(
                    "Expected InvalidClassException cause, got: " + expected.getCause(),
                    expected.getCause() instanceof InvalidClassException);
        }
    }

    private static String rawSerializeToBase64(Object obj) throws Exception {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ObjectOutputStream oos = new ObjectOutputStream(baos)) {
            oos.writeObject(obj);
            oos.flush();
        }
        return Base64.encodeToString(baos.toByteArray());
    }
}
