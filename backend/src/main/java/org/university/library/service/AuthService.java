package org.university.library.service;

import org.university.library.dto.AuthDtos;
import org.university.library.vo.LoginVO;
import jakarta.servlet.http.HttpServletRequest;

public interface AuthService {
    LoginVO login(AuthDtos.LoginRequest request, HttpServletRequest httpRequest);

    LoginVO currentSession();

    /** 用户自主注册 — 同时创建读者记录和用户记录（角色=读者） */
    void register(AuthDtos.RegisterRequest request);

    void logout(HttpServletRequest httpRequest);

    void changePassword(AuthDtos.ChangePasswordRequest request);
}