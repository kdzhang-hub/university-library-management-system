package org.university.library.utils;

import jakarta.servlet.http.HttpServletRequest;

public final class HttpUtil {
    private HttpUtil() {
    }

    /**
     * 返回与应用直接建立 TCP 连接的地址。默认不信任客户端可伪造的转发头；
     * 生产反向代理应覆盖并清洗相关头，且只允许代理访问后端端口。
     */
    public static String clientIp(HttpServletRequest request) {
        return request.getRemoteAddr();
    }
}