package com.zheng.upms.client.util;

import org.apache.shiro.codec.Base64;
import org.apache.shiro.session.Session;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InvalidClassException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.ObjectStreamClass;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * session序列化工具
 * Created by shuzheng on 2017/3/12.
 */
public class SerializableUtil {

    private static final Set<String> ALLOWED_CLASSES = Collections.unmodifiableSet(new HashSet<String>(Arrays.asList(
            "com.zheng.upms.client.shiro.session.UpmsSession",
            "com.zheng.upms.client.shiro.session.UpmsSession$OnlineStatus",
            "org.apache.shiro.session.mgt.SimpleSession",
            "org.apache.shiro.subject.SimplePrincipalCollection",
            "org.apache.shiro.web.util.SavedRequest",
            "java.lang.Enum",
            "java.util.Date",
            "java.util.UUID",
            "java.util.LinkedHashMap",
            "java.util.HashMap",
            "java.util.LinkedHashSet",
            "java.util.HashSet",
            "java.util.ArrayList",
            "java.util.Collections$SingletonSet",
            "java.util.Collections$UnmodifiableMap",
            "java.util.Collections$UnmodifiableSet",
            "java.util.Collections$UnmodifiableCollection",
            "java.util.Collections$EmptySet",
            "java.util.Collections$EmptyMap",
            "java.lang.String",
            "java.lang.Number",
            "java.lang.Integer",
            "java.lang.Long",
            "java.lang.Boolean",
            "java.lang.Double",
            "java.lang.Float",
            "java.lang.Short",
            "java.lang.Byte",
            "java.lang.Character"
    )));

    public static String serialize(Session session) {
        if (null == session) {
            return null;
        }
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        try (ObjectOutputStream oos = new ObjectOutputStream(new BufferedOutputStream(bos))) {
            oos.writeObject(session);
            oos.flush();
            return Base64.encodeToString(bos.toByteArray());
        } catch (Exception e) {
            throw new RuntimeException("serialize session error", e);
        }
    }

    public static Session deserialize(String sessionStr) {
        if (null == sessionStr || sessionStr.trim().isEmpty()) {
            return null;
        }
        try (ObjectInputStream ois = new RestrictedSessionObjectInputStream(
                new BufferedInputStream(new ByteArrayInputStream(Base64.decode(sessionStr))))) {
            Object obj = ois.readObject();
            if (!(obj instanceof Session)) {
                throw new InvalidClassException(
                        obj == null ? "null" : obj.getClass().getName(),
                        "Deserialized object is not a Shiro Session");
            }
            return (Session) obj;
        } catch (Exception e) {
            throw new RuntimeException("deserialize session error", e);
        }
    }

    private static final class RestrictedSessionObjectInputStream extends ObjectInputStream {

        RestrictedSessionObjectInputStream(InputStream in) throws IOException {
            super(in);
        }

        @Override
        protected Class<?> resolveClass(ObjectStreamClass desc) throws IOException, ClassNotFoundException {
            String className = desc.getName();
            if (!ALLOWED_CLASSES.contains(className)) {
                throw new InvalidClassException(className, "Unauthorized deserialization attempt in session");
            }
            return super.resolveClass(desc);
        }

        @Override
        protected Class<?> resolveProxyClass(String[] interfaces) throws IOException, ClassNotFoundException {
            throw new InvalidClassException("Dynamic proxy deserialization is not allowed in session");
        }
    }

}
