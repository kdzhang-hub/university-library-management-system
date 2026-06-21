package org.university.library.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class AuthDtos {
    private AuthDtos() {
    }

    public record LoginRequest(
            @NotBlank String username,
            @NotBlank String password,
            @NotBlank String captchaKey,
            @NotBlank String captchaCode
    ) {
    }

    /** 用户自主注册请求 — 同时创建读者和用户，默认角色为"读者" */
    public record RegisterRequest(
            @NotBlank(message = "用户名不能为空") @Size(min = 3, max = 60) String username,
            @NotBlank(message = "密码不能为空") @Size(min = 12, max = 64) String password,
            @NotBlank(message = "姓名不能为空") String readerName,
            @NotBlank(message = "性别不能为空") String gender,
            @NotBlank(message = "单位不能为空") String department,
            @Pattern(regexp = "^$|^\\d{11}$", message = "电话号码必须为 11 位数字") String phone,
            @NotBlank(message = "身份证号不能为空")
            @Pattern(regexp = "^[1-9]\\d{5}(19|20)\\d{2}(0[1-9]|1[0-2])(0[1-9]|[12]\\d|3[01])\\d{3}[\\dXx]$", message = "身份证号必须为 18 位有效身份证号") String idCardNo,
            @NotBlank(message = "验证码标识不能为空") String captchaKey,
            @NotBlank(message = "验证码不能为空") String captchaCode
    ) {
    }

    public record ChangePasswordRequest(
            @NotBlank String oldPassword,
            @NotBlank @Size(min = 12, max = 64) String newPassword
    ) {
    }
}
