package org.university.library.utils;

import org.university.library.security.LoginUser;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class SecurityUtil {
    private SecurityUtil() {
    }

    public static LoginUser currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof LoginUser user)) {
            return null;
        }
        return user;
    }

    public static Long currentUserId() {
        LoginUser user = currentUser();
        return user == null ? null : user.getUserId();
    }

    public static String currentReaderCardNo() {
        LoginUser user = currentUser();
        return user == null ? null : user.getLinkedReaderCardNo();
    }

    public static boolean hasRoleName(String roleName) {
        LoginUser user = currentUser();
        return user != null && roleName.equals(user.getRoleName());
    }
}
