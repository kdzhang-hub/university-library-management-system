package org.university.library.controller;

import org.university.library.aop.OperationLog;
import org.university.library.common.Result;
import org.university.library.dto.AuthDtos;
import org.university.library.service.AuthService;
import org.university.library.utils.CaptchaUtil;
import org.university.library.utils.HttpUtil;
import org.university.library.utils.RateLimitUtil;
import org.university.library.vo.LoginVO;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthService authService;

    @Value("${app.cookie.secure:false}")
    private boolean secureCookie;

    /** 验证码临时存储（生产环境建议使用 Redis） */
    private static final ConcurrentHashMap<String, CaptchaEntry> CAPTCHA_STORE = new ConcurrentHashMap<>();
    /** 验证码有效期：5 分钟 */
    private static final long CAPTCHA_TTL_MS = 5 * 60 * 1000;
    /** 登录限流：每 IP 每分钟最多 20 次 */
    private static final int LOGIN_RATE_LIMIT = 20;
    private static final long LOGIN_RATE_WINDOW_MS = 60 * 1000;

    @GetMapping("/captcha")
    public Result<Map<String, String>> captcha(HttpServletRequest request) {
        String clientIp = HttpUtil.clientIp(request);
        if (!RateLimitUtil.tryAcquire("captcha:" + clientIp, 30, 60 * 1000)) {
            return Result.fail(429, "验证码请求过于频繁，请稍后重试");
        }
        cleanExpiredCaptcha();
        if (CAPTCHA_STORE.size() >= 10_000) {
            return Result.fail(429, "验证码服务繁忙，请稍后重试");
        }
        CaptchaUtil.CaptchaResult captcha = CaptchaUtil.generate();
        String key = UUID.randomUUID().toString().replace("-", "");
        CAPTCHA_STORE.put(key, new CaptchaEntry(captcha.code(), System.currentTimeMillis() + CAPTCHA_TTL_MS));
        return Result.ok(Map.of("key", key, "image", captcha.base64Image()));
    }

    /** 定时清理过期验证码，每 5 分钟执行一次 */
    @Scheduled(fixedRate = 5 * 60 * 1000)
    public void cleanExpiredCaptcha() {
        long now = System.currentTimeMillis();
        RateLimitUtil.cleanExpired(LOGIN_RATE_WINDOW_MS);
        int before = CAPTCHA_STORE.size();
        CAPTCHA_STORE.entrySet().removeIf(e -> now > e.getValue().expiresAt);
        int removed = before - CAPTCHA_STORE.size();
        if (removed > 0) {
            log.debug("清理过期验证码：移除 {} 条，剩余 {} 条", removed, CAPTCHA_STORE.size());
        }
    }

    /** 验证并消耗验证码，供 AuthService 调用 */
    static boolean verifyCaptcha(String key, String code) {
        CaptchaEntry entry = CAPTCHA_STORE.remove(key);
        if (entry == null) {
            return false;
        }
        if (System.currentTimeMillis() > entry.expiresAt) {
            return false;
        }
        return entry.code.equalsIgnoreCase(code);
    }

    private record CaptchaEntry(String code, long expiresAt) {
    }

    @GetMapping("/csrf")
    public Result<Map<String, String>> csrf(CsrfToken token) {
        return Result.ok(Map.of("headerName", token.getHeaderName()));
    }

    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public Result<LoginVO> me() {
        return Result.ok(authService.currentSession());
    }

    @PostMapping("/register")
    @OperationLog(type = "用户注册", summary = "用户自主注册")
    public Result<Void> register(@Valid @RequestBody AuthDtos.RegisterRequest request,
                                  HttpServletRequest httpRequest) {
        // 注册限流——按 IP 限制，防止脚本批量注册垃圾账号
        String clientIp = HttpUtil.clientIp(httpRequest);
        if (!RateLimitUtil.tryAcquire("register:" + clientIp, 5, 60 * 1000)) {
            return Result.fail(429, "注册请求过于频繁，请稍后重试");
        }
        // 验证码校验，防止自动化注册
        if (!verifyCaptcha(request.captchaKey(), request.captchaCode())) {
            return Result.fail(400, "验证码错误或已过期，请刷新重试");
        }
        authService.register(request);
        return Result.ok();
    }

    @PostMapping("/login")
    public Result<LoginVO> login(@Valid @RequestBody AuthDtos.LoginRequest request,
                                  HttpServletRequest httpRequest,
                                  HttpServletResponse httpResponse) {
        // 登录限流——按 IP 限制
        String clientIp = HttpUtil.clientIp(httpRequest);
        if (!RateLimitUtil.tryAcquire("login:" + clientIp, LOGIN_RATE_LIMIT, LOGIN_RATE_WINDOW_MS)) {
            return Result.fail(429, "登录请求过于频繁，请稍后重试");
        }
        if (!verifyCaptcha(request.captchaKey(), request.captchaCode())) {
            return Result.fail(400, "验证码错误或已过期，请刷新重试");
        }
        LoginVO vo = authService.login(request, httpRequest);
        // 将 JWT 存入 httpOnly Cookie，防止 XSS 窃取 Token
        Cookie cookie = new Cookie("auth_token", vo.getToken());
        cookie.setHttpOnly(true);
        cookie.setSecure(secureCookie);
        cookie.setPath("/");
        cookie.setMaxAge(vo.getExpiresInSeconds() != null ? vo.getExpiresInSeconds().intValue() : 1800);
        cookie.setAttribute("SameSite", "Lax");
        httpResponse.addCookie(cookie);
        return Result.ok(vo);
    }

    @PostMapping("/logout")
    @OperationLog(type = "用户登出", summary = "用户登出")
    public Result<Void> logout(HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        authService.logout(httpRequest);
        // 清除 auth_token Cookie
        Cookie clearCookie = new Cookie("auth_token", "");
        clearCookie.setHttpOnly(true);
        clearCookie.setSecure(secureCookie);
        clearCookie.setPath("/");
        clearCookie.setMaxAge(0);
        httpResponse.addCookie(clearCookie);
        return Result.ok();
    }

    @PutMapping("/password")
    @PreAuthorize("isAuthenticated()")
    @OperationLog(type = "密码修改", summary = "修改登录密码")
    public Result<Void> changePassword(@Valid @RequestBody AuthDtos.ChangePasswordRequest request) {
        authService.changePassword(request);
        return Result.ok();
    }
}
