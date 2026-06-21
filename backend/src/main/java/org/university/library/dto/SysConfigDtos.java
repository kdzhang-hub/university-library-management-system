package org.university.library.dto;

import jakarta.validation.constraints.NotBlank;

public final class SysConfigDtos {
    private SysConfigDtos() {
    }

    public record SysConfigRequest(
            @NotBlank String configName,
            @NotBlank String configKey,
            @NotBlank String configValue,
            String configDesc
    ) {
    }
}
