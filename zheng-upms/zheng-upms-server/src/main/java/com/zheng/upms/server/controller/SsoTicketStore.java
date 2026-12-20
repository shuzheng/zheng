package com.zheng.upms.server.controller;

import com.zheng.common.util.RedisUtil;
import org.apache.commons.lang3.StringUtils;
import redis.clients.jedis.Jedis;

import java.util.Collections;
import java.util.UUID;

/**
 * 一次性、短生命周期的 SSO 授权票据存储（#328 / #329）。
 * 将回跳 URL 中短暂传递的一次性 code 与全局会话句柄（sessionCode）解耦，
 * 在 /sso/code 校验时通过 Redis Lua 脚本原子读取并删除，防止 code 在有效期内被重复兑换。
 */
class SsoTicketStore {

    static final String TICKET_KEY_PREFIX = "zheng-upms-server-ticket_";
    static final String SERVER_CODE_KEY_PREFIX = "zheng-upms-server-code_";
    static final int DEFAULT_TICKET_TTL_SECONDS = 60;

    private static final String CONSUME_SCRIPT =
            "local v = redis.call('GET', KEYS[1]); if v then redis.call('DEL', KEYS[1]); end; return v;";

    interface Backend {
        void set(String key, String value, int ttlSeconds);
        String get(String key);
        String getAndDelete(String key);
    }

    static final class Ticket {
        private final String sessionCode;
        private final String username;

        Ticket(String sessionCode, String username) {
            this.sessionCode = sessionCode;
            this.username = username;
        }

        String getSessionCode() {
            return sessionCode;
        }

        String getUsername() {
            return username;
        }
    }

    private static final class RedisBackend implements Backend {
        @Override
        public void set(String key, String value, int ttlSeconds) {
            RedisUtil.set(key, value, ttlSeconds);
        }

        @Override
        public String get(String key) {
            return RedisUtil.get(key);
        }

        @Override
        public String getAndDelete(String key) {
            Jedis jedis = RedisUtil.getJedis();
            if (null == jedis) {
                return null;
            }
            try {
                Object value = jedis.eval(
                        CONSUME_SCRIPT,
                        Collections.singletonList(key),
                        Collections.<String>emptyList()
                );
                return value == null ? null : value.toString();
            } finally {
                jedis.close();
            }
        }
    }

    private final Backend backend;
    private final int ttlSeconds;

    SsoTicketStore() {
        this(new RedisBackend(), DEFAULT_TICKET_TTL_SECONDS);
    }

    SsoTicketStore(Backend backend, int ttlSeconds) {
        this.backend = backend;
        this.ttlSeconds = ttlSeconds > 0 ? ttlSeconds : DEFAULT_TICKET_TTL_SECONDS;
    }

    /**
     * 为当前已登录全局会话签发一次性短生命周期票据。
     */
    String issue(String sessionCode, String username) {
        if (StringUtils.isBlank(sessionCode) || StringUtils.isBlank(username)) {
            throw new IllegalArgumentException("sessionCode and username must not be blank");
        }
        if (sessionCode.indexOf('\n') >= 0 || sessionCode.indexOf('\r') >= 0) {
            throw new IllegalArgumentException("sessionCode must not contain line breaks");
        }
        String ticket = UUID.randomUUID().toString();
        backend.set(TICKET_KEY_PREFIX + ticket, sessionCode + "\n" + username, ttlSeconds);
        return ticket;
    }

    /**
     * 原子消费一次性票据，并确认对应全局会话仍在线。
     */
    Ticket consume(String ticket) {
        if (StringUtils.isBlank(ticket)) {
            return null;
        }
        String payload = backend.getAndDelete(TICKET_KEY_PREFIX + ticket);
        if (StringUtils.isBlank(payload)) {
            return null;
        }
        int sep = payload.indexOf('\n');
        if (sep <= 0 || sep >= payload.length() - 1) {
            return null;
        }
        String sessionCode = payload.substring(0, sep);
        String username = payload.substring(sep + 1);
        if (StringUtils.isBlank(sessionCode) || StringUtils.isBlank(username)) {
            return null;
        }
        // 确认签发该票据的全局会话尚未退出
        String activeSessionCode = backend.get(SERVER_CODE_KEY_PREFIX + sessionCode);
        if (!sessionCode.equals(activeSessionCode)) {
            return null;
        }
        return new Ticket(sessionCode, username);
    }
}
