package org.university.library.common;

public final class WriteGuard {
    private WriteGuard() {
    }

    public static void requireSuccess(boolean success, String message) {
        if (!success) {
            throw new BizException(message);
        }
    }
}