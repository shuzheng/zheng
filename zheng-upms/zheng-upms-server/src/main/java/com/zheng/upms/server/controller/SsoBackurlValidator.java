package com.zheng.upms.server.controller;

import com.zheng.upms.dao.model.UpmsSystem;
import org.apache.commons.lang3.StringUtils;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;
import java.util.Locale;

/**
 * 校验 SSO 回跳地址 backurl，防止开放重定向把 upms_code 带到任意站点（#329）。
 * 只允许站内相对路径，或与已注册子系统（upms_system.basepath）同源、且位于其路径之下的地址。
 */
final class SsoBackurlValidator {

    private SsoBackurlValidator() {
    }

    static boolean isAllowed(String backurl, List<UpmsSystem> systems) {
        if (StringUtils.isBlank(backurl)) {
            return false;
        }
        // 控制字符、空白和反斜杠可用于绕过浏览器对地址的解析，直接拒绝
        for (int i = 0; i < backurl.length(); i++) {
            char c = backurl.charAt(i);
            if (c <= 0x20 || c == 0x7f || c == '\\') {
                return false;
            }
        }
        // 站内相对路径：以单个 / 开头，排除 //host 和 /\host 形式的协议相对地址
        if (backurl.startsWith("/")) {
            return backurl.length() == 1 || (backurl.charAt(1) != '/' && backurl.charAt(1) != '\\');
        }
        URI target = parse(backurl);
        if (!isHttpUrl(target) || systems == null) {
            return false;
        }
        for (UpmsSystem system : systems) {
            if (system == null || StringUtils.isBlank(system.getBasepath())) {
                continue;
            }
            // 黑名单状态的系统不允许作为回跳目标
            if (system.getStatus() != null && system.getStatus() < 0) {
                continue;
            }
            URI base = parse(system.getBasepath().trim());
            if (isHttpUrl(base) && sameOrigin(target, base) && pathWithin(target.getPath(), base.getPath())) {
                return true;
            }
        }
        return false;
    }

    private static URI parse(String value) {
        try {
            return new URI(value);
        } catch (URISyntaxException e) {
            return null;
        }
    }

    private static boolean isHttpUrl(URI uri) {
        if (uri == null || !uri.isAbsolute() || uri.getScheme() == null || uri.getHost() == null) {
            return false;
        }
        if (uri.getRawUserInfo() != null) {
            return false;
        }
        String scheme = uri.getScheme().toLowerCase(Locale.ROOT);
        return "http".equals(scheme) || "https".equals(scheme);
    }

    private static boolean sameOrigin(URI a, URI b) {
        return a.getScheme().equalsIgnoreCase(b.getScheme())
                && a.getHost().equalsIgnoreCase(b.getHost())
                && effectivePort(a) == effectivePort(b);
    }

    private static int effectivePort(URI uri) {
        if (uri.getPort() != -1) {
            return uri.getPort();
        }
        return "https".equalsIgnoreCase(uri.getScheme()) ? 443 : 80;
    }

    private static boolean pathWithin(String targetPath, String basePath) {
        String base = basePath == null ? "" : basePath;
        while (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        if (base.isEmpty()) {
            return true;
        }
        String target = targetPath == null ? "" : targetPath;
        return target.equals(base) || target.startsWith(base + "/");
    }
}
