package org.university.library.utils;

import org.university.library.common.BizException;

import java.security.SecureRandom;

public final class PasswordPolicy {
    private static final String UPPER = "ABCDEFGHJKLMNPQRSTUVWXYZ";
    private static final String LOWER = "abcdefghijkmnopqrstuvwxyz";
    private static final String DIGITS = "23456789";
    private static final String SPECIAL = "!@#$%*-_+";
    private static final String ALL = UPPER + LOWER + DIGITS + SPECIAL;
    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordPolicy() {
    }

    public static void validate(String password) {
        if (password == null || password.length() < 12 || password.length() > 64) {
            throw new BizException("密码长度必须为 12-64 位");
        }
        if (!password.matches(".*[A-Z].*")
                || !password.matches(".*[a-z].*")
                || !password.matches(".*\\d.*")
                || !password.matches(".*[!@#$%*\\-_+].*")) {
            throw new BizException("密码必须同时包含大写字母、小写字母、数字和特殊字符");
        }
    }

    public static String generateTemporaryPassword() {
        char[] value = new char[16];
        value[0] = randomChar(UPPER);
        value[1] = randomChar(LOWER);
        value[2] = randomChar(DIGITS);
        value[3] = randomChar(SPECIAL);
        for (int i = 4; i < value.length; i++) value[i] = randomChar(ALL);
        for (int i = value.length - 1; i > 0; i--) {
            int j = RANDOM.nextInt(i + 1);
            char current = value[i];
            value[i] = value[j];
            value[j] = current;
        }
        return new String(value);
    }

    private static char randomChar(String source) {
        return source.charAt(RANDOM.nextInt(source.length()));
    }
}