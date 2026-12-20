package com.zheng.upms.client.shiro.mgt;

import org.apache.shiro.io.SerializationException;
import org.apache.shiro.io.Serializer;
import org.apache.shiro.subject.PrincipalCollection;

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
 * Restricted Shiro rememberMe serializer that only permits deserialization of
 * PrincipalCollection instances and safe JDK value/collection types.
 */
public class SafePrincipalCollectionSerializer implements Serializer<PrincipalCollection> {

    private static final Set<String> ALLOWED_CLASSES = Collections.unmodifiableSet(new HashSet<String>(Arrays.asList(
            "org.apache.shiro.subject.SimplePrincipalCollection",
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
            "java.lang.Boolean"
    )));

    @Override
    public byte[] serialize(PrincipalCollection principals) throws SerializationException {
        if (principals == null) {
            throw new IllegalArgumentException("argument cannot be null.");
        }
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ObjectOutputStream oos = new ObjectOutputStream(new BufferedOutputStream(baos))) {
            oos.writeObject(principals);
            oos.flush();
            return baos.toByteArray();
        } catch (IOException e) {
            throw new SerializationException("Unable to serialize PrincipalCollection", e);
        }
    }

    @Override
    public PrincipalCollection deserialize(byte[] serialized) throws SerializationException {
        if (serialized == null) {
            throw new IllegalArgumentException("argument cannot be null.");
        }
        try (ObjectInputStream ois = new RestrictedObjectInputStream(
                new BufferedInputStream(new ByteArrayInputStream(serialized)))) {
            Object obj = ois.readObject();
            if (!(obj instanceof PrincipalCollection)) {
                throw new SerializationException("Deserialized object is not a PrincipalCollection");
            }
            return (PrincipalCollection) obj;
        } catch (SerializationException e) {
            throw e;
        } catch (Exception e) {
            throw new SerializationException("Unable to deserialize PrincipalCollection", e);
        }
    }

    private static final class RestrictedObjectInputStream extends ObjectInputStream {

        RestrictedObjectInputStream(InputStream in) throws IOException {
            super(in);
        }

        @Override
        protected Class<?> resolveClass(ObjectStreamClass desc) throws IOException, ClassNotFoundException {
            String className = desc.getName();
            if (!ALLOWED_CLASSES.contains(className)) {
                throw new InvalidClassException(className, "Unauthorized deserialization attempt in rememberMe cookie");
            }
            return super.resolveClass(desc);
        }

        @Override
        protected Class<?> resolveProxyClass(String[] interfaces) throws IOException, ClassNotFoundException {
            throw new InvalidClassException("Dynamic proxy deserialization is not allowed in rememberMe cookie");
        }
    }
}
