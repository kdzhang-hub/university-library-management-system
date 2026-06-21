package org.university.library.utils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.HexFormat;

public final class PasswordUtil {
    private PasswordUtil() {
    }

    private static final SecureRandom SALT_RANDOM = new SecureRandom();
    /** 盐值长度（字节），32 字节 = 256 位 */
    private static final int SALT_BYTES = 32;

    /**
     * 生成随机盐值，返回 64 字符的十六进制字符串。
     */
    public static String generateSalt() {
        byte[] salt = new byte[SALT_BYTES];
        SALT_RANDOM.nextBytes(salt);
        return HexFormat.of().formatHex(salt);
    }

    /**
     * 对原始密码进行 SHA-256 + 盐值 哈希。
     * 结果格式：salt:hash（盐值在前，用冒号分隔）。
     */
    public static String sha256WithSalt(String raw, String salt) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            digest.update(salt.getBytes(StandardCharsets.UTF_8));
            byte[] bytes = digest.digest(raw.getBytes(StandardCharsets.UTF_8));
            return salt + ":" + HexFormat.of().formatHex(bytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * 验证带盐哈希是否匹配。
     * 存储格式为 "salt:hash"。
     */
    public static boolean verifySaltedHash(String raw, String stored) {
        if (stored == null || !stored.contains(":")) {
            return false;
        }
        String salt = stored.substring(0, stored.indexOf(':'));
        return sha256WithSalt(raw, salt).equals(stored);
    }

    /**
     * 无盐 SHA-256（仅用于兼容历史数据中的密码验证，不建议用于新密码存储）。
     * 新密码请使用 BCrypt（{@code BCryptPasswordEncoder}），登录后历史密码会自动升级。
     */
    public static String sha256Hex(String raw) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(raw.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(bytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    public static boolean isBcrypt(String hash) {
        return hash != null && (hash.startsWith("$2a$") || hash.startsWith("$2b$") || hash.startsWith("$2y$"));
    }

    /**
     * 判断是否为带盐的 SHA-256 哈希（格式：hexSalt:hexHash）。
     */
    public static boolean isSaltedSha256(String hash) {
        return hash != null && hash.contains(":") && !isBcrypt(hash);
    }
}
