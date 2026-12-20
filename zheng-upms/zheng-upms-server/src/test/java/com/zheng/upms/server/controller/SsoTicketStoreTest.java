package com.zheng.upms.server.controller;

import org.junit.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

public class SsoTicketStoreTest {

    private static final class InMemoryBackend implements SsoTicketStore.Backend {
        final Map<String, String> data = new HashMap<String, String>();
        final Map<String, Integer> ttls = new HashMap<String, Integer>();

        @Override
        public void set(String key, String value, int ttlSeconds) {
            data.put(key, value);
            ttls.put(key, ttlSeconds);
        }

        @Override
        public String get(String key) {
            return data.get(key);
        }

        @Override
        public String getAndDelete(String key) {
            return data.remove(key);
        }
    }

    @Test
    public void ticketCanOnlyBeRedeemedOnce() {
        InMemoryBackend backend = new InMemoryBackend();
        String sessionCode = "session-uuid-1";
        backend.set(SsoTicketStore.SERVER_CODE_KEY_PREFIX + sessionCode, sessionCode, 1800);

        SsoTicketStore store = new SsoTicketStore(backend, SsoTicketStore.DEFAULT_TICKET_TTL_SECONDS);
        String ticket = store.issue(sessionCode, "alice");

        assertNotNull(ticket);
        assertNotEquals(sessionCode, ticket);
        assertEquals(Integer.valueOf(SsoTicketStore.DEFAULT_TICKET_TTL_SECONDS),
                backend.ttls.get(SsoTicketStore.TICKET_KEY_PREFIX + ticket));

        SsoTicketStore.Ticket redeemed = store.consume(ticket);
        assertNotNull(redeemed);
        assertEquals(sessionCode, redeemed.getSessionCode());
        assertEquals("alice", redeemed.getUsername());

        // 重复兑换必须失败
        assertNull(store.consume(ticket));
    }

    @Test
    public void multipleSubsystemsGetIndependentSingleUseTickets() {
        InMemoryBackend backend = new InMemoryBackend();
        String sessionCode = "session-uuid-2";
        backend.set(SsoTicketStore.SERVER_CODE_KEY_PREFIX + sessionCode, sessionCode, 1800);

        SsoTicketStore store = new SsoTicketStore(backend, 60);
        String t1 = store.issue(sessionCode, "bob");
        String t2 = store.issue(sessionCode, "bob");
        assertNotEquals(t1, t2);

        SsoTicketStore.Ticket r1 = store.consume(t1);
        SsoTicketStore.Ticket r2 = store.consume(t2);
        assertNotNull(r1);
        assertNotNull(r2);
        assertEquals(sessionCode, r1.getSessionCode());
        assertEquals(sessionCode, r2.getSessionCode());
        assertEquals("bob", r1.getUsername());
        assertEquals("bob", r2.getUsername());

        assertNull(store.consume(t1));
        assertNull(store.consume(t2));
    }

    @Test
    public void rejectsTicketAfterServerSessionLogout() {
        InMemoryBackend backend = new InMemoryBackend();
        String sessionCode = "session-uuid-3";
        backend.set(SsoTicketStore.SERVER_CODE_KEY_PREFIX + sessionCode, sessionCode, 1800);

        SsoTicketStore store = new SsoTicketStore(backend, 60);
        String ticket = store.issue(sessionCode, "charlie");

        // 模拟服务端退出登录清除全局会话
        backend.data.remove(SsoTicketStore.SERVER_CODE_KEY_PREFIX + sessionCode);

        assertNull(store.consume(ticket));
        // 即使之后恢复也已被原子消费
        backend.set(SsoTicketStore.SERVER_CODE_KEY_PREFIX + sessionCode, sessionCode, 1800);
        assertNull(store.consume(ticket));
    }

    @Test
    public void rejectsRawSessionCodeAndBlankInputs() {
        InMemoryBackend backend = new InMemoryBackend();
        String sessionCode = "session-uuid-4";
        backend.set(SsoTicketStore.SERVER_CODE_KEY_PREFIX + sessionCode, sessionCode, 1800);

        SsoTicketStore store = new SsoTicketStore(backend, 60);
        assertNull(store.consume(sessionCode));
        assertNull(store.consume(null));
        assertNull(store.consume("  "));
    }
}
