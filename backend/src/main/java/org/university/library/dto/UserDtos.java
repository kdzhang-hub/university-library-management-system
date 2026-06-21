package org.university.library.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class UserDtos {
    private UserDtos() {
    }

    public record UserCreateRequest(
            @NotBlank String username,
            @NotBlank @Size(min = 12, max = 64) String password,
            String linkedReaderCardNo,
            @NotNull Long roleId,
            String accountStatus
    ) {
    }

    public record UserUpdateRequest(
            @NotBlank String username,
            String linkedReaderCardNo,
            @NotNull Long roleId,
            String accountStatus
    ) {
    }

}
