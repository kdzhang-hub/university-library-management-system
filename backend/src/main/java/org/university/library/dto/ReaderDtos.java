package org.university.library.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.time.LocalDate;

public final class ReaderDtos {
    private ReaderDtos() {
    }

    public record ReaderCreateRequest(
            @NotBlank String readerName,
            @NotBlank String gender,
            @NotBlank String department,
            @Pattern(regexp = "^$|^\\d{11}$", message = "电话号码必须为 11 位数字") String phone,
            @NotBlank
            @Pattern(regexp = "^[1-9]\\d{5}(19|20)\\d{2}(0[1-9]|1[0-2])(0[1-9]|[12]\\d|3[01])\\d{3}[\\dXx]$", message = "身份证号必须为 18 位有效身份证号") String idCardNo,
            @NotNull Long readerTypeId,
            @NotNull LocalDate issueDate,
            @NotNull LocalDate expireDate
    ) {
    }

    /**
     * 读者信息修改请求 — 注意：状态变更必须通过专用接口（loss/unlock/cancel），
     * 通过通用修改接口不能直接修改 readerStatus，防止绕过状态机校验。
     */
    public record ReaderUpdateRequest(
            @NotBlank String readerName,
            @NotBlank String gender,
            @NotBlank String department,
            @Pattern(regexp = "^$|^\\d{11}$", message = "电话号码必须为 11 位数字") String phone,
            @NotBlank
            @Pattern(regexp = "^[1-9]\\d{5}(19|20)\\d{2}(0[1-9]|1[0-2])(0[1-9]|[12]\\d|3[01])\\d{3}[\\dXx]$", message = "身份证号必须为 18 位有效身份证号") String idCardNo,
            @NotNull Long readerTypeId,
            @NotNull LocalDate issueDate,
            @NotNull LocalDate expireDate
    ) {
    }

    public record SelfPhoneRequest(
            @NotBlank
            @Pattern(regexp = "^\\d{11}$", message = "电话号码必须为 11 位数字") String phone
    ) {
    }
}
